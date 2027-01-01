package com.fairqueue.reservation;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import com.fairqueue.FairQueueApplication;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.identity.infrastructure.UserRepository;
import com.fairqueue.organization.infrastructure.OrganizationEntity;
import com.fairqueue.organization.infrastructure.OrganizationRepository;
import com.fairqueue.reservation.infrastructure.ReservationEntity;
import com.fairqueue.reservation.infrastructure.ReservationRepository;
import com.fairqueue.resource.infrastructure.ResourceEntity;
import com.fairqueue.resource.infrastructure.ResourceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(classes = FairQueueApplication.class)
@Testcontainers(disabledWithoutDocker = true)
class ReservationConcurrencyTest {
    @Container static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18.7"));
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
    @Autowired OrganizationRepository organizations;
    @Autowired ResourceRepository resources;
    @Autowired UserRepository users;
    @Autowired ReservationRepository reservations;
    @Autowired PlatformTransactionManager transactionManager;

    @Test void simultaneousOverlappingBookingsCannotBothCommit() throws Exception {
        var organization = organizations.saveAndFlush(new OrganizationEntity("Concurrency lab"));
        var resource = resources.saveAndFlush(new ResourceEntity(organization.getId(), "Lab A", "LAB", 24));
        var firstUser = users.saveAndFlush(new UserEntity("first@example.test", "unused", "First"));
        var secondUser = users.saveAndFlush(new UserEntity("second@example.test", "unused", "Second"));
        var start = Instant.now().plusSeconds(3600);
        var end = start.plusSeconds(3600);
        var ready = new CountDownLatch(2);
        var launch = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(() -> attempt(firstUser.getId(), organization.getId(), resource.getId(), start, end, ready, launch));
            var second = workers.submit(() -> attempt(secondUser.getId(), organization.getId(), resource.getId(), start, end, ready, launch));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            launch.countDown();
            var succeeded = (first.get(20, TimeUnit.SECONDS) ? 1 : 0) + (second.get(20, TimeUnit.SECONDS) ? 1 : 0);
            assertEquals(1, succeeded);
            assertEquals(1, reservations.count());
        }
    }

    private boolean attempt(UUID userId, UUID orgId, UUID resourceId, Instant start, Instant end,
                            CountDownLatch ready, CountDownLatch launch) {
        var transaction = new TransactionTemplate(transactionManager);
        ready.countDown();
        try {
            launch.await();
            transaction.executeWithoutResult(status -> reservations.saveAndFlush(
                    new ReservationEntity(orgId, resourceId, userId, start, end, null)));
            return true;
        } catch (DataIntegrityViolationException expectedConflict) {
            return false;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt(); throw new IllegalStateException(interrupted);
        }
    }
}

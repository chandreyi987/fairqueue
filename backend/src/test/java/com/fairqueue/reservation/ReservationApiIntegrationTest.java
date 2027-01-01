package com.fairqueue.reservation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import com.fairqueue.FairQueueApplication;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest(classes = FairQueueApplication.class)
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class ReservationApiIntegrationTest {
    @Container static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18.7"));
    @DynamicPropertySource static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
    @Autowired MockMvc mvc;

    @Test void registrationResourceCreationAndDatabaseConflictAreExposedThroughApi() throws Exception {
        var email = "api-check@example.test";
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"api-check@example.test\",\"password\":\"a-long-test-password\",\"displayName\":\"API Test\",\"organizationName\":\"API Lab\"}"))
                .andExpect(status().isCreated());
        var authorization = basic(email, "a-long-test-password");
        var organizationId = mvc.perform(get("/api/v1/auth/me").header("Authorization", authorization))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var marker = "\"organizations\":[{\"id\":\"";
        var idStart = organizationId.indexOf(marker) + marker.length();
        var orgId = organizationId.substring(idStart, organizationId.indexOf('"', idStart));
        var resourceResponse = mvc.perform(post("/api/v1/organizations/" + orgId + "/resources")
                        .header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Lab A\",\"category\":\"LAB\",\"capacity\":24}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        var resourceStart = resourceResponse.indexOf("\"id\":\"") + 6;
        var resourceId = resourceResponse.substring(resourceStart, resourceResponse.indexOf('"', resourceStart));
        var startsAt = Instant.now().plusSeconds(3600);
        var endsAt = startsAt.plusSeconds(3600);
        var body = "{\"resourceId\":\"" + resourceId + "\",\"startsAt\":\"" + startsAt + "\",\"endsAt\":\"" + endsAt + "\"}";
        var reservationResponse = mvc.perform(post("/api/v1/organizations/" + orgId + "/reservations").header("Authorization", authorization)
                        .header("Idempotency-Key", "same-reservation-01")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andReturn().getResponse().getContentAsString();
        var reservationMarker = "\"id\":\"";
        var reservationStart = reservationResponse.indexOf(reservationMarker) + reservationMarker.length();
        var reservationId = reservationResponse.substring(reservationStart, reservationResponse.indexOf('"', reservationStart));
        mvc.perform(post("/api/v1/organizations/" + orgId + "/reservations").header("Authorization", authorization)
                        .header("Idempotency-Key", "same-reservation-01")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(reservationId));
        mvc.perform(post("/api/v1/organizations/" + orgId + "/reservations").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("conflict"));
        mvc.perform(delete("/api/v1/organizations/" + orgId + "/reservations/" + reservationId).header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/api/v1/organizations/" + orgId + "/reservations").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/organizations/" + orgId + "/resources")).andExpect(status().isUnauthorized());
    }

    private String basic(String email, String password) {
        var value = email + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
}

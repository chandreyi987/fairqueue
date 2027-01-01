package com.fairqueue.identity.application;

import java.util.Locale;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.identity.infrastructure.UserRepository;
import com.fairqueue.organization.infrastructure.OrganizationEntity;
import com.fairqueue.organization.infrastructure.OrganizationMemberEntity;
import com.fairqueue.organization.infrastructure.OrganizationMemberRepository;
import com.fairqueue.organization.infrastructure.OrganizationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final UserRepository users;
    private final OrganizationRepository organizations;
    private final OrganizationMemberRepository memberships;
    private final PasswordEncoder passwords;
    public RegistrationService(UserRepository users, OrganizationRepository organizations,
                               OrganizationMemberRepository memberships, PasswordEncoder passwords) {
        this.users = users; this.organizations = organizations; this.memberships = memberships; this.passwords = passwords;
    }
    @Transactional
    public RegisteredAccount register(String email, String password, String displayName, String organizationName) {
        var normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new ApiProblem("invalid_password", 400, "Password must be at most 72 UTF-8 bytes.");
        if (users.findByEmail(normalizedEmail).isPresent()) throw ApiProblem.conflict("An account with that email already exists.");
        UserEntity user;
        try {
            user = users.saveAndFlush(new UserEntity(normalizedEmail, passwords.encode(password), displayName.strip()));
        } catch (DataIntegrityViolationException ex) {
            throw ApiProblem.conflict("An account with that email already exists.");
        }
        var organization = organizations.save(new OrganizationEntity(organizationName.strip()));
        memberships.save(new OrganizationMemberEntity(organization.getId(), user.getId(), "ADMIN"));
        return new RegisteredAccount(user.getId(), user.getEmail(), user.getDisplayName(), organization.getId(), organization.getName());
    }
    public record RegisteredAccount(java.util.UUID userId, String email, String displayName,
                                    java.util.UUID organizationId, String organizationName) { }
}

package com.fairqueue.identity.api;

import java.util.UUID;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.organization.infrastructure.OrganizationMemberRepository;
import com.fairqueue.organization.infrastructure.OrganizationRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class CurrentUserController {
    private final OrganizationMemberRepository memberships;
    private final OrganizationRepository organizations;
    public CurrentUserController(OrganizationMemberRepository memberships, OrganizationRepository organizations) {
        this.memberships = memberships; this.organizations = organizations;
    }
    @GetMapping("/me")
    public CurrentUser me(@AuthenticationPrincipal UserEntity user) {
        var membershipsForUser = memberships.findAllById_UserId(user.getId());
        var organizationsById = new java.util.HashMap<UUID, String>();
        organizations.findAllById(membershipsForUser.stream().map(m -> m.getOrganizationId()).toList())
                .forEach(org -> organizationsById.put(org.getId(), org.getName()));
        var organizationViews = membershipsForUser.stream()
                .map(m -> new OrganizationView(m.getOrganizationId(), organizationsById.get(m.getOrganizationId()), m.getRole()))
                .filter(org -> org.name() != null).toList();
        return new CurrentUser(user.getId(), user.getEmail(), user.getDisplayName(), organizationViews);
    }
    public record CurrentUser(UUID id, String email, String displayName, java.util.List<OrganizationView> organizations) { }
    public record OrganizationView(UUID id, String name, String role) { }
}

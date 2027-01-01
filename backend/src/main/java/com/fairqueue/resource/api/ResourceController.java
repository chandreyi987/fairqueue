package com.fairqueue.resource.api;

import java.time.Instant;
import java.util.UUID;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.resource.application.ResourceService;
import com.fairqueue.resource.infrastructure.ResourceEntity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations/{organizationId}/resources")
public class ResourceController {
    private final ResourceService service;
    public ResourceController(ResourceService service) { this.service = service; }
    @GetMapping public Page<ResourceView> list(@PathVariable UUID organizationId, @AuthenticationPrincipal UserEntity user,
             @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.list(organizationId, user, page, size).map(ResourceView::from);
    }
    @GetMapping("/{resourceId}") public ResourceView get(@PathVariable UUID organizationId, @PathVariable UUID resourceId,
             @AuthenticationPrincipal UserEntity user) { return ResourceView.from(service.get(organizationId, resourceId, user)); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ResourceView create(@PathVariable UUID organizationId, @AuthenticationPrincipal UserEntity user, @Valid @RequestBody ResourceRequest request) {
        return ResourceView.from(service.create(organizationId, user, request.name(), request.category(), request.capacity()));
    }
    @PutMapping("/{resourceId}")
    public ResourceView update(@PathVariable UUID organizationId, @PathVariable UUID resourceId,
           @AuthenticationPrincipal UserEntity user, @Valid @RequestBody ResourceRequest request) {
        return ResourceView.from(service.update(organizationId, resourceId, user, request.name(), request.category(), request.capacity()));
    }
    @DeleteMapping("/{resourceId}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID organizationId, @PathVariable UUID resourceId, @AuthenticationPrincipal UserEntity user) {
        service.deactivate(organizationId, resourceId, user);
    }
    public record ResourceRequest(@NotBlank @Size(max = 160) String name,
                                  @NotBlank @Size(max = 80) String category, @Positive int capacity) { }
    public record ResourceView(UUID id, UUID organizationId, String name, String category,
                               int capacity, boolean active, Instant createdAt, Instant updatedAt) {
        static ResourceView from(ResourceEntity resource) { return new ResourceView(resource.getId(), resource.getOrganizationId(), resource.getName(), resource.getCategory(), resource.getCapacity(), resource.isActive(), resource.getCreatedAt(), resource.getUpdatedAt()); }
    }
}

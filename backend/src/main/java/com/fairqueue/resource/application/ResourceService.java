package com.fairqueue.resource.application;

import java.util.UUID;
import com.fairqueue.identity.application.ApiProblem;
import com.fairqueue.identity.infrastructure.UserEntity;
import com.fairqueue.organization.application.OrganizationAccess;
import com.fairqueue.resource.infrastructure.ResourceEntity;
import com.fairqueue.resource.infrastructure.ResourceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceService {
    private final ResourceRepository resources;
    private final OrganizationAccess access;
    public ResourceService(ResourceRepository resources, OrganizationAccess access) { this.resources = resources; this.access = access; }
    @Transactional(readOnly = true)
    public Page<ResourceEntity> list(UUID orgId, UserEntity user, int page, int size) {
        access.requireMember(orgId, user.getId());
        return resources.findAllByOrganizationIdAndActiveTrue(orgId, PageRequest.of(Math.max(0, page), Math.clamp(size, 1, 100), Sort.by("name").ascending()));
    }
    @Transactional(readOnly = true)
    public ResourceEntity get(UUID orgId, UUID resourceId, UserEntity user) {
        access.requireMember(orgId, user.getId()); return find(orgId, resourceId);
    }
    @Transactional
    public ResourceEntity create(UUID orgId, UserEntity user, String name, String category, int capacity) {
        access.requireAdmin(orgId, user.getId());
        try { return resources.saveAndFlush(new ResourceEntity(orgId, name.strip(), category.strip(), capacity)); }
        catch (DataIntegrityViolationException exception) { throw ApiProblem.conflict("A resource with that name already exists in this organization."); }
    }
    @Transactional
    public ResourceEntity update(UUID orgId, UUID resourceId, UserEntity user, String name, String category, int capacity) {
        access.requireAdmin(orgId, user.getId());
        var resource = findForAdministration(orgId, resourceId); resource.update(name.strip(), category.strip(), capacity);
        try { return resources.saveAndFlush(resource); }
        catch (DataIntegrityViolationException exception) { throw ApiProblem.conflict("A resource with that name already exists in this organization."); }
    }
    @Transactional
    public void deactivate(UUID orgId, UUID resourceId, UserEntity user) {
        access.requireAdmin(orgId, user.getId()); findForAdministration(orgId, resourceId).deactivate();
    }
    private ResourceEntity find(UUID orgId, UUID resourceId) {
        return resources.findByIdAndOrganizationId(resourceId, orgId).orElseThrow(() -> ApiProblem.notFound("Resource not found."));
    }
    private ResourceEntity findForAdministration(UUID orgId, UUID resourceId) {
        return resources.findForAdministration(resourceId, orgId).orElseThrow(() -> ApiProblem.notFound("Resource not found."));
    }
}

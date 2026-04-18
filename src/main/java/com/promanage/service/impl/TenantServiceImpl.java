package com.promanage.service.impl;

import com.promanage.dto.request.CreateTenantRequest;
import com.promanage.dto.response.PagedResponse;
import com.promanage.dto.response.TenantResponse;
import com.promanage.entity.Tenant;
import com.promanage.exception.ResourceNotFoundException;
import com.promanage.repository.TenantRepository;
import com.promanage.service.TenantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TenantServiceImpl implements TenantService {

    private final TenantRepository tenantRepository;

    @Override
    public PagedResponse<TenantResponse> list(int page, int size) {
        PageRequest pageable = PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Tenant> result = tenantRepository.findAll(pageable);
        return PagedResponse.<TenantResponse>builder()
            .content(result.map(this::toResponse).getContent())
            .page(result.getNumber())
            .size(result.getSize())
            .totalElements(result.getTotalElements())
            .totalPages(result.getTotalPages())
            .last(result.isLast())
            .build();
    }

    @Override
    @Transactional
    public TenantResponse create(CreateTenantRequest req) {
        Tenant tenant = Tenant.builder()
            .name(req.getName())
            .slug(req.getSlug())
            .active(true)
            .build();
        tenant = tenantRepository.save(tenant);
        log.info("Tenant created: {} ({})", tenant.getName(), tenant.getSlug());
        return toResponse(tenant);
    }

    @Override
    @Transactional
    public void deactivate(UUID id) {
        Tenant tenant = tenantRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + id));
        tenant.setActive(false);
        tenantRepository.save(tenant);
        log.info("Tenant deactivated: {} ({})", tenant.getId(), tenant.getSlug());
    }

    private TenantResponse toResponse(Tenant tenant) {
        return TenantResponse.builder()
            .id(tenant.getId())
            .slug(tenant.getSlug())
            .name(tenant.getName())
            .active(tenant.isActive())
            .createdAt(tenant.getCreatedAt())
            .build();
    }
}

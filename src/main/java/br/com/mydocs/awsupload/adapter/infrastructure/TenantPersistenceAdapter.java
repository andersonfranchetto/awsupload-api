package br.com.mydocs.awsupload.adapter.infrastructure;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.repository.TenantRepository;
import br.com.mydocs.awsupload.application.port.TenantPersistencePort;
import br.com.mydocs.model.Tenant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class TenantPersistenceAdapter implements TenantPersistencePort {

    private final TenantRepository tenantRepository;

    @Override
    public Optional<Tenant> findById(final Long id) {
        return tenantRepository.findById(id);
    }
}

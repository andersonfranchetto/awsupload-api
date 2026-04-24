package br.com.mydocs.awsupload.application.port;

import br.com.mydocs.model.Tenant;

import java.util.Optional;

public interface TenantPersistencePort {
    Optional<Tenant> findById(Long id);
}

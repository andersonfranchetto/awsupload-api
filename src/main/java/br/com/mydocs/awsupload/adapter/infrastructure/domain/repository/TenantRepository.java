package br.com.mydocs.awsupload.adapter.infrastructure.domain.repository;

import br.com.mydocs.model.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
}

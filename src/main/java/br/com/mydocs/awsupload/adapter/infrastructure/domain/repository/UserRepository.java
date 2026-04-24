package br.com.mydocs.awsupload.adapter.infrastructure.domain.repository;

import br.com.mydocs.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}

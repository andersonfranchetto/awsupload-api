package br.com.mydocs.awsupload.application.port;

import br.com.mydocs.model.User;

import java.util.Optional;

public interface UserPersistencePort {
    Optional<User> findById(Long id);
}

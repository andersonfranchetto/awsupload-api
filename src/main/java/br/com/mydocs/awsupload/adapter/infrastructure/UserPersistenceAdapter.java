package br.com.mydocs.awsupload.adapter.infrastructure;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.repository.UserRepository;
import br.com.mydocs.awsupload.application.port.UserPersistencePort;
import br.com.mydocs.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class UserPersistenceAdapter implements UserPersistencePort {

    private final UserRepository userRepository;

    @Override
    public Optional<User> findById(final Long id) {
        return userRepository.findById(id);
    }
}

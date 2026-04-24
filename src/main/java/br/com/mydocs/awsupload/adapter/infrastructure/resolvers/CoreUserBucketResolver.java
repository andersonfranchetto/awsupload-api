package br.com.mydocs.awsupload.adapter.infrastructure.resolvers;

import br.com.mydocs.awsupload.application.port.TenantPersistencePort;
import br.com.mydocs.awsupload.application.port.UserPersistencePort;
import br.com.mydocs.exception.NotFoundException;
import br.com.mydocs.security.UserBucketResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoreUserBucketResolver implements UserBucketResolver {

    private final TenantPersistencePort tenantPersistencePort;
    private final UserPersistencePort userPersistencePort;

    @Override
    public Map<String, String> resolveBucket(final Long userId, final Long tenantId) {
        // Vai no banco via Tenant ou User
        log.debug("Calling database to get storageName={}", tenantId);
        return tenantPersistencePort.findById(tenantId)
                .map(tenant -> Map.of(
                        "storageName", tenant.getStorageName(),
                        "userId", String.valueOf(userId),
                        "tenantId", String.valueOf(tenantId)
                ))
                .orElseThrow(() -> new NotFoundException(String.format("Bucket data not found for tenant=%s", tenantId)));
    }

    @Override
    public Map<String, String> resolveUserInfo(final Long userId, final Long tenantId) {
        // Vai no banco via Tenant ou User
        log.debug("Calling database to get userInfo={}", userId);
        return userPersistencePort.findById(userId)
                .map(user -> Map.of(
                        "userId", String.valueOf(userId),
                        "tenantId", String.valueOf(tenantId),
                        "name", String.valueOf(user.getName()),
                        "email", String.valueOf(user.getEmail()),
                        "roles", String.valueOf(user.getRoles())
                ))
                .orElseThrow(() -> new NotFoundException(String.format("User data not found for user=%s", userId)));
    }
}

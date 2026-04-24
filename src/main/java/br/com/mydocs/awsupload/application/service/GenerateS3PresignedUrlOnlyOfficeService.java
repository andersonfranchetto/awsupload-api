package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.usecase.GenerateS3PresignedUrlOnlyOfficeUseCase;
import br.com.mydocs.resolver.UserContextCacheResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URL;

@Service
@RequiredArgsConstructor
public class GenerateS3PresignedUrlOnlyOfficeService implements GenerateS3PresignedUrlOnlyOfficeUseCase {

    private final FileStoragePort fileStoragePort;
    private final UserContextCacheResolver cacheResolver;

    @Override
    public URL execute(final String tenantId, final String userId, final String key, final Long expiresIn) {
        final String bucketName = cacheResolver.getBucket(userId, tenantId).get("storageName");
        return this.fileStoragePort.generatePresignedUrlForOnlyOffice(bucketName, key, expiresIn);
    }
}

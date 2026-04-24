package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.model.CompleteMultipartRequestDto;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.usecase.CompleteS3PresignedUrlUploadUseCase;
import br.com.mydocs.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompleteS3PresignedUrlUploadService implements CompleteS3PresignedUrlUploadUseCase {

    @Value("${aws.sqs.expires-in:900}")
    private Long expiresIn;

    private final FileStoragePort fileStoragePort;
    private final CacheService cacheService;

    @Override
    public boolean execute(final String tenantId, final String userId, final CompleteMultipartRequestDto dto) {
        final String bucketName = cacheService.getUserBucket(userId).get("storageName");
        return this.fileStoragePort.completeMultipartUpload(dto, bucketName);
    }
}

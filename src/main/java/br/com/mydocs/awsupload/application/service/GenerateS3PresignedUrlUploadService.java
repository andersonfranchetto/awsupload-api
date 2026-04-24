package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.model.CompleteMultipartRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.PreSignedUploadRequestDto;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.usecase.GenerateS3PresignedUrlUploadUseCase;
import br.com.mydocs.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GenerateS3PresignedUrlUploadService implements GenerateS3PresignedUrlUploadUseCase {

    @Value("${aws.sqs.expires-in:900}")
    private Long expiresIn;

    private final FileStoragePort fileStoragePort;
    private final CacheService cacheService;

    @Override
    public Map<String, Object> execute(final String tenantId,
                                       final String userId,
                                       final List<PreSignedUploadRequestDto> files) {
        final String bucketName = cacheService.getUserBucket(userId).get("storageName");
        return this.fileStoragePort.generateMultiplePreSignedUrlsForUpload(userId, tenantId, bucketName, files, expiresIn);
    }
}

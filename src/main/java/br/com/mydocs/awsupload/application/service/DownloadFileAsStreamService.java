package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.usecase.DownloadFileAsStreamUseCase;
import br.com.mydocs.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.InputStream;

@Service
@RequiredArgsConstructor
public class DownloadFileAsStreamService implements DownloadFileAsStreamUseCase {

    private final FileStoragePort fileStoragePort;
    private final CacheService cacheService;

    @Override
    public InputStream execute(final String key, final String userId) {
        final String bucketName = cacheService.getUserBucket(userId).get("storageName");
        return this.fileStoragePort.getFileAsStream(bucketName, key);
    }
}

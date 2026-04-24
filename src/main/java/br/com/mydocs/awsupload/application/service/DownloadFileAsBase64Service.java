package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.usecase.DownloadFileAsBase64UseCase;
import br.com.mydocs.awsupload.dto.file.FileBase64ResponseDto;
import br.com.mydocs.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DownloadFileAsBase64Service implements DownloadFileAsBase64UseCase {

    private final FileStoragePort fileStoragePort;
    private final CacheService cacheService;

    @Override
    public FileBase64ResponseDto execute(final String key, final String userId) {
        final String bucketName = cacheService.getUserBucket(userId).get("storageName");
        return this.fileStoragePort.getFileAsBase64(bucketName, key);
    }
}

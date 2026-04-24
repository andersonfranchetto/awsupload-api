package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteResponseDto;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.port.listener.QueueMetadataProducerPort;
import br.com.mydocs.awsupload.application.usecase.DeleteFileUseCase;
import br.com.mydocs.service.CacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeleteFileService implements DeleteFileUseCase {

    private final CacheService cacheService;
    private final FileStoragePort fileStoragePort;

    @Override
    public FileDeleteResponseDto execute(final List<String> keys, final String userId) {
        final String bucketName = cacheService.getUserBucket(userId).get("storageName");
        return fileStoragePort.deleteFiles(bucketName, keys);
    }
}

package br.com.mydocs.awsupload.adapter.infrastructure;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.model.CompleteMultipartRequestDto;
import br.com.mydocs.awsupload.adapter.infrastructure.utils.KeyUtils;
import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteResponseDto;
import br.com.mydocs.awsupload.adapter.web.dto.PreSignedUploadRequestDto;
import br.com.mydocs.awsupload.application.enums.EventTypeEnum;
import br.com.mydocs.awsupload.application.enums.StatusFileEnum;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.port.listener.QueueMetadataProducerPort;
import br.com.mydocs.awsupload.dto.file.FileBase64ResponseDto;
import br.com.mydocs.awsupload.dto.file.FileMetadataDto;
import br.com.mydocs.awsupload.dto.file.UploadMetadataDto;
import br.com.mydocs.exception.PresignedUrlGenerationException;
import jakarta.annotation.Nonnull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CompleteMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.CompletedMultipartUpload;
import software.amazon.awssdk.services.s3.model.CompletedPart;
import software.amazon.awssdk.services.s3.model.CreateMultipartUploadRequest;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Error;
import software.amazon.awssdk.services.s3.model.UploadPartRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class FileStorageAdapter implements FileStoragePort {

    private static final String X_AMZ_META_USER_ID = "user_id";
    private static final String X_AMZ_META_TENANT_ID = "tenant_id";
    private static final String X_AMZ_META_DIRECTORY_PATH = "directory_path";
    private static final String X_AMZ_META_DIRECTORY_PATH_ID = "directory_path_id";
    private static final String X_AMZ_META_FILENAME = "original_file_name";

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final QueueMetadataProducerPort queueMetadataProducerPort;

    @Override
    public void updateFile(final String storage, final String key, final byte[] content, final String contentType) {
        try {
            log.info("Updating file to S3: bucket={}, key={}, contentSize={}", storage, key, content.length);

            final PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(storage)
                    .key(key)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(request, RequestBody.fromBytes(content));

            log.info("Upload complete for {}", key);
        } catch (final Exception e) {
            log.error("Error uploading file to S3: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to upload to S3", e);
        }
    }

    @Override
    public FileMetadataDto getFileMetadata(final String storage, final String key) {
        final HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(storage)
                .key(key)
                .build();

        final HeadObjectResponse response = s3Client.headObject(request);

        final String fileName = extractFileName(key);
        final String extension = extractExtension(fileName);

        return FileMetadataDto.builder()
                .name(fileName)
                .extension(extension)
                .size(response.contentLength())
                .contentType(response.contentType())
                .build();
    }

    @Override
    public URL generatePresignedUrlForOnlyOffice(final String storage, final String key, final Long expiresIn) {
        final GetObjectRequest objectRequest = GetObjectRequest.builder()
                .bucket(storage)
                .key(key)
                .build();

        final GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(expiresIn))
                .getObjectRequest(objectRequest)
                .build();


        final PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);
        log.info("Presigned URL: [{}]", presignedRequest.url().toString());
        log.info("HTTP method: [{}]", presignedRequest.httpRequest().method());

        return presignedRequest.url();
    }

    @Override
    public Map<String, Object> generateMultiplePreSignedUrlsForUpload(final String userId,
                                                                      final String tenantId,
                                                                      final String storage,
                                                                      final List<PreSignedUploadRequestDto> files,
                                                                      final Long expiresInSeconds) {
        try {
            final List<UploadMetadataDto> metadataBatch = new ArrayList<>();
            // Definimos um threshold, ex: 100MB. Acima disso, usamos Multipart.
            final long MULTIPART_THRESHOLD = 100 * 1024 * 1024;

            final List<Map<String, Object>> uploadUrls = files.stream()
                    .map(file -> {
                        final String fileId = file.getDirectory().getId();

                        final String fileKey = KeyUtils.buildImmutableKeyWithOriginalName(
                                fileId,
                                file.getFileMetadata().getName(),
                                file.getFileMetadata().getExtension()
                        );

                        final long fileSize = file.getFileMetadata().getSize();
                        final Map<String, Object> responseMap = new HashMap<>();
                        responseMap.put("key", fileKey);
                        responseMap.put("fileId", fileId);
                        responseMap.put("contentType", file.getFileMetadata().getContentType());

                        if (fileSize > MULTIPART_THRESHOLD) {
                            // --- LÓGICA MULTIPART ---
                            log.info("Iniciando MULTIPART para arquivo grande: {} ({} bytes)", fileKey, fileSize);

                            final Map<String, String> metadata = buildHeaderMetadata(tenantId, userId, file);

                            final CreateMultipartUploadRequest createRequest =
                                    CreateMultipartUploadRequest
                                            .builder()
                                            .bucket(storage)
                                            .key(fileKey)
                                            .contentType(file.getFileMetadata().getContentType())
                                            .metadata(metadata)
                                            .build();

                            final String uploadId = s3Client.createMultipartUpload(createRequest).uploadId();

                            // Calculamos quantas partes de 5MB são necessárias
                            final int partSize = 5 * 1024 * 1024;
                            final int totalParts = (int) Math.ceil((double) fileSize / partSize);
                            final List<String> partUrls = new ArrayList<>();

                            for (int i = 1; i <= totalParts; i++) {
                                final UploadPartRequest partRequest = UploadPartRequest.builder()
                                        .bucket(storage).key(fileKey).uploadId(uploadId).partNumber(i).build();
                                partUrls.add(s3Presigner.presignUploadPart(b -> b.signatureDuration(Duration.ofSeconds(expiresInSeconds))
                                        .uploadPartRequest(partRequest)).url().toString());
                            }

                            responseMap.put("uploadId", uploadId);
                            responseMap.put("urls", partUrls);
                            responseMap.put("isMultipart", true);
                            responseMap.put("eventType", "MULTIPART_UPLOAD");
                        } else {
                            // --- LÓGICA SINGLE (PRESIGNED PUT) ---
                            final PutObjectRequest objectRequest = this.buildUploadPutObjectRequest(tenantId, userId, storage, fileKey, file);
                            final PresignedPutObjectRequest presignedRequest = s3Presigner.presignPutObject(b -> b.signatureDuration(Duration.ofSeconds(expiresInSeconds))
                                    .putObjectRequest(objectRequest));

                            responseMap.put("url", presignedRequest.url().toString());
                            responseMap.put("method", "PUT");
                            responseMap.put("isMultipart", false);
                            responseMap.put("eventType", "UPLOAD");
                        }

                        metadataBatch.add(UploadMetadataDto.builder()
                                .contentLength(fileSize)
                                .contentType(file.getFileMetadata().getContentType())
                                .originalName(file.getFileMetadata().getName())
                                .eTag("PENDING")
                                .logicalPath(this.getLogicalPath(file))
                                .status(StatusFileEnum.PENDING_UPLOAD)
                                .key(fileKey)
                                .directory(file.getDirectory())
                                .bucket(storage)
                                .tenantId(tenantId)
                                .createdBy(userId)
                                .build());

                        return responseMap;
                    }).toList();

            log.info("📤 Emitindo evento PRE_UPLOAD para {} itens", metadataBatch.size());
            queueMetadataProducerPort.emitFileUploadEvent(EventTypeEnum.UPLOAD, metadataBatch);

            return Map.of("uploadUrls", uploadUrls);
        } catch (final Exception ex) {
            log.error("Error generating URLs: {}", ex.getMessage());
            throw new PresignedUrlGenerationException("Erro ao gerar URLs", ex);
        }
    }

    @Override
    public boolean completeMultipartUpload(final CompleteMultipartRequestDto dto, final String bucket) {
        final List<CompletedPart> completedParts = dto.parts().stream()
                .map(p -> CompletedPart.builder()
                        .partNumber(p.partNumber())
                        .eTag(p.eTag())
                        .build())
                .toList();

        final CompletedMultipartUpload completedMultipartUpload = CompletedMultipartUpload.builder()
                .parts(completedParts)
                .build();

        final CompleteMultipartUploadRequest completeRequest = CompleteMultipartUploadRequest.builder()
                .bucket(bucket)
                .key(dto.key())
                .uploadId(dto.uploadId())
                .multipartUpload(completedMultipartUpload)
                .build();

        s3Client.completeMultipartUpload(completeRequest);

        log.info("Multipart upload finalizado com sucesso para a key: {}", dto.key());

        return true;
    }

    @Override
    public FileBase64ResponseDto getFileAsBase64(final String storage, final String key) {
        log.info("Reading file '{}' as Base64 from bucket {}", key, storage);

        try {
            final ResponseBytes<GetObjectResponse> responseBytes = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder()
                            .bucket(storage)
                            .key(key)
                            .build()
            );

            final byte[] bytes = responseBytes.asByteArray();

            return FileBase64ResponseDto.builder()
                    .base64(Base64.getEncoder().encodeToString(bytes))
                    .contentLength(bytes.length)
                    .contentType(responseBytes.response().contentType())
                    .build();

        } catch (final NoSuchKeyException e) {
            throw new RuntimeException(
                    String.format("[getFileAsBase64] File with key '%s' not found in bucket '%s'", key, storage)
            );
        } catch (final Exception e) {
            throw new RuntimeException("[getFileAsBase64] Error reading file from S3: " + e.getMessage(), e);
        }
    }

    @Override
    public InputStream getFileAsStream(final String storage, final String key) {
        log.info("Reading file '{}' as Stream from bucket {}", key, storage);

        try {
            final GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(storage)
                    .key(key)
                    .build();

            return s3Client.getObject(request);

        } catch (final NoSuchKeyException e) {
            throw new RuntimeException(
                    String.format("[getFileAsStream] File with key '%s' not found in bucket '%s'", key, storage)
            );
        } catch (final Exception e) {
            throw new RuntimeException("[getFileAsStream] Error reading file from S3: " + e.getMessage(), e);
        }
    }

    @Override
    public FileDeleteResponseDto deleteFiles(final String storage, final List<String> keys) {

        final List<ObjectIdentifier> objects = keys.stream()
                .map(key -> ObjectIdentifier.builder().key(key).build())
                .toList();

        final Delete delete = Delete.builder()
                .objects(objects)
                .build();

        final DeleteObjectsRequest request = DeleteObjectsRequest.builder()
                .bucket(storage)
                .delete(delete)
                .build();

        final DeleteObjectsResponse response = s3Client.deleteObjects(request);

        if (response.hasErrors()) {
            response.errors().forEach(err -> {
                log.error("Erro no S3 - Key: {}, Code: {}, Message: {}",
                        err.key(), err.code(), err.message());
            });
        }

        final int requested = keys.size();
        final int deleted = response.deleted() != null ? response.deleted().size() : 0;

        final List<String> failedKeys = response.errors() == null
                ? List.of()
                : response.errors().stream()
                .map(S3Error::key)
                .toList();

        log.info(
                "S3 batch delete completed. Requested: [{}], Deleted: [{}], Failed: [{}], Bucket: [{}]",
                requested,
                deleted,
                failedKeys.size(),
                storage
        );

        if (!failedKeys.isEmpty()) {
            log.warn("Failed to delete keys from bucket [{}]: {}", storage, failedKeys);
        }

        return FileDeleteResponseDto.builder()
                .requested(requested)
                .deleted(deleted)
                .failedKeys(failedKeys)
                .build();
    }

    private PutObjectRequest buildUploadPutObjectRequest(
            final String tenantId,
            final String userId,
            final String storage,
            final String fileKey,
            final PreSignedUploadRequestDto file) {

        log.info("Iniciando buildPutObjectRequest - tenantId={}, storage={}, fileName={}",
                tenantId, storage, file.getFileMetadata().getName());

        final Map<String, String> metadata = buildHeaderMetadata(tenantId, userId, file);

        final PutObjectRequest request = PutObjectRequest.builder()
                .bucket(storage)
                .key(fileKey)
                .contentType(file.getFileMetadata().getContentType())
                .contentLength(file.getFileMetadata().getSize())
                .metadata(metadata)
                .build();

        log.info("PutObjectRequest criado com sucesso: bucket={}, key={}, contentType={}",
                storage, fileKey, file.getFileMetadata().getContentType());

        return request;
    }

    @Nonnull
    private static Map<String, String> buildHeaderMetadata(final String tenantId, final String userId, final PreSignedUploadRequestDto file) {
        final String directoryPath = file.getDirectory().getPath();
        final String directoryPathId = file.getDirectory().getId();
        final String originalFileName = file.getFileMetadata().getName();

        final String webkitPath = file.getWebKitRelativePath();

        final String relativePath = Optional.ofNullable(webkitPath)
                .map(Paths::get)
                .map(Path::getParent)
                .map(Path::toString)
                .orElse("");

        final Map<String, String> metadata = new HashMap<>(Map.of(
                X_AMZ_META_TENANT_ID, tenantId,
                X_AMZ_META_USER_ID, userId,
                X_AMZ_META_DIRECTORY_PATH_ID, directoryPathId,
                X_AMZ_META_FILENAME, KeyUtils.sanitizeString(originalFileName)
        ));

        if (StringUtils.isNoneEmpty(relativePath)) {
            metadata.put(X_AMZ_META_DIRECTORY_PATH, KeyUtils.sanitizeSegmentPath(directoryPath.concat("/").concat(relativePath)));
        } else {
            metadata.put(X_AMZ_META_DIRECTORY_PATH, KeyUtils.sanitizeSegmentPath(directoryPath));
        }

        log.info("""
                        PutObjectRequest metadata:
                          - userId: {}
                          - tenantId: {}
                          - directoryPath: {}
                          - directoryPathId: {}
                          - originalFileName: {}
                        """,
                metadata.get(X_AMZ_META_USER_ID),
                metadata.get(X_AMZ_META_TENANT_ID),
                metadata.get(X_AMZ_META_DIRECTORY_PATH),
                metadata.get(X_AMZ_META_DIRECTORY_PATH_ID),
                metadata.get(X_AMZ_META_FILENAME)
        );

        log.debug("Metadados incluidos no header={}", metadata);
        return metadata;
    }

    private String extractFileName(final String key) {
        final int lastSlash = key.lastIndexOf('/');
        return lastSlash >= 0 ? key.substring(lastSlash + 1) : key;
    }

    private String extractExtension(final String fileName) {
        final int lastDot = fileName.lastIndexOf('.');
        return lastDot >= 0 ? fileName.substring(lastDot) : "";
    }

    private String getLogicalPath(final PreSignedUploadRequestDto file) {
        final String webkitPath = file.getWebKitRelativePath();

        if (StringUtils.isNotEmpty(webkitPath)) {
            return String.format("%s/%s", file.getDirectory().getPath(), webkitPath);
        }

        return file.getDirectory().getPath();
    }
}

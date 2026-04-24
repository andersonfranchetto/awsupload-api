package br.com.mydocs.awsupload.adapter.infrastructure.events.consumers;

import br.com.mydocs.awsupload.application.enums.EventTypeEnum;
import br.com.mydocs.awsupload.application.enums.StatusFileEnum;
import br.com.mydocs.awsupload.application.port.listener.QueueMetadataProducerPort;
import br.com.mydocs.awsupload.dto.directory.DirectoryDto;
import br.com.mydocs.awsupload.dto.file.UploadMetadataDto;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class AwsSQSConsumer {


    private final S3AsyncClient s3AsyncClient;
    private final QueueMetadataProducerPort queueMetadataProducerPort;

    @SqsListener(value = "${aws.sqs.upload-url}", factory = "defaultSqsListenerContainerFactory")
    public void objectCreatedListener(@Payload final String rawJson) {
        try {
            final ObjectMapper mapper = new ObjectMapper();
            final JsonNode root = mapper.readTree(rawJson);
            final JsonNode records = root.get("Records");

            if (records != null && records.isArray()) {
                for (final JsonNode record : records) {
                    final String bucketName = record.at("/s3/bucket/name").asText();
                    final String encodedKey = record.at("/s3/object/key").asText();

                    final String decodedKey = URLDecoder.decode(encodedKey, StandardCharsets.UTF_8);

                    log.info("📥 Processando novo arquivo do SQS: {}/{}", bucketName, decodedKey);

                    processUploadedFile(bucketName, decodedKey)
                            .join();
                }
            }
        } catch (final Exception e) {
            log.error("❌ Erro ao processar mensagem do SQS: {}", e.getMessage());
            throw new RuntimeException("Falha no processamento do evento S3", e);
        }
    }

    public CompletableFuture<Void> processUploadedFile(final String bucketName, final String decodedKey) {
        return fetchS3Metadata(bucketName, decodedKey)
                .thenCompose(headObjectResponse -> buildUploadMetadata(headObjectResponse, bucketName, decodedKey))
                .thenAccept(uploadMetadataDto ->
                        queueMetadataProducerPort.emitFileUploadEvent(EventTypeEnum.UPLOAD, uploadMetadataDto)
                )
                .exceptionally(ex -> {
                    log.error("❌ [UPLOAD] Erro | bucket={} | key={}", bucketName, decodedKey, ex);
                    return null;
                });
    }

    private CompletableFuture<UploadMetadataDto> buildUploadMetadata(
            final HeadObjectResponse response,
            final String bucketName,
            final String decodedKey) {

        try {
            log.debug("🔍 Extraindo metadados do S3 para o arquivo: {}/{}", bucketName, decodedKey);

            final String tenantId = response.metadata().get("tenant_id");
            final String directoryId = response.metadata().get("directory_path_id");
            final String directoryPath = response.metadata().get("directory_path");
            final String originalName = response.metadata().get("original_file_name");

            if (tenantId == null || directoryId == null || originalName == null) {
                return CompletableFuture.failedFuture(
                        new IllegalArgumentException("Metadados obrigatórios ausentes")
                );
            }

            final UploadMetadataDto dto = UploadMetadataDto.builder()
                    .bucket(bucketName)
                    .key(decodedKey)
                    .contentLength(response.contentLength())
                    .contentType(response.contentType())
                    .eTag(response.eTag())
                    .tenantId(tenantId)
                    .originalName(originalName)
                    .directory(DirectoryDto.builder()
                            .id(directoryId)
                            .path(directoryPath)
                            .build())
                    .status(StatusFileEnum.SUCCESS)
                    .build();

            log.debug("✅ [UPLOAD] Processando metadados: bucket={} | key={} | tenantId={}, directoryId={}, directoryPath={}, originalName={}",
                    bucketName, decodedKey, tenantId, directoryId, directoryPath, originalName);

            return CompletableFuture.completedFuture(dto);

        } catch (final Exception e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    private CompletableFuture<HeadObjectResponse> fetchS3Metadata(final String bucket, final String key) {
        return s3AsyncClient.headObject(HeadObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build());
    }
}
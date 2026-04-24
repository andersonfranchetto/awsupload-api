package br.com.mydocs.awsupload.adapter.infrastructure.events.producers;

import br.com.mydocs.awsupload.application.enums.EventTypeEnum;
import br.com.mydocs.awsupload.application.port.listener.QueueMetadataProducerPort;
import br.com.mydocs.awsupload.dto.file.DeleteMetadataDto;
import br.com.mydocs.awsupload.dto.file.FileEventDto;
import br.com.mydocs.awsupload.dto.file.UploadMetadataDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;


@Slf4j
@Service
@RequiredArgsConstructor
public class RabbitMQProducer implements QueueMetadataProducerPort {

    @Value("${spring.rabbitmq.exchanges.file-events}")
    private String fileEventsExchange;

    @Value("${spring.rabbitmq.routing-keys.file-created}")
    private String fileCreatedRoutingKey;

    @Value("${spring.rabbitmq.routing-keys.file-reconciled}")
    private String fileReconciledRoutingKey;

    @Value("${spring.rabbitmq.routing-keys.file-deleted}")
    private String fileDeletedRoutingKey;

    private final RabbitTemplate rabbitTemplate;

    @Override
    public void emitFileUploadEvent(final EventTypeEnum eventType, final UploadMetadataDto fileInfo) {
        try {
            final FileEventDto<UploadMetadataDto> event = createFileEvent(eventType, fileInfo, Instant.now());

            log.info(
                    "Publishing file event → [reconcile-routing] exchange='{}', routingKey='{}', payload={}",
                    fileEventsExchange,
                    fileReconciledRoutingKey,
                    event
            );

            rabbitTemplate.convertAndSend(
                    fileEventsExchange,
                    fileReconciledRoutingKey,
                    event
            );

        } catch (final Exception e) {
            log.error("❌ Error emitting file event", e);
        }
    }

    @Override
    public void emitFileUploadEvent(final EventTypeEnum eventType, final List<UploadMetadataDto> fileInfo) {
        try {
            final FileEventDto<List<UploadMetadataDto>> event =
                    createFileEvent(eventType, fileInfo, Instant.now());

            log.info(
                    "Publishing file event → [creating-route] exchange='{}', routingKey='{}', payload={}",
                    fileEventsExchange,
                    fileCreatedRoutingKey,
                    event
            );

            rabbitTemplate.convertAndSend(
                    fileEventsExchange,
                    fileCreatedRoutingKey,
                    event
            );

        } catch (final Exception e) {
            log.error("❌ Error emitting file event", e);
        }
    }

    @Override
    public void emitFileDeleteEvent(final EventTypeEnum eventType, final DeleteMetadataDto fileInfo) {
        log.debug("implementação do método emitFileDeleteEvent ainda não realizada");
        try {

            final FileEventDto<DeleteMetadataDto> event =
                    createFileEvent(eventType, fileInfo, Instant.now());

            log.info(
                    "Publishing file event → exchange='{}', routingKey='{}', payload={}",
                    fileEventsExchange,
                    fileDeletedRoutingKey,
                    event
            );

            rabbitTemplate.convertAndSend(
                    fileEventsExchange,
                    fileDeletedRoutingKey,
                    event
            );

        } catch (final Exception e) {
            log.error("Error emitting file event: {}", e.getMessage(), e);
        }
    }

    private static <T> FileEventDto<T> createFileEvent(
            final EventTypeEnum eventType,
            final T file,
            final Instant occurredAt) {
        return FileEventDto.<T>builder()
                .eventType(eventType)
                .file(file)
                .occurredAt(occurredAt)
                .build();
    }
}

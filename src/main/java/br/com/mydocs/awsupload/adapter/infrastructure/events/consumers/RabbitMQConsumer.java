package br.com.mydocs.awsupload.adapter.infrastructure.events.consumers;

import br.com.mydocs.awsupload.dto.file.FileEventDeleteDto;
import br.com.mydocs.awsupload.application.usecase.DeleteFileUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RabbitMQConsumer {

    private final DeleteFileUseCase fileUseCase;

        /**
     * Processa eventos de deleção em lote.
     */
    @RabbitListener(queues = {"${spring.rabbitmq.queues.file-deletion}"})
    public void onSingleDeletionEvent(@Payload final FileEventDeleteDto event) {
        try {
            fileUseCase.execute(event.getKeys(), event.getUserId());
        } catch (final Exception e) {
            log.error("Critical failure deleting file keys: [{}] | Error: {} | Stacktrace: {}", event.getKeys(), e.getMessage(), e.getStackTrace());
        }
    }
}

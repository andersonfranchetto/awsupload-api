package br.com.mydocs.awsupload.application.port.listener;

import br.com.mydocs.awsupload.application.enums.EventTypeEnum;
import br.com.mydocs.awsupload.dto.file.DeleteMetadataDto;
import br.com.mydocs.awsupload.dto.file.UploadMetadataDto;

import java.util.List;

public interface QueueMetadataProducerPort {

    /**
     * Emite um evento de arquivo (File Event) para o RabbitMQ, informando a outros serviços
     * sobre uma alteração específica no estado de um arquivo (criação, atualização, exclusão, etc.).
     * <p>
     * com o tipo de evento e os metadados do arquivo, e o envia para uma *exchange*
     * do RabbitMQ definida pela constante {@code FILE_EVENT_PATTERN}.
     *
     * @param eventType O tipo de evento ocorrido, definido pelo enum {@link EventTypeEnum} (ex: UPDATE, DELETE).
     * @param fileInfo O DTO {@link UploadMetadataDto} contendo os metadados essenciais do arquivo que sofreu a alteração.
     * @throws RuntimeException Qualquer exceção lançada durante a conversão ou o envio da mensagem ao RabbitMQ é capturada, logada e a execução é encerrada.
     */
    void emitFileUploadEvent(EventTypeEnum eventType, UploadMetadataDto fileInfo);

    /**
     * Emite um evento de arquivo (File Event) para o RabbitMQ, informando a outros serviços
     * sobre uma alteração específica no estado de um arquivo (criação, atualização, exclusão, etc.).
     * <p>
     * com o tipo de evento e os metadados do arquivo, e o envia para uma *exchange*
     * do RabbitMQ definida pela constante {@code FILE_EVENT_PATTERN}.
     *
     * @param eventType O tipo de evento ocorrido, definido pelo enum {@link EventTypeEnum} (ex: UPDATE, DELETE).
     * @param fileInfo O DTO {@link UploadMetadataDto} contendo os metadados essenciais do arquivo que sofreu a alteração.
     * @throws RuntimeException Qualquer exceção lançada durante a conversão ou o envio da mensagem ao RabbitMQ é capturada, logada e a execução é encerrada.
     */
    void emitFileUploadEvent(EventTypeEnum eventType, List<UploadMetadataDto> fileInfo);


    /**
     * Emite um evento de arquivo (File Event) para o RabbitMQ, informando a outros serviços
     * sobre uma alteração específica no estado de um arquivo (criação, atualização, exclusão, etc.).
     * <p>
     * com o tipo de evento e os metadados do arquivo, e o envia para uma *exchange*
     * do RabbitMQ definida pela constante {@code FILE_EVENT_PATTERN}.
     *
     * @param eventType O tipo de evento ocorrido, definido pelo enum {@link EventTypeEnum} (ex: UPDATE, DELETE).
     * @param fileInfo O DTO {@link DeleteMetadataDto} contendo os metadados essenciais do arquivo que sofreu a alteração.
     * @throws RuntimeException Qualquer exceção lançada durante a conversão ou o envio da mensagem ao RabbitMQ é capturada, logada e a execução é encerrada.
     */
    void emitFileDeleteEvent(EventTypeEnum eventType, DeleteMetadataDto fileInfo);
}

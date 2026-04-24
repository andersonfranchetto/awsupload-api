package br.com.mydocs.awsupload.adapter.web.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Documentação da API de eventos de upload.
 *
 * Define os contratos de endpoints para receber e processar eventos de upload
 * de arquivos com garantia de idempotência via Redis.
 */
@Tag(
    name = "Upload Events",
    description = "Endpoints para processar eventos de upload de arquivos com idempotência via Redis"
)
public interface UploadEventControllerDoc {

    /**
     * Recebe e processa um evento de upload de arquivo.
     *
     * Este endpoint é interno e recebe eventos que foram disparados após um arquivo
     * ser enviado para o S3. O evento contém os metadados do arquivo e é processado
     * de forma idempotente (se o mesmo evento chegar duas vezes, apenas é processado uma vez).
     *
     * Fluxo de processamento:
     * 1. Desserializa o JSON do evento em UploadEventDto
     * 2. Valida se o eventId é válido (não nulo/vazio)
     * 3. Verifica idempotência via Redis (Se já foi processado, retorna imediatamente)
     * 4. Processa os metadados do arquivo (tamanho, tipo MIME, etc)
     * 5. Emite o evento para a fila RabbitMQ para consumo por outros serviços
     * 6. Marca o evento como processado no Redis (TTL: 24 horas)
     *
     * @param eventRaw JSON do evento em string contendo:
     *                 - eventId: UUID único do evento
     *                 - bucket: Nome do bucket S3
     *                 - key: Chave do arquivo no S3
     *                 - contentLength: Tamanho do arquivo em bytes
     *                 - contentType: Tipo MIME do arquivo
     *                 - eTag: Hash do arquivo (ETag do S3)
     *                 - tenantId: ID do tenant/organização
     *                 - createdBy: ID do usuário que fez upload
     *                 - originalName: Nome original do arquivo
     *                 - directory: Objeto com id e path do diretório
     *
     * @return ResponseEntity<Void> com status:
     *         - 200 OK: Evento processado com sucesso ou duplicado (idempotente)
     *         - 400 Bad Request: eventId inválido (nulo ou vazio)
     *         - 500 Internal Server Error: Erro ao processar o evento
     *
     * @throws IllegalArgumentException se eventId for nulo ou vazio
     * @throws RuntimeException se houver erro ao processar o evento
     */
    @Operation(
        summary = "Processar evento de upload",
        description = "Recebe um evento de upload e processa com garantia de idempotência"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Evento processado com sucesso ou duplicado (idempotente)",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Erro de validação - eventId inválido (nulo ou vazio)",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro interno ao processar o evento",
            content = @Content(mediaType = "application/json")
        )
    })
    @PostMapping("/uploaded")
    ResponseEntity<Void> onUploaded(
        @RequestBody final String eventRaw
    );
}



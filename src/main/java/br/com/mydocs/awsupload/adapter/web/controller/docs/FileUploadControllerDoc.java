package br.com.mydocs.awsupload.adapter.web.controller.docs;

import br.com.mydocs.annotation.JwtClaim;
import br.com.mydocs.awsupload.adapter.infrastructure.domain.model.CompleteMultipartRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.PreSignedUploadRequestDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/**
 * Documentação da API de upload de arquivos.
 * Define os contratos para gerar URLs pré-assinadas do S3.
 */
@Tag(
    name = "File Upload",
    description = "Endpoints para gerar URLs pré-assinadas para upload de arquivos no S3"
)
@SecurityRequirement(name = "Bearer Authentication")
public interface FileUploadControllerDoc {

    /**
     * Gera URLs pré-assinadas para upload de múltiplos arquivos no S3.
     *
     * Este endpoint permite que o cliente obtenha URLs pré-assinadas do S3
     * para fazer upload de arquivos diretamente sem passar pela API.
     *
     * Fluxo:
     * 1. Recebe lista de arquivos com metadados
     * 2. Para cada arquivo, gera uma URL pré-assinada
     * 3. Retorna mapa com fileKey → presigned URL
     *
     * @param files Lista de arquivos para upload contendo:
     *              - fileName: Nome do arquivo
     *              - directoryPathId: ID do diretório
     *              - directoryPath: Path completo do diretório
     * @param tenantId ID do tenant (extraído do JWT)
     * @param userId ID do usuário (extraído do JWT)
     *
     * @return ResponseEntity com mapa contendo:
     *         - fileKey: Chave gerada para o arquivo no S3
     *         - presignedUrl: URL pré-assinada para upload
     *         - expiresIn: Tempo de expiração em segundos
     *
     * @throws IllegalArgumentException se a lista estiver vazia
     * @throws RuntimeException se houver erro ao gerar URLs
     */
    @Operation(
        summary = "Gerar URLs pré-assinadas para upload",
        description = "Gera URLs pré-assinadas do S3 para múltiplos arquivos"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "URLs pré-assinadas geradas com sucesso",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Erro de validação na requisição",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Sem autenticação (token JWT inválido)",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro ao gerar URLs pré-assinadas",
            content = @Content(mediaType = "application/json")
        )
    })
    ResponseEntity<Map<String, Object>> generatePresignedUrls(
            @RequestBody List<PreSignedUploadRequestDto> files,
            @JwtClaim("jti") @Parameter(hidden = true) String tenantId,
            @JwtClaim("sub") @Parameter(hidden = true) String userId);

    /**
     * Finaliza o processo de Multipart Upload no S3.
     *
     * Este endpoint deve ser chamado pelo cliente após o upload bem-sucedido de
     * todas as partes (chunks) de um arquivo grande. Ele solicita que o S3
     * realize a montagem (merge) das partes em um único objeto.
     *
     * Fluxo:
     * 1. Recebe o uploadId e a lista de ETags de cada parte enviada.
     * 2. Valida e ordena as partes conforme exigido pela AWS.
     * 3. Consolida o arquivo no S3.
     * 4. O S3, ao finalizar, dispara o evento de criação que será processado pelo SQS.
     *
     * @param request DTO contendo:
     * - uploadId: Identificador único da transação de upload.
     * - key: Chave (path) do arquivo no S3.
     * - parts: Lista de pares (partNumber, eTag).
     * @param tenantId ID do tenant (extraído do JWT ou parâmetro).
     * @param userId ID do usuário (extraído do JWT ou parâmetro).
     *
     * @return ResponseEntity com mensagem de confirmação e a chave do arquivo.
     *
     * @throws IllegalArgumentException se o uploadId ou a lista de partes forem inválidos.
     * @throws RuntimeException se houver erro na comunicação com o SDK da AWS.
     */
    @Operation(
            summary = "Concluir Multipart Upload",
            description = "Finaliza a montagem das partes de um arquivo grande no S3 após o upload dos chunks"
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Arquivo consolidado com sucesso no S3",
                    content = @Content(mediaType = "application/json")
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados de finalização inválidos ou partes faltando",
                    content = @Content(mediaType = "application/json")
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Usuário não autenticado",
                    content = @Content(mediaType = "application/json")
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno ao processar a finalização no S3",
                    content = @Content(mediaType = "application/json")
            )
    })
    ResponseEntity<Map<String, String>> completeMultipartUpload(
            @RequestBody final CompleteMultipartRequestDto request,
            @JwtClaim("jti") @Parameter(hidden = true) String tenantId,
            @JwtClaim("sub") @Parameter(hidden = true) String userId);
}

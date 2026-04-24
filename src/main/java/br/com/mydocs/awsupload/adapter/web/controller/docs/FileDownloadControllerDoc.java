package br.com.mydocs.awsupload.adapter.web.controller.docs;

import br.com.mydocs.annotation.JwtClaim;
import br.com.mydocs.awsupload.adapter.web.dto.FileUrlRequestDto;
import br.com.mydocs.awsupload.dto.file.FileBase64ResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Documentação da API de download de arquivos.
 * Define os contratos para baixar arquivos do S3.
 */
@Tag(
    name = "File Download",
    description = "Endpoints para baixar arquivos do S3 em diferentes formatos"
)
@SecurityRequirement(name = "Bearer Authentication")
public interface FileDownloadControllerDoc {

    /**
     * Baixa um arquivo do S3 em formato Base64.
     *
     * Este endpoint permite que o cliente obtenha o conteúdo de um arquivo
     * armazenado no S3 codificado em Base64.
     *
     * Fluxo:
     * 1. Valida a requisição (fileKey obrigatório)
     * 2. Verifica permissões do usuário
     * 3. Recupera o arquivo do S3
     * 4. Codifica em Base64
     * 5. Retorna resposta com dados codificados
     *
     * @param dto Objeto contendo:
     *            - fileKey: Chave do arquivo no S3
     *            - fileName: Nome do arquivo (metadado)
     * @param userId ID do usuário (extraído do JWT)
     *
     * @return ResponseEntity com objeto contendo:
     *         - fileName: Nome do arquivo
     *         - fileContent: Conteúdo do arquivo em Base64
     *         - contentType: Tipo MIME do arquivo
     *
     * @throws IllegalArgumentException se fileKey for inválido
     * @throws RuntimeException se houver erro ao baixar
     */
    @Operation(
        summary = "Baixar arquivo em Base64",
        description = "Recupera arquivo do S3 e retorna conteúdo codificado em Base64"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Arquivo baixado com sucesso",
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
            responseCode = "403",
            description = "Sem permissão para acessar este arquivo",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Arquivo não encontrado",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro ao baixar arquivo",
            content = @Content(mediaType = "application/json")
        )
    })
    @PostMapping("/download/base64")
    ResponseEntity<FileBase64ResponseDto> downlodFileAsBase64(
            @Valid @RequestBody FileUrlRequestDto dto,
            @JwtClaim("sub") @Parameter(hidden = true) String userId);

    /**
     * Baixa um arquivo do S3 como stream (download direto).
     *
     * Este endpoint permite que o cliente baixe um arquivo como stream,
     * ideal para arquivos grandes ou para fazer download direto no navegador.
     *
     * Fluxo:
     * 1. Valida a requisição (fileKey obrigatório)
     * 2. Verifica permissões do usuário
     * 3. Recupera o arquivo do S3 como stream
     * 4. Retorna com headers apropriados (Content-Disposition, etc)
     *
     * @param dto Objeto contendo:
     *            - fileKey: Chave do arquivo no S3
     *            - fileName: Nome do arquivo (para download)
     * @param userId ID do usuário (extraído do JWT)
     *
     * @return ResponseEntity com stream do arquivo
     *         Headers: Content-Disposition: attachment; filename=...
     *
     * @throws IllegalArgumentException se fileKey for inválido
     * @throws RuntimeException se houver erro ao baixar
     */
    @Operation(
        summary = "Baixar arquivo como stream",
        description = "Recupera arquivo do S3 e retorna como stream para download direto"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Arquivo disponível para download",
            content = @Content(mediaType = "application/octet-stream")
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
            responseCode = "403",
            description = "Sem permissão para acessar este arquivo",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Arquivo não encontrado",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro ao baixar arquivo",
            content = @Content(mediaType = "application/json")
        )
    })
    @PostMapping("/download/stream")
    ResponseEntity<InputStreamResource> downloadFileAsStream(
            @Valid @RequestBody FileUrlRequestDto dto,
            @JwtClaim("sub") @Parameter(hidden = true) String userId);
}

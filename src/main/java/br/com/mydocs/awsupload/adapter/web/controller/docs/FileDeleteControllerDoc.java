package br.com.mydocs.awsupload.adapter.web.controller.docs;

import br.com.mydocs.annotation.JwtClaim;
import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Documentação da API de exclusão de arquivos.
 * Define os contratos para deletar arquivos do S3.
 */
@Tag(
    name = "File Delete",
    description = "Endpoints para deletar arquivos do S3"
)
@SecurityRequirement(name = "Bearer Authentication")
public interface FileDeleteControllerDoc {

    /**
     * Deleta múltiplos arquivos do S3.
     *
     * Este endpoint permite que o cliente delete um ou mais arquivos
     * armazenados no S3, incluindo suas referências no banco de dados.
     *
     * Fluxo:
     * 1. Valida a lista de arquivo a deletar
     * 2. Verifica permissões do usuário
     * 3. Deleta os arquivos do S3
     * 4. Remove referências do banco de dados
     * 5. Retorna resultado da operação
     *
     * @param dto Objeto contendo:
     *            - fileKeys: Array de chaves dos arquivos a deletar
     *            - directoryPath: Path do diretório (validação)
     * @param userId ID do usuário (extraído do JWT)
     *
     * @return ResponseEntity com objeto contendo:
     *         - successCount: Número de arquivos deletados com sucesso
     *         - failureCount: Número de arquivos que falharam
     *         - deletedKeys: Lista das chaves deletadas
     *         - failedKeys: Lista das chaves que falharam
     *
     * @throws IllegalArgumentException se a lista estiver vazia
     * @throws RuntimeException se houver erro ao deletar
     */
    @Operation(
        summary = "Deletar arquivos",
        description = "Deleta múltiplos arquivos do S3 e remove referências do banco"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Arquivo(s) deletado(s) com sucesso",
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
            description = "Sem permissão para deletar este arquivo",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro ao deletar arquivo(s)",
            content = @Content(mediaType = "application/json")
        )
    })
    @DeleteMapping
    ResponseEntity<FileDeleteResponseDto> deleteFiles(
            @Valid @RequestBody FileDeleteRequestDto dto,
            @JwtClaim("sub") @Parameter(hidden = true) String userId,
            @JwtClaim("jti") @Parameter(hidden = true) String tenantId);
}

package br.com.mydocs.awsupload.adapter.web.controller.docs;

import br.com.mydocs.awsupload.adapter.web.dto.CallbackRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.CallbackResponseDto;
import br.com.mydocs.awsupload.adapter.web.dto.FileUrlRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.OnlyOfficeUrlResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Documentação da API de edição OnlyOffice.
 * Define os contratos para integração com editor OnlyOffice.
 */
@Tag(
    name = "OnlyOffice Editor",
    description = "Endpoints para integração com editor de documentos OnlyOffice"
)
public interface OnlyOfficeControllerDoc {

    /**
     * Gera URL de edição assinada para o OnlyOffice.
     *
     * Este endpoint cria uma configuração completa e assinada para abrir um documento
     * no editor OnlyOffice, incluindo permissões, informações do usuário e URLs de callback.
     *
     * Fluxo:
     * 1. Valida o acesso ao arquivo
     * 2. Recupera metadados do S3
     * 3. Gera URLs de proxy e callback
     * 4. Cria configuração JSON
     * 5. Assina com JWT (token)
     * 6. Retorna resposta com URL e token
     *
     * @param dto Objeto contendo:
     *            - fileKey: Chave do arquivo no S3
     *            - fileName: Nome do arquivo
     * @param userId ID do usuário (extraído do path ou JWT)
     * @param tenantId ID do tenant (extraído do path ou JWT)
     * @param request HttpServletRequest (para URL base)
     *
     * @return ResponseEntity com objeto contendo:
     *         - document: Configuração do documento
     *         - editorConfig: Configuração do editor
     *         - token: JWT assinado para o OnlyOffice
     *
     * @throws IllegalArgumentException se fileKey for inválido
     * @throws RuntimeException se houver erro ao gerar configuração
     */
    @Operation(
        summary = "Gerar URL de edição OnlyOffice",
        description = "Cria configuração assinada para abrir documento no editor OnlyOffice"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "URL de edição gerada com sucesso",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Erro de validação na requisição",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Sem autenticação",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Sem permissão para editar este arquivo",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "404",
            description = "Arquivo não encontrado",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro ao gerar URL de edição",
            content = @Content(mediaType = "application/json")
        )
    })
    @PostMapping("/edit-url")
    ResponseEntity<OnlyOfficeUrlResponseDto> generateEditUrl(
            @RequestBody FileUrlRequestDto dto,
            @Parameter(hidden = true) String userId,
            @Parameter(hidden = true) String tenantId,
            HttpServletRequest request);

    /**
     * Proxy para servir documento ao OnlyOffice.
     *
     * Este endpoint atua como proxy para servir o conteúdo do arquivo
     * ao editor OnlyOffice de forma segura e assinada.
     *
     * Fluxo:
     * 1. Valida o token JWT
     * 2. Recupera arquivo do S3
     * 3. Define headers apropriados
     * 4. Escreve conteúdo na resposta
     *
     * @param userId ID do usuário (extraído do path)
     * @param key Chave do arquivo no S3
     * @param tenantId ID do tenant (extraído do path)
     * @param response HttpServletResponse para escrever dados
     */
    @Operation(
        summary = "Proxy de arquivo para OnlyOffice",
        description = "Serve conteúdo do arquivo ao editor OnlyOffice de forma segura"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Arquivo servido com sucesso",
            content = @Content(mediaType = "application/octet-stream")
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Token JWT inválido ou expirado",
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
            description = "Erro ao servir arquivo",
            content = @Content(mediaType = "application/json")
        )
    })
    @GetMapping("/proxy")
    void proxyOf(
            @Parameter(hidden = true) String userId,
            @Parameter(hidden = true) String tenantId,
            @RequestParam String key,
            HttpServletResponse response
    );

    /**
     * Callback de gravação do OnlyOffice.
     *
     * Este endpoint recebe callbacks do OnlyOffice quando o documento é modificado
     * e precisa ser salvo. Contém o conteúdo atualizado do documento.
     *
     * Fluxo:
     * 1. Valida o token JWT
     * 2. Valida o status do callback (saving, corrupted, etc)
     * 3. Se status = saving: recupera arquivo atualizado
     * 4. Salva arquivo atualizado no S3
     * 5. Atualiza referências no banco de dados
     * 6. Retorna resposta de sucesso
     *
     * @param userId ID do usuário (extraído do path)
     * @param tenantId ID do tenant (extraído do path)
     * @param key Chave do arquivo no S3
     * @param data URL do arquivo atualizado (do OnlyOffice)
     * @param callbackData Objeto com status, usuarios editando, etc
     *
     * @return ResponseEntity com objeto contendo:
     *         - error: 0 se sucesso, código de erro se falhou
     *         - saved: true se arquivo foi salvo
     *
     * @throws RuntimeException se houver erro ao processar callback
     */
    @Operation(
        summary = "Callback de gravação OnlyOffice",
        description = "Recebe notificação de alterações do OnlyOffice e salva arquivo atualizado"
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Callback processado com sucesso",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Callback inválido",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Token JWT inválido ou expirado",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Sem permissão para salvar este arquivo",
            content = @Content(mediaType = "application/json")
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Erro ao processar callback",
            content = @Content(mediaType = "application/json")
        )
    })
    @PostMapping("/callback")
    ResponseEntity<CallbackResponseDto> callbackOf(
            @Parameter(hidden = true) String userId,
            @Parameter(hidden = true) String tenantId,
            @RequestParam String key,
            @RequestParam String data,
            @RequestBody CallbackRequestDto callbackData
    );
}

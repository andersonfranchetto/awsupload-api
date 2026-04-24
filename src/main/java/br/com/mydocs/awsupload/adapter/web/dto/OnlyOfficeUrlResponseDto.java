package br.com.mydocs.awsupload.adapter.web.dto;

import br.com.mydocs.awsupload.dto.onlyoffice.OoDocumentConfig;
import br.com.mydocs.awsupload.dto.onlyoffice.OoEditorConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

/**
 * DTO de resposta com a URL do OnlyOffice.
 */
@Data
@Builder
@Schema(description = "Configuração completa do OnlyOffice com token JWT")
public class OnlyOfficeUrlResponseDto {

    @Schema(description = "Configurações do documento")
    private OoDocumentConfig document;

    @Schema(description = "Configurações do editor")
    private OoEditorConfig editorConfig;

    @Schema(description = "Token JWT assinado", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    private String token;
}

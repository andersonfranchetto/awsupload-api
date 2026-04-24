package br.com.mydocs.awsupload.adapter.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * DTO para requisição de geração de URL de edição.
 */
@Data
@Schema(description = "Dados para geração de URL de edição do OnlyOffice")
public class FileUrlRequestDto {

    @NotBlank(message = "A chave do arquivo é obrigatória")
    @Schema(description = "Chave/nome do arquivo no storage", example = "documento.docx")
    private String fileKey;

    @Schema(description = "Caminho opcional do arquivo (pasta)", example = "documentos/2024")
    private String path;

    public static String buildUrl(final String path, final String fileKey) {
        if (path == null || path.isBlank()) return fileKey;
        return path.replaceAll("/$", "") + "/" + fileKey;
    }
}

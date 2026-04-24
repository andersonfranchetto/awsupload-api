package br.com.mydocs.awsupload.dto.onlyoffice;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Representa a configuração completa do OnlyOffice para edição de documentos.
 * Esta é uma entidade de domínio pura, sem dependências externas.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OnlyOfficeEditorConfig {
    private OoDocumentConfig document;
    private String documentType;
    private OoEditorConfig editorConfig;
    private String token;
}

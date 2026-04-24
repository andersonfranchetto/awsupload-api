package br.com.mydocs.awsupload.adapter.infrastructure.domain.mapper;

import br.com.mydocs.awsupload.adapter.web.dto.OnlyOfficeUrlResponseDto;
import br.com.mydocs.awsupload.dto.file.FileMetadataDto;
import br.com.mydocs.awsupload.dto.onlyoffice.*;
import br.com.mydocs.awsupload.dto.user.UserInfoCache;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@Schema(description = "Mapper responsável por converter os dados do sistema para as estruturas esperadas pelo OnlyOffice. Contém a lógica de mapeamento e regras de negócio relacionadas à configuração do editor.")
public class OnlyOfficeMapper {

    private final ObjectMapper mapper;

    public OnlyOfficeUrlResponseDto toOnlyOfficeDto(final OnlyOfficeEditorConfig config) {
        return OnlyOfficeUrlResponseDto.builder()
                .document(config.getDocument())
                .editorConfig(config.getEditorConfig())
                .token(config.getToken())
                .build();
    }

    /**
     * Converte os metadados do arquivo e informações do usuário para a configuração do OnlyOffice.
     * Contém a lógica de mapeamento e regras de negócio relacionadas à configuração do editor.
     */
    public OnlyOfficeEditorConfig toOnlyOfficeConfig(final FileMetadataDto file, final String fileUrl, final String callbackUrl, final String userId, final UserInfoCache userInfo) {

        final String fileExtension = file.getExtension().replace(".", "").toLowerCase();
        final EditorMode editorMode = determineEditorMode(fileExtension);

        log.info("📄 Configurando OnlyOffice:");
        log.info("   Arquivo: {}", file.getName());
        log.info("   Extensão: {}", fileExtension);
        log.info("   Modo: {}", editorMode.mode());

        final OoDocumentPermissions permissions = OoDocumentPermissions.builder()
                .edit(editorMode.isEditable())
                .comment(editorMode.isEditable())
                .download(true)
                .print(true)
                .copy(true)
                .fillForms(editorMode.isEditable())
                .build();

        final OoDocumentConfig document = OoDocumentConfig.builder()
                .fileType(fileExtension)
                .key(generateDocumentKey(file.getName(), Long.valueOf(userInfo.getTenantId())))
                .title(extractFileName(file.getName()))
                .url(fileUrl)
                .permissions(permissions)
                .build();

        final OoCoEditingConfig coEditing = OoCoEditingConfig.builder()
                .mode("fast")
                .change(true)
                .build();

        final OoUserInfo user = OoUserInfo.builder()
                .id(userId)
                .name(userInfo != null ? userInfo.getName() : "User_" + userId)
                .build();

        final OoCustomizationConfig customization = OoCustomizationConfig.builder()
                .autosave(editorMode.isEditable())
                .forcesave(true)
                .build();

        final OoEditorConfig editorConfig = OoEditorConfig.builder()
                .mode(editorMode.mode())
                .coEditing(coEditing)
                .user(user)
                .lang("pt-BR")
                .callbackUrl(editorMode.isEditable() ? callbackUrl : null)
                .customization(customization)
                .build();

        return OnlyOfficeEditorConfig.builder()
                .document(document)
                .documentType(editorMode.documentType())
                .editorConfig(editorConfig)
                .build();
    }

    /**
     * Converte as informações do usuário do cache para o formato esperado pelo OnlyOffice.
     * Utiliza o ObjectMapper para mapear dinamicamente os campos, permitindo flexibilidade na estrutura dos dados do usuário.
     */
    public UserInfoCache toUserInfo(final Map<String, String> user) {
        return mapper.convertValue(user, UserInfoCache.class);
    }

    /**
     * Gera uma chave única para o documento baseada no nome do arquivo.
     */
    private String generateDocumentKey(final String fileName, final Long tenantId) {
        final String versionSeed = fileName + tenantId;
        final String documentKey = UUID.nameUUIDFromBytes(versionSeed.getBytes(StandardCharsets.UTF_8)).toString();

        log.debug("🔑 Document Key gerada: {} (fileName={}, version={})",
                documentKey, fileName, versionSeed);

        return documentKey;
    }

    /**
     * Determina o modo do editor baseado na extensão
     */
    private EditorMode determineEditorMode(final String extension) {
        return switch (extension) {
            case "docx", "doc", "odt", "rtf" ->
                    new EditorMode("edit", "word", true);
            case "xlsx", "xls", "ods", "csv" ->
                    new EditorMode("edit", "cell", true);
            case "pptx", "ppt", "odp" ->
                    new EditorMode("edit", "slide", true);
            default ->
                    new EditorMode("view", "word", false);
        };
    }
    /**
     * Extrai o nome limpo do arquivo
     */
    private String extractFileName(final String fileName) {
        if (fileName.contains("__")) {
            final String[] parts = fileName.split("__");
            return parts.length > 1 ? parts[1] : fileName;
        }
        return fileName;
    }

    /**
     * Classe auxiliar para configuração do editor
     */
    private record EditorMode(String mode, String documentType, boolean isEditable) {}

}

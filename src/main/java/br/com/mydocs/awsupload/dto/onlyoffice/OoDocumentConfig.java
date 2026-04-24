package br.com.mydocs.awsupload.dto.onlyoffice;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OoDocumentConfig {
    private String fileType;
    private String key;
    private String title;
    private String url;
    private OoDocumentPermissions permissions;
}
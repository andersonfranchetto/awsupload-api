package br.com.mydocs.awsupload.dto.onlyoffice;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OoEditorConfig {
    private String mode;
    private OoCoEditingConfig coEditing;
    private OoUserInfo user;
    private String lang;
    private String callbackUrl;
    private OoCustomizationConfig customization;
}

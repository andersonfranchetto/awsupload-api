package br.com.mydocs.awsupload.dto.onlyoffice;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OoCustomizationConfig {
    private boolean autosave;
    private boolean forcesave;
}

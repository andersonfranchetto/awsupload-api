package br.com.mydocs.awsupload.dto.onlyoffice;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OoCoEditingConfig {
    private String mode;
    private boolean change;
}

package br.com.mydocs.awsupload.dto.onlyoffice;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class OoDocumentPermissions {
    private boolean edit;
    private boolean comment;
    private boolean download;
    private boolean print;
    private boolean copy;
    private boolean fillForms;
}

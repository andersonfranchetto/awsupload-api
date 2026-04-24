package br.com.mydocs.awsupload.dto.file;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UploadJobFileDto {
    private String buffer;
    private String originalName;
    private String mimeType;
    private Long size;
}

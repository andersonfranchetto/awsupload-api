package br.com.mydocs.awsupload.dto.file;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class FileBase64ResponseDto {
    private String base64;
    private long contentLength;
    private String contentType;
}

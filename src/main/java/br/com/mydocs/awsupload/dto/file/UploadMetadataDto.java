package br.com.mydocs.awsupload.dto.file;

import br.com.mydocs.awsupload.application.enums.StatusFileEnum;
import br.com.mydocs.awsupload.dto.directory.DirectoryDto;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Optional;

/**
 * DTO de resposta do upload de arquivo para o S3.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UploadMetadataDto {

    private long contentLength;
    private String contentType;
    private String originalName;
    private String key;
    private String eTag;
    private String logicalPath;
    private DirectoryDto directory;
    private String bucket;
    private String tenantId;
    private String updatedBy;
    private String createdBy;
    private StatusFileEnum status;
}

package br.com.mydocs.awsupload.adapter.infrastructure.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class S3Bucket {
    private String name;
    private String arn;
}

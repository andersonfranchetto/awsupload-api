package br.com.mydocs.awsupload.adapter.infrastructure.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class S3Data {
    private S3Bucket bucket;
    private S3Object object;
}

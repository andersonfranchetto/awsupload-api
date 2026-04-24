package br.com.mydocs.awsupload.adapter.infrastructure.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class S3Object {
    private String key;
    private Long size;
    private String eTag;
    /**
     * @deprecated Campo não utilizado no projeto.
     */
    @Deprecated(forRemoval = true, since = "2024-02")
    private String sequencer;
}

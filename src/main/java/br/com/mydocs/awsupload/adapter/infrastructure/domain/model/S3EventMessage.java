package br.com.mydocs.awsupload.adapter.infrastructure.domain.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class S3EventMessage {

    @JsonProperty("Records")
    private List<S3EventRecord> records;

    public String getEvent() {
        if (records != null && !records.isEmpty()) {
            return records.get(0).getEventName();
        }
        return null;
    }
}
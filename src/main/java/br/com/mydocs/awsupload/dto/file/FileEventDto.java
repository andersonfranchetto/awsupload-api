package br.com.mydocs.awsupload.dto.file;
import br.com.mydocs.awsupload.application.enums.EventTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileEventDto<T> {
    private EventTypeEnum eventType;
    private T file;
    private Instant occurredAt;
}

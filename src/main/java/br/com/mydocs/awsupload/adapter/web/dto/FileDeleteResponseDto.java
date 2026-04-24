package br.com.mydocs.awsupload.adapter.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileDeleteResponseDto {
    int requested;
    int deleted;
    List<String> failedKeys;
}

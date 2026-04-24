package br.com.mydocs.awsupload.adapter.web.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CallbackResponseDto {
    private Integer error;

    public static CallbackResponseDto success() {
        return new CallbackResponseDto(0);
    }

    public static CallbackResponseDto error() {
        return new CallbackResponseDto(1);
    }
}

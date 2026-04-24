package br.com.mydocs.awsupload.adapter.web.dto;

import lombok.Data;

import java.util.List;

@Data
public class FileDeleteRequestDto {
    List<String> keys;
}

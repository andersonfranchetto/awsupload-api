package br.com.mydocs.awsupload.adapter.infrastructure.domain.model;

import java.util.List;

public record CompleteMultipartRequestDto(
        String uploadId,
        String key,
        List<PartETagDto> parts
) {}
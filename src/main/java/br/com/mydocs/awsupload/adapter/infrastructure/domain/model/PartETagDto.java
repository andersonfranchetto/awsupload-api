package br.com.mydocs.awsupload.adapter.infrastructure.domain.model;

public record PartETagDto(
        Integer partNumber,
        String eTag
) {}
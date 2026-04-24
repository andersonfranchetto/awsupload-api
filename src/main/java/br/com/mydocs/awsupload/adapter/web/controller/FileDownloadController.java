package br.com.mydocs.awsupload.adapter.web.controller;


import br.com.mydocs.awsupload.adapter.web.controller.docs.FileDownloadControllerDoc;
import br.com.mydocs.awsupload.adapter.web.dto.FileUrlRequestDto;
import br.com.mydocs.awsupload.application.usecase.DownloadFileAsBase64UseCase;
import br.com.mydocs.awsupload.application.usecase.DownloadFileAsStreamUseCase;
import br.com.mydocs.awsupload.dto.file.FileBase64ResponseDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class FileDownloadController implements FileDownloadControllerDoc {

    private final DownloadFileAsBase64UseCase fileAsBase64UseCase;
    private final DownloadFileAsStreamUseCase fileAsStreamUseCase;

    @Override
    @PostMapping("/download/base64")
    public ResponseEntity<FileBase64ResponseDto> downlodFileAsBase64(
            final FileUrlRequestDto dto,
            final String userId) {

        final String key = FileUrlRequestDto.buildUrl(dto.getPath(), dto.getFileKey());

        final FileBase64ResponseDto base64ResponseDto = fileAsBase64UseCase.execute(key, userId);
        return ResponseEntity.ok(base64ResponseDto);
    }

    @Override
    @PostMapping("/download/attachment")
    public ResponseEntity<InputStreamResource> downloadFileAsStream(
            final FileUrlRequestDto dto,
            final String userId) {

        final String key = FileUrlRequestDto.buildUrl(dto.getPath(), dto.getFileKey());
        log.info("Download solicitado - key final: {}", key);

        final InputStream streamResponse = fileAsStreamUseCase.execute(key, userId);
        if (streamResponse == null) {
            throw new RuntimeException("Stream retornado é null.");
        }

        final String encodedFileName = URLEncoder.encode(dto.getFileKey(), StandardCharsets.UTF_8)
                .replace("+", "%20");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encodedFileName)
                .body(new InputStreamResource(streamResponse));
    }
}

package br.com.mydocs.awsupload.adapter.web.controller;


import br.com.mydocs.awsupload.adapter.web.controller.docs.FileDeleteControllerDoc;
import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteResponseDto;
import br.com.mydocs.awsupload.application.usecase.DeleteFileUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FileDeleteController implements FileDeleteControllerDoc {

    private final DeleteFileUseCase deleteFileUseCase;

    @Override
    @DeleteMapping("/delete")
    public ResponseEntity<FileDeleteResponseDto> deleteFiles(
            final FileDeleteRequestDto dto,
            final String userId,
            final String tenantId) {

        final FileDeleteResponseDto fileDeleteResponseDto = deleteFileUseCase.execute(dto.getKeys(), userId);
        return ResponseEntity.ok(fileDeleteResponseDto);
    }
}

package br.com.mydocs.awsupload.adapter.web.controller;

import br.com.mydocs.annotation.RolesAllowed;
import br.com.mydocs.awsupload.adapter.infrastructure.domain.model.CompleteMultipartRequestDto;
import br.com.mydocs.awsupload.adapter.web.controller.docs.FileUploadControllerDoc;
import br.com.mydocs.awsupload.adapter.web.dto.PreSignedUploadRequestDto;
import br.com.mydocs.awsupload.application.usecase.CompleteS3PresignedUrlUploadUseCase;
import br.com.mydocs.awsupload.application.usecase.GenerateS3PresignedUrlUploadUseCase;
import br.com.mydocs.util.RoleType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FileUploadController implements FileUploadControllerDoc {

    private final GenerateS3PresignedUrlUploadUseCase presignedUrlUploadUseCase;
    private final CompleteS3PresignedUrlUploadUseCase completeUrlUploadUseCase;

    @Override
    @PostMapping("/aws/upload-file/presigned")
    @RolesAllowed({RoleType.ADMIN, RoleType.USER})
    public ResponseEntity<Map<String, Object>> generatePresignedUrls(
            final List<PreSignedUploadRequestDto> files,
            final String tenantId,
            final String userId) {

        final Map<String, Object> response = presignedUrlUploadUseCase.execute(tenantId, userId, files);

        return ResponseEntity.ok(response);
    }

    @Override
    @PostMapping("/aws/upload-file/complete")
    @RolesAllowed({RoleType.ADMIN, RoleType.USER})
    public ResponseEntity<Map<String, String>> completeMultipartUpload(
            final CompleteMultipartRequestDto request,
            final String tenantId,
            final String userId) {

        completeUrlUploadUseCase.execute(userId, tenantId, request);

        return ResponseEntity.ok(Map.of(
                "message", "Upload finalizado com sucesso",
                "key", request.key()
        ));
    }

}

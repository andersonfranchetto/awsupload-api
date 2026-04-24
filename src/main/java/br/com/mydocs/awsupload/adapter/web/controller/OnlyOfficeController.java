package br.com.mydocs.awsupload.adapter.web.controller;

import br.com.mydocs.annotation.AllowQueryToken;
import br.com.mydocs.annotation.JwtClaim;
import br.com.mydocs.annotation.RolesAllowed;
import br.com.mydocs.awsupload.adapter.infrastructure.domain.mapper.OnlyOfficeMapper;
import br.com.mydocs.awsupload.adapter.web.controller.docs.OnlyOfficeControllerDoc;
import br.com.mydocs.awsupload.adapter.web.dto.CallbackRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.CallbackResponseDto;
import br.com.mydocs.awsupload.adapter.web.dto.FileUrlRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.OnlyOfficeUrlResponseDto;
import br.com.mydocs.awsupload.application.usecase.GenerateOnlyOfficeUrlUseCase;
import br.com.mydocs.awsupload.application.usecase.HandleOnlyOfficeCallbackUseCase;
import br.com.mydocs.awsupload.application.usecase.OnlyOfficeProxyUseCase;
import br.com.mydocs.awsupload.dto.onlyoffice.OnlyOfficeEditorConfig;
import br.com.mydocs.util.RoleType;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;


@Slf4j
@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/onlyoffice")
public class OnlyOfficeController implements OnlyOfficeControllerDoc {

    private final GenerateOnlyOfficeUrlUseCase generateOnlyOfficeUrlUseCase;
    private final HandleOnlyOfficeCallbackUseCase handleOnlyOfficeCallbackUseCase;
    private final OnlyOfficeProxyUseCase onlyOfficeProxyUseCase;
    private final OnlyOfficeMapper onlyOfficeMapper;
    private final ObjectMapper objectMapper;

    @Override
    @PostMapping("/edit-url")
    @RolesAllowed({RoleType.ADMIN, RoleType.USER})
    @SecurityRequirement(name = "Bearer Authentication")
    public ResponseEntity<OnlyOfficeUrlResponseDto> generateEditUrl(
            @Valid @RequestBody final FileUrlRequestDto dto,
            @JwtClaim("sub") @Parameter(hidden = true) final String userId,
            @JwtClaim("jti") @Parameter(hidden = true) final String tenantId,
            final HttpServletRequest request) {

        final String token = extractBearerToken(request);
        final String key = FileUrlRequestDto.buildUrl(dto.getPath(), dto.getFileKey());

        final OnlyOfficeEditorConfig config = generateOnlyOfficeUrlUseCase.execute(tenantId, userId, key, token);
        return ResponseEntity.ok(onlyOfficeMapper.toOnlyOfficeDto(config));
    }

    @Override
    @AllowQueryToken
    @RolesAllowed({RoleType.ADMIN, RoleType.USER})
    @GetMapping("/proxy")
    public void proxyOf(
            @JwtClaim("sub") @Parameter(hidden = true) final String userId,
            @JwtClaim("jti") @Parameter(hidden = true) final String tenantId,
            @RequestParam final String key,
            final HttpServletResponse response
    ) {
        onlyOfficeProxyUseCase.execute("1", userId, key, response);
    }

    @Override
    @AllowQueryToken
    @RolesAllowed({RoleType.ADMIN, RoleType.USER})
    @PostMapping(path = "/callback", consumes = {
            MediaType.APPLICATION_JSON_VALUE,
            MediaType.APPLICATION_FORM_URLENCODED_VALUE
    })
    public ResponseEntity<CallbackResponseDto> callbackOf(
            @JwtClaim("sub") @Parameter(hidden = true) final String userId,
            @JwtClaim("jti") @Parameter(hidden = true) final String tenantId,
            @RequestParam final String key,
            @RequestParam(required = false) final String data,
            @RequestBody(required = false) final CallbackRequestDto callbackData
    ) {
        log.info("📞 [OnlyOffice] Callback - userId={}, tenantId={}, key={}", userId, tenantId, key);

        try {
            final CallbackRequestDto payload;

            if (data != null && !data.isBlank()) {
                log.debug("📦 Recebido via form-urlencoded");
                payload = objectMapper.readValue(data, CallbackRequestDto.class);
            } else if (callbackData != null) {
                log.debug("📦 Recebido via JSON body");
                payload = callbackData;
            } else {
                log.error("❌ Callback sem dados");
                return ResponseEntity.ok(CallbackResponseDto.error());
            }

            log.debug("📊 Callback data: status={}, url={}", payload.getStatus(), payload.getUrl());

            final CallbackResponseDto response = handleOnlyOfficeCallbackUseCase.execute(userId, tenantId, key, payload);

            log.info("📤 Retornando: {}", response);

            return ResponseEntity
                    .ok()
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(response);

        } catch (final Exception e) {
            log.error("❌ Erro no callback: {}", e.getMessage(), e);
            return ResponseEntity.ok(CallbackResponseDto.error());
        }
    }

    private String extractBearerToken(final HttpServletRequest request) {
        return Optional.ofNullable(request.getHeader("Authorization"))
                .filter(h -> h.startsWith("Bearer "))
                .map(h -> h.substring(7))
                .orElseThrow(() -> new IllegalArgumentException("Token de autorização não encontrado"));
    }
}
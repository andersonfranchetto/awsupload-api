package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.application.usecase.GenerateS3PresignedUrlOnlyOfficeUseCase;
import br.com.mydocs.awsupload.application.usecase.OnlyOfficeProxyUseCase;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@RequiredArgsConstructor
public class OnlyOfficeProxyService implements OnlyOfficeProxyUseCase {

    private final GenerateS3PresignedUrlOnlyOfficeUseCase presignedUrlUseCase;

    @Override
    public void execute(final String tenantId, final String userId, final String encodedKey, final HttpServletResponse response) {
        try {
            // Decodifica a key e substitui '+' por espaço
            final String decodedKey = URLDecoder.decode(encodedKey, StandardCharsets.UTF_8).replace("+", " ");

            final URL presignedUrl = presignedUrlUseCase.execute(tenantId, userId, decodedKey, 3600L);
            log.debug("Presigned URL gerada: {}", presignedUrl);

            try (final InputStream inputStream = presignedUrl.openStream();
                 final OutputStream outputStream = response.getOutputStream()) {

                // Define cabeçalhos HTTP para o arquivo
                response.setHeader(HttpHeaders.CONTENT_TYPE, "application/octet-stream");
                response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + decodedKey + "\"");
                response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
                response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes");

                // Streaming em chunks
                final byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                }
                outputStream.flush();
            }

        } catch (final SocketTimeoutException | org.springframework.web.context.request.async.AsyncRequestNotUsableException e) {
            // Cliente desconectou antes de terminar o download
            log.warn("Cliente desconectou durante streaming do arquivo '{}': {}", encodedKey, e.getMessage());
        } catch (final IOException e) {
            log.error("Erro de I/O ao transmitir arquivo '{}': {}", encodedKey, e.getMessage(), e);
            sendError(response, 500, "Erro ao transmitir arquivo");
        } catch (final Exception e) {
            log.error("Erro inesperado no proxy do arquivo '{}': {}", encodedKey, e.getMessage(), e);
            sendError(response, 500, "Erro inesperado no proxy");
        }
    }

    private void sendError(final HttpServletResponse response, final int status, final String message) {
        if (!response.isCommitted()) {
            try {
                response.reset();
                response.setStatus(status);
                response.getWriter().write(message);
                response.flushBuffer();
            } catch (final IOException ex) {
                log.error("Falha ao enviar erro HTTP: {}", ex.getMessage(), ex);
            }
        }
    }
}

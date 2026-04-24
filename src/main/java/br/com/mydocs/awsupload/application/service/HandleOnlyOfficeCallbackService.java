package br.com.mydocs.awsupload.application.service;


import br.com.mydocs.awsupload.adapter.web.dto.CallbackRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.CallbackResponseDto;
import br.com.mydocs.awsupload.application.enums.EventTypeEnum;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.port.listener.QueueMetadataProducerPort;
import br.com.mydocs.awsupload.application.usecase.HandleOnlyOfficeCallbackUseCase;
import br.com.mydocs.awsupload.dto.file.UploadMetadataDto;
import br.com.mydocs.service.CacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.util.Set;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class HandleOnlyOfficeCallbackService implements HandleOnlyOfficeCallbackUseCase {

    private final FileStoragePort fileStoragePort;
    private final QueueMetadataProducerPort queueMetadataProducerPort;
    private final CacheService cacheService;

    public CallbackResponseDto execute(final String userId, final String tenantId, final String key, final CallbackRequestDto callbackRequestDto) {
        try {
            final int status = callbackRequestDto.getStatus();
            final String documentUrl = callbackRequestDto.getUrl();

            switch (status) {
                case 2, 6:

                    log.info("💾 [OnlyOffice] Saving document...");

                    if (documentUrl == null || documentUrl.isBlank()) {
                        log.error("❌ Document URL is empty");
                        return CallbackResponseDto.error();
                    }

                    final byte[] fileBytes = downloadFile(documentUrl);

                    if (fileBytes == null || fileBytes.length == 0) {
                        log.error("❌ Downloaded file is empty");
                        return CallbackResponseDto.error();
                    }

                    final String contentType = detectContentType(fileBytes, documentUrl);

                    log.info("File downloaded. Size: {} bytes, Detected Type: {}", fileBytes.length, contentType);

                    final String bucketName = cacheService.getUserBucket(userId).get("storageName");

                    fileStoragePort.updateFile(bucketName, key, fileBytes, contentType);
                    log.info("Successfully updated file on S3 : {} with new size: {} bytes", key, fileBytes.length);

                    final UploadMetadataDto uploadMetadataDto = UploadMetadataDto.builder()
                            .key(key)
                            .updatedBy(userId)
                            .contentLength(fileBytes.length)
                            .tenantId(tenantId)
                            .build();

                    log.info("Sending event to core-api: {} with metadata: {}", EventTypeEnum.UPDATE, uploadMetadataDto);
                    this.queueMetadataProducerPort.emitFileUploadEvent(EventTypeEnum.UPDATE, uploadMetadataDto);

                    return CallbackResponseDto.success();

                case 1:
                    log.debug("ℹ️ [OnlyOffice] Document opened for editing");
                    return CallbackResponseDto.success();

                case 3: // Save error
                    log.error("❌ [OnlyOffice] Error trying to save document");
                    return CallbackResponseDto.error();

                case 4: // Closed with no changes
                    log.debug("ℹ️ [OnlyOffice] Document closed with no changes");
                    return CallbackResponseDto.success();

                case 7: // Force save error
                    log.error("❌ [OnlyOffice] Error trying to force save document");
                    return CallbackResponseDto.error();

                default:
                    log.warn("⚠️ [OnlyOffice] Status not handled: {}", status);
                    return CallbackResponseDto.success();
            }
        } catch (final Exception e) {
            log.error("Error handling OnlyOffice callback: {}", e.getMessage(), e);
            return new CallbackResponseDto(1);
        }
    }

    private byte[] downloadFile(final String fileUrl) throws IOException {
        final HttpURLConnection conn = (HttpURLConnection) this.createUrl(fileUrl).openConnection();

        conn.setConnectTimeout(10000);
        conn.setReadTimeout(30000);

        conn.setRequestMethod("GET");
        conn.setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate");
        conn.setRequestProperty("Pragma", "no-cache");
        conn.setRequestProperty("Expires", "0");

        final int responseCode = conn.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            throw new IOException("Failed to download file: " + responseCode + " " + conn.getResponseMessage());
        }

        try (final InputStream in = conn.getInputStream();
             final ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            final byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                out.write(buffer, 0, bytesRead);
            }

            final byte[] finalBytes = out.toByteArray();
            log.debug("Download complete. Size: {} bytes", finalBytes.length);

            if (isOfficeFile(fileUrl)) {
                return this.optimizeOfficeFile(finalBytes);
            }

            return finalBytes;
        } finally {
            conn.disconnect();
        }
    }

    private byte[] optimizeOfficeFile(final byte[] fileBytes) throws IOException {
        log.info("🗜️ Otimizando arquivo Office: {} bytes", fileBytes.length);

        try (final ByteArrayInputStream bis = new ByteArrayInputStream(fileBytes);
             final ZipInputStream zis = new ZipInputStream(bis);
             final ByteArrayOutputStream bos = new ByteArrayOutputStream();
             final ZipOutputStream zos = new ZipOutputStream(bos)) {

            // Comprimir com nível máximo
            zos.setLevel(Deflater.BEST_COMPRESSION);

            ZipEntry entry;
            final byte[] buffer = new byte[8192];

            while ((entry = zis.getNextEntry()) != null) {
                final String entryName = entry.getName();

                // Pular arquivos de histórico/revisões
                if (entryName.contains("revisions") ||
                        entryName.contains("rsid") ||
                        entryName.endsWith(".rels.rels")) {
                    log.debug("⏭️ Pulando: {}", entryName);
                    continue;
                }

                // Copiar entrada
                zos.putNextEntry(new ZipEntry(entryName));

                int len;
                while ((len = zis.read(buffer)) > 0) {
                    zos.write(buffer, 0, len);
                }

                zos.closeEntry();
                zis.closeEntry();
            }

            zos.finish();
            final byte[] optimizedBytes = bos.toByteArray();

            log.info("✅ Otimização concluída:");
            log.info("   Original: {} KB", fileBytes.length / 1024);
            log.info("   Otimizado: {} KB", optimizedBytes.length / 1024);
            log.info("   Redução: {} KB ({:.1f}%)",
                    (fileBytes.length - optimizedBytes.length) / 1024,
                    ((double) (fileBytes.length - optimizedBytes.length) / fileBytes.length) * 100);

            return optimizedBytes;

        } catch (final Exception e) {
            log.warn("⚠️ Erro na otimização, usando original: {}", e.getMessage());
            return fileBytes;
        }
    }

    private static final Set<String> OFFICE_EXTENSIONS = Set.of(
            "docx", "xlsx", "pptx",
            "doc", "xls", "ppt",
            "docm", "xlsm", "pptm",
            "dotx", "dotm",
            "xltx", "xltm", "xlsb",
            "potx", "potm", "ppsx", "ppsm",
            "odt", "ods", "odp",
            "rtf"
    );

    private boolean isOfficeFile(final String url) {
        if (url == null || url.isBlank()) {
            return false;
        }

        // Remover query params
        final String cleanUrl = url.split("\\?")[0];

        // Extrair extensão
        final int lastDot = cleanUrl.lastIndexOf('.');
        if (lastDot == -1 || lastDot == cleanUrl.length() - 1) {
            return false;
        }

        final String extension = cleanUrl.substring(lastDot + 1).toLowerCase();

        return OFFICE_EXTENSIONS.contains(extension);
    }

    private String detectContentType(final byte[] bytes, final String documentUrl) {
        String mimeType = StringUtils.hasText(documentUrl) ?
                URLConnection.guessContentTypeFromName(documentUrl) : null;

        if (mimeType == null) {
            try (final InputStream is = new ByteArrayInputStream(bytes)) {
                mimeType = URLConnection.guessContentTypeFromStream(is);
            } catch (final IOException ignored) {
            }
        }

        return (mimeType != null) ? mimeType : "application/octet-stream";
    }

    protected URL createUrl(final String fileUrl) throws IOException {
        return new URL(fileUrl);
    }
}

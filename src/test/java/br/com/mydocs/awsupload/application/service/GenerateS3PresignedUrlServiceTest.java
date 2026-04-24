package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.resolver.UserContextCacheResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GenerateS3PresignedUrlServiceTest {

    @Mock
    private FileStoragePort fileStoragePort;

    @Mock
    private UserContextCacheResolver contextCacheResolver;

    @InjectMocks
    private GenerateS3PresignedUrlOnlyOfficeService service;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Deve gerar a URL pré-assinada do S3 com sucesso")
    void shouldGeneratePresignedUrlSuccessfully() throws MalformedURLException {
        // Arrange
        final String tenantId = "tenant123";
        final String userId = "user123";
        final String key = "folder/file.txt";
        final Long expiresIn = 3600L;
        final String bucketName = "bucket-123";

        final URL mockUrl = new URL("https://s3.amazonaws.com/bucket-123/folder/file.txt?signature=abc123");

        when(contextCacheResolver.getBucket(anyString(), anyString())).thenReturn(Map.of("storageName", bucketName));
        when(fileStoragePort.generatePresignedUrlForOnlyOffice(anyString(), anyString(), anyLong())).thenReturn(mockUrl);

        // Act
        final URL result = service.execute(tenantId, userId, key, expiresIn);

        // Assert
        assertEquals(mockUrl, result);
        assertEquals("https", result.getProtocol());
        assertEquals("s3.amazonaws.com", result.getHost());

        verify(contextCacheResolver).getBucket(any(), anyString());
        verify(fileStoragePort).generatePresignedUrlForOnlyOffice(bucketName, key, expiresIn);
    }

    @Test
    @DisplayName("Deve lançar exceção quando o bucket do usuário for nulo")
    void shouldThrowExceptionWhenBucketIsNull() {
        // Arrange
        final String tenantId = "tenant123";
        final String userId = "user123";
        when(contextCacheResolver.getBucket(anyString(), anyString())).thenReturn(null);

        // Act & Assert
        assertThrows(NullPointerException.class,
                () -> service.execute(tenantId, userId, "file.txt", 1000L));

        verify(contextCacheResolver).getBucket(any(), anyString());
        verifyNoInteractions(fileStoragePort);
    }

    @Test
    @DisplayName("Deve lançar exceção quando ocorrer falha ao obter URL pré-assinada do S3")
    void shouldThrowExceptionWhenGetSignedUrlFails() {
        // Arrange
        final String tenantId = "tenant123";
        final String userId = "user123";
        final String bucketName = "bucket-test";
        when(contextCacheResolver.getBucket(anyString(), anyString())).thenReturn(Map.of("storageName", bucketName));
        when(fileStoragePort.generatePresignedUrlForOnlyOffice(bucketName, "file.txt", 1000L))
                .thenThrow(new RuntimeException("S3 error"));

        // Act & Assert
        final RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.execute(tenantId, userId, "file.txt", 1000L));

        assertEquals("S3 error", ex.getMessage());
        verify(contextCacheResolver).getBucket(any(), anyString());
        verify(fileStoragePort).generatePresignedUrlForOnlyOffice(bucketName, "file.txt", 1000L);
    }
}

package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.application.port.listener.QueueMetadataProducerPort;
import br.com.mydocs.awsupload.application.usecase.GenerateS3PresignedUrlOnlyOfficeUseCase;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.*;
import java.net.SocketTimeoutException;
import java.net.URL;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class OnlyOfficeProxyServiceTest {

    @Mock
    private GenerateS3PresignedUrlOnlyOfficeUseCase presignedUrlUseCase;

    @Mock
    private QueueMetadataProducerPort queueMetadataProducerPort;

    @Mock
    private HttpServletResponse response;

    @InjectMocks
    private OnlyOfficeProxyService onlyOfficeProxyService;

    private ByteArrayOutputStream outputStream;

    @BeforeEach
    void setup() throws IOException {
        MockitoAnnotations.openMocks(this);
        outputStream = new ByteArrayOutputStream();

        // Mocka o outputStream da response
        final ServletOutputStream servletOutputStream = new ServletOutputStream() {
            @Override
            public boolean isReady() {
                return false;
            }

            @Override
            public void setWriteListener(final WriteListener writeListener) {

            }

            @Override
            public void write(final int b) {
                outputStream.write(b);
            }
        };

        when(response.getOutputStream()).thenReturn(servletOutputStream);
    }

    @Test
    @DisplayName("Deve realizar streaming do arquivo com sucesso")
    void shouldStreamFileSuccessfully() throws Exception {
        // Arrange
        final String tenantId = "tenant123";
        final String userId = "user1";
        final String encodedKey = "file.txt";
        final byte[] mockData = "conteudo do arquivo".getBytes();

        // Mock URL com InputStream controlado
        final URL mockUrl = mock(URL.class);
        when(presignedUrlUseCase.execute(tenantId, userId, "file.txt", 3600L)).thenReturn(mockUrl);
        when(mockUrl.openStream()).thenReturn(new ByteArrayInputStream(mockData));

        // Act
        onlyOfficeProxyService.execute(tenantId, userId, encodedKey, response);

        // Assert
        verify(response).setHeader("Content-Type", "application/octet-stream");
        verify(response).setHeader("Content-Disposition", "inline; filename=\"file.txt\"");
        verify(response).setHeader("Cache-Control", "no-cache");
        verify(response).setHeader("Accept-Ranges", "bytes");
        assertTrue(outputStream.toString().contains("conteudo do arquivo"));
    }

    @Test
    @DisplayName("Deve capturar SocketTimeoutException quando cliente desconecta")
    void shouldHandleSocketTimeoutException() throws Exception {
        final String tenantId = "tenant123";
        final String userId = "user1";
        final String encodedKey = "file.txt";

        final URL mockUrl = mock(URL.class);
        when(presignedUrlUseCase.execute(any(), any(), any(), any())).thenReturn(mockUrl);
        when(mockUrl.openStream()).thenThrow(new SocketTimeoutException("Cliente caiu"));

        assertDoesNotThrow(() -> onlyOfficeProxyService.execute(tenantId, userId, encodedKey, response));
        verify(response, never()).reset();
    }

    @Test
    @DisplayName("Deve tratar IOException e enviar erro HTTP 500")
    void shouldHandleIOException() throws Exception {
        final String tenantId = "tenant123";
        final String userId = "user1";
        final String encodedKey = "file.txt";

        final URL mockUrl = mock(URL.class);
        when(presignedUrlUseCase.execute(any(), any(), any(), any())).thenReturn(mockUrl);
        when(mockUrl.openStream()).thenThrow(new IOException("Falha I/O"));

        final PrintWriter writer = new PrintWriter(outputStream);
        when(response.getWriter()).thenReturn(writer);
        when(response.isCommitted()).thenReturn(false);

        onlyOfficeProxyService.execute(tenantId, userId, encodedKey, response);

        verify(response).reset();
        verify(response).setStatus(500);
        verify(response).flushBuffer();
    }

    @Test
    @DisplayName("Deve tratar exceção genérica e enviar erro HTTP 500")
    void shouldHandleGenericException() throws Exception {
        final String tenantId = "tenant123";
        final String userId = "user1";
        final String encodedKey = "file.txt";

        when(presignedUrlUseCase.execute(any(), any(), any(), any())).thenThrow(new RuntimeException("Erro inesperado"));

        final PrintWriter writer = new PrintWriter(outputStream);
        when(response.getWriter()).thenReturn(writer);
        when(response.isCommitted()).thenReturn(false);

        onlyOfficeProxyService.execute(tenantId, userId, encodedKey, response);

        verify(response).reset();
        verify(response).setStatus(500);
        verify(response).flushBuffer();
    }

    @Test
    @DisplayName("Deve tratar IOException dentro do sendError corretamente")
    void shouldHandleIOExceptionInsideSendError() throws Exception {
        // Arrange
        final String tenantId = "tenant123";
        final String userId = "user1";
        final String encodedKey = "file.txt";

        // Mock URL e comportamento
        final URL mockUrl = mock(URL.class);
        when(presignedUrlUseCase.execute(tenantId, userId, "file.txt", 3600L)).thenReturn(mockUrl);
        when(mockUrl.openStream()).thenThrow(new IOException("Falha no download"));

        // Mock HttpServletResponse completo
        final PrintWriter writer = new PrintWriter(new StringWriter());
        when(response.getWriter()).thenReturn(writer);

        // Forçar erro dentro de sendError
        doThrow(new IOException("Falha ao enviar erro"))
                .when(response)
                .sendError(anyInt(), anyString());

        // Act + Assert
        assertDoesNotThrow(() -> onlyOfficeProxyService.execute(tenantId, userId, encodedKey, response));
    }
}

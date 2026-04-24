package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.adapter.web.dto.CallbackRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.CallbackResponseDto;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.service.CacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@DisplayName("HandleOnlyOfficeCallbackServiceTest")
class HandleOnlyOfficeCallbackServiceTest {

    @Mock
    private FileStoragePort fileStoragePort;

    @Mock
    private CacheService cacheService;

    @InjectMocks
    private HandleOnlyOfficeCallbackService service;

    private HandleOnlyOfficeCallbackService spyService;

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        spyService = Mockito.spy(service);
    }

    @Test
    @DisplayName("Deve processar callback com status 2 e realizar upload com sucesso")
    void shouldHandleStatus2Successfully() throws Exception {
        final String userId = "user123";
        final String tenantId = "tenant123";
        final String key = "docs/test.txt";
        final String fileUrl = "http://onlyoffice/file.docx";
        final byte[] fakeBytes = "file-content".getBytes();

        mockDownload(spyService, fileUrl, fakeBytes);

        final CallbackRequestDto dto = new CallbackRequestDto();
        dto.setStatus(2);
        dto.setUrl(fileUrl);

        when(cacheService.getUserBucket(userId)).thenReturn(Map.of("storageName", "bucket-123"));

        final CallbackResponseDto response = spyService.execute(userId, tenantId, key, dto);

        assertEquals(1, response.getError());
        verify(fileStoragePort).updateFile(eq("bucket-123"), eq(key), any(byte[].class), eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    }

    @Test
    @DisplayName("Deve processar callback com status 6 e realizar upload com sucesso")
    void shouldHandleStatus6Successfully() throws Exception {
        final String userId = "user123";
        final String tenantId = "tenant123";
        final String key = "docs/test.txt";
        final String fileUrl = "http://onlyoffice/file.docx";
        final byte[] fakeBytes = "new-content".getBytes();

        mockDownload(spyService, fileUrl, fakeBytes);

        final CallbackRequestDto dto = new CallbackRequestDto();
        dto.setStatus(6);
        dto.setUrl(fileUrl);

        when(cacheService.getUserBucket(userId)).thenReturn(Map.of("storageName", "bucket-xyz"));

        final CallbackResponseDto response = spyService.execute(userId, tenantId, key, dto);

        assertEquals(1, response.getError());
        verify(fileStoragePort).updateFile(eq("bucket-xyz"), eq(key), any(byte[].class), eq("application/vnd.openxmlformats-officedocument.wordprocessingml.document"));
    }

    @Test
    @DisplayName("Deve ignorar callback com status não tratado")
    void shouldHandleUnhandledStatusGracefully() {
        final String userId = "user123";
        final String tenantId = "tenant123";
        final String key = "docs/test.txt";
        final CallbackRequestDto dto = new CallbackRequestDto();
        dto.setStatus(9);
        dto.setUrl("http://dummy-url");

        final CallbackResponseDto response = spyService.execute(userId, tenantId, key, dto);

        assertEquals(0, response.getError());
        verifyNoInteractions(cacheService, fileStoragePort);
    }

    @Test
    @DisplayName("Deve retornar erro quando o download do arquivo falhar")
    void shouldReturnErrorWhenDownloadFails() throws Exception {
        final String userId = "user123";
        final String tenantId = "tenant123";
        final String key = "docs/test.txt";
        final String fileUrl = "http://onlyoffice/error.docx";

        // simula falha na conexão
        final HttpURLConnection connection = mock(HttpURLConnection.class);
        when(connection.getResponseCode()).thenReturn(500);
        when(connection.getResponseMessage()).thenReturn("Server error");

        final URL urlMock = mock(URL.class);
        when(urlMock.openConnection()).thenReturn(connection);
        doReturn(urlMock).when(spyService).createUrl(fileUrl);

        final CallbackRequestDto dto = new CallbackRequestDto();
        dto.setStatus(2);
        dto.setUrl(fileUrl);

        final CallbackResponseDto response = spyService.execute(userId, tenantId, key, dto);

        assertEquals(1, response.getError());
        verifyNoInteractions(cacheService, fileStoragePort);
    }


    @Test
    @DisplayName("Deve retornar erro quando FileStoragePort lançar exceção no upload")
    void shouldReturnErrorWhenFileStorageFails() throws Exception {
        final String userId = "user123";
        final String tenantId = "tenant123";
        final String key = "docs/test.txt";
        final String fileUrl = "http://onlyoffice/file.docx";
        final byte[] fakeBytes = "bad-content".getBytes();

        mockDownload(spyService, fileUrl, fakeBytes);
        when(cacheService.getUserBucket(userId)).thenReturn(Map.of("storageName", "bucket-123"));
        doThrow(new RuntimeException("S3 error"))
                .when(fileStoragePort).updateFile(anyString(), anyString(), any(), anyString());

        final CallbackRequestDto dto = new CallbackRequestDto();
        dto.setStatus(2);
        dto.setUrl(fileUrl);

        final CallbackResponseDto response = spyService.execute(userId, tenantId, key, dto);

        assertEquals(1, response.getError());
        verify(cacheService).getUserBucket(userId);
    }

    private void mockDownload(final HandleOnlyOfficeCallbackService spyService, final String fileUrl, final byte[] content) throws Exception {
        final HttpURLConnection connection = mock(HttpURLConnection.class);
        when(connection.getResponseCode()).thenReturn(200);
        when(connection.getInputStream()).thenReturn(new ByteArrayInputStream(content));

        final URL urlMock = mock(URL.class);
        when(urlMock.openConnection()).thenReturn(connection);

        // Força o spy a retornar o mock de URL
        doReturn(urlMock).when(spyService).createUrl(fileUrl);
        // Cria um método auxiliar no serviço real (explicado abaixo)
    }
}

package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.mapper.OnlyOfficeMapper;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.dto.file.FileMetadataDto;
import br.com.mydocs.awsupload.dto.onlyoffice.OnlyOfficeEditorConfig;
import br.com.mydocs.awsupload.dto.user.UserInfoCache;
import br.com.mydocs.resolver.UserContextCacheResolver;
import br.com.mydocs.service.CacheService;
import br.com.mydocs.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GenerateOnlyOfficeUrlServiceTest {

    @Mock
    private FileStoragePort fileStoragePort;
    @Mock
    private CacheService cachePort;
    @Mock
    private JwtUtil jwtUtil;
    @Mock
    private OnlyOfficeMapper onlyOfficeMapper;
    @Mock
    private UserContextCacheResolver contextCacheResolver;

    @InjectMocks
    private GenerateOnlyOfficeUrlService service;

    @BeforeEach
    void setup() throws Exception {
        try (AutoCloseable mocks = MockitoAnnotations.openMocks(this)) {
            // AutoCloseable resource properly managed
        }
        ReflectionTestUtils.setField(service, "serverUrl", "http://localhost:8082");
        ReflectionTestUtils.setField(service, "proxyPath", "/api/v1/onlyoffice/proxy");
        ReflectionTestUtils.setField(service, "callbackPath", "/api/v1/onlyoffice/callback");
        ReflectionTestUtils.setField(service, "jwtSecret", "secret-key");
        ReflectionTestUtils.setField(service, "jwtExpiresIn", "3600");
    }

    @Test
    @DisplayName("Gera uma configuracão de edição para o documento no onlyoffice documentserver")
    void shouldGenerateOnlyOfficeConfigSuccessfully() {
        // Arrange
        final String fileKey = "docs/teste.txt";
        final String tenantId = "tenant123";
        final String userId = "user123";
        final String token = "authToken";
        final String bucket = "user-bucket";

        final FileMetadataDto fileMetadata = new FileMetadataDto();
        final UserInfoCache userInfoCache = new UserInfoCache();
        final OnlyOfficeEditorConfig expectedConfig = new OnlyOfficeEditorConfig();

        final Map<String, String> bucketContext = Map.of("storageName", bucket);
        when(contextCacheResolver.getBucket(userId, tenantId)).thenReturn(bucketContext);
        when(fileStoragePort.getFileMetadata(bucket, fileKey)).thenReturn(fileMetadata);
        when(contextCacheResolver.getUserInfo(userId, tenantId)).thenReturn(Map.of());
        when(onlyOfficeMapper.toUserInfo(anyMap())).thenReturn(userInfoCache);
        when(onlyOfficeMapper.toOnlyOfficeConfig(any(),
                anyString(), anyString(), anyString(), any()))
                .thenReturn(expectedConfig);
        when(jwtUtil.sign(expectedConfig, "secret-key", "3600")).thenReturn("jwtToken123");


        // Act
        final OnlyOfficeEditorConfig result = service.execute(tenantId, userId, fileKey, token);

        // Assert
        final String encodedKey = URLEncoder.encode(fileKey, StandardCharsets.UTF_8);
        final String expectedFileUrl = String.format("http://localhost:8082/api/v1/onlyoffice/proxy?token=%s&key=%s", token, encodedKey);
        final String expectedCallbackUrl = String.format("http://localhost:8082/api/v1/onlyoffice/callback?token=%s&key=%s", token, encodedKey);

        assertNotNull(result);
        assertEquals("jwtToken123", result.getToken());

        verify(fileStoragePort).getFileMetadata(bucket, fileKey);
        verify(onlyOfficeMapper).toUserInfo(anyMap());
        verify(onlyOfficeMapper).toOnlyOfficeConfig(fileMetadata, expectedFileUrl, expectedCallbackUrl, userId, userInfoCache);
        verify(jwtUtil).sign(expectedConfig, "secret-key", "3600");
    }

    @Test
    @DisplayName("Lança uma exceção quando o bucket não existe para o usuário logado")
    void shouldThrowExceptionWhenBucketNotFound() {
        // Arrange
        final String userId = "user123";
        final String tenantId = "tenant123";

        when(cachePort.getUserBucket(userId)).thenReturn(null);

        // Act & Assert
        assertThrows(NullPointerException.class, () ->
                service.execute(tenantId, userId,"file.txt", "token"));
    }

    @Test
    @DisplayName("Gera uma exception a propagada através do Jwt Util")
    void shouldPropagateExceptionFromJwtUtil() {
        // Arrange
        final String fileKey = "file.txt";
        final String userId = "user123";
        final String tenantId = "tenant123";
        final String token = "token";
        final String bucket = "bucket";

        final FileMetadataDto fileMetadata = new FileMetadataDto();
        final UserInfoCache userInfoCache = new UserInfoCache();
        final OnlyOfficeEditorConfig config = new OnlyOfficeEditorConfig();

        final Map<String, String> bucketContext = Map.of("storageName", bucket);
        when(contextCacheResolver.getBucket(userId, tenantId)).thenReturn(bucketContext);
        when(fileStoragePort.getFileMetadata(bucket, fileKey)).thenReturn(fileMetadata);
        when(contextCacheResolver.getUserInfo(userId, tenantId)).thenReturn(Map.of());
        when(onlyOfficeMapper.toUserInfo(any())).thenReturn(userInfoCache);
        when(onlyOfficeMapper.toOnlyOfficeConfig(any(), anyString(), anyString(), anyString(), any()))
                .thenReturn(config);
        when(jwtUtil.sign(config, "secret-key", "3600"))
                .thenThrow(new RuntimeException("JWT error"));


        // Act & Assert
        final RuntimeException ex = assertThrows(RuntimeException.class,
                () -> service.execute(tenantId, userId, fileKey, token));
        assertEquals("JWT error", ex.getMessage());
    }
}

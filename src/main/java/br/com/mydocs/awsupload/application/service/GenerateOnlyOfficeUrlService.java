package br.com.mydocs.awsupload.application.service;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.mapper.OnlyOfficeMapper;
import br.com.mydocs.awsupload.application.port.FileStoragePort;
import br.com.mydocs.awsupload.application.usecase.GenerateOnlyOfficeUrlUseCase;
import br.com.mydocs.awsupload.dto.file.FileMetadataDto;
import br.com.mydocs.awsupload.dto.onlyoffice.OnlyOfficeEditorConfig;
import br.com.mydocs.awsupload.dto.user.UserInfoCache;
import br.com.mydocs.resolver.UserContextCacheResolver;
import br.com.mydocs.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementação do caso de uso de geração de URL do OnlyOffice.
 * Contém a lógica de negócio pura, sem dependências de frameworks.
 */
@Service
@RequiredArgsConstructor
public class GenerateOnlyOfficeUrlService implements GenerateOnlyOfficeUrlUseCase {

    private final FileStoragePort fileStoragePort;
    private final UserContextCacheResolver cacheResolver;
    private final JwtUtil jwtUtil;
    private final OnlyOfficeMapper onlyOfficeMapper;

    @Value("${server.url}")
    private String serverUrl;

    @Value("${onlyoffice.proxy.path-url}")
    private String proxyPath;

    @Value("${onlyoffice.callback.path-url}")
    private String callbackPath;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private String jwtExpiresIn;

    @Override
    public OnlyOfficeEditorConfig execute(final String tenantId, final String userId, final String fileKey, final String token) {


        // 1. Obtém o storageName do cache.
        final String bucketName = cacheResolver.getBucket(userId, tenantId).get("storageName");

        // 2. Consulta metadados do arquivo
        final FileMetadataDto file = fileStoragePort.getFileMetadata(bucketName, fileKey);

        // 3. Gera URLs
        final String encodedKey = URLEncoder.encode(fileKey, StandardCharsets.UTF_8);
        final String fileUrl = this.buildUrl(serverUrl, proxyPath, token, encodedKey);
        final String callbackUrl = this.buildUrl(serverUrl, callbackPath, token, encodedKey);

        final Map<String, String> userInfoMap =
                cacheResolver.getUserInfo(userId, tenantId).entrySet().stream()
                        .collect(Collectors.toMap(
                                Map.Entry::getKey,
                                e -> String.valueOf(e.getValue())
                        ));

        // 4. Consulta informações do usuário do cache
        final UserInfoCache userInfo = onlyOfficeMapper.toUserInfo(userInfoMap);

        // 5. Constrói configuração do OnlyOffice
        final OnlyOfficeEditorConfig config = onlyOfficeMapper.toOnlyOfficeConfig(file, fileUrl, callbackUrl, userId, userInfo);

        // 6. Assina configuração com JWT
        final String jwtToken = jwtUtil.sign(config, jwtSecret, jwtExpiresIn);

        // 7. Adiciona token à configuração
        config.setToken(jwtToken);

        return config;
    }

    /**
     * Constrói uma URL completa, garantindo que não haja barras duplas entre o host e o path.
     *
     * @param url        A URL base (host e porta).
     * @param path       O caminho do recurso.
     * @param token      O token de acesso.
     * @param encodedKey A chave codificada.
     * @return A URL completa e limpa.
     */
    private String buildUrl(final String url, final String path, final String token, final String encodedKey) {
        // 1. Limpa a URL base: remove a barra final se existir.
        final String cleanUrl = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;

        // 2. Limpa o Path: remove a barra inicial se existir
        final String cleanPath = path.startsWith("/") ? path.substring(1) : path;

        // 3. Concatena com uma única barra e adiciona os parâmetros de query
        return String.format("%s/%s?token=%s&key=%s", cleanUrl, cleanPath, token, encodedKey);
    }
}

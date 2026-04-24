package br.com.mydocs.awsupload.adapter.web.controller.converter;

import br.com.mydocs.awsupload.dto.directory.DirectoryDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.NonNull;
import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Objects;

/**
 * @deprecated Converter não utilizado no projeto.
 * Considerada para remoção em versões futuras.
 */
@Deprecated(forRemoval = true, since = "2024-02")
@Component
public class MultipartStringToDtoConverter implements Converter<String, DirectoryDto> {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public DirectoryDto convert(final @NonNull String source) {
        final HttpServletRequest request = ((ServletRequestAttributes) Objects.requireNonNull(RequestContextHolder.getRequestAttributes())).getRequest();

        // Só ativa o conversor se for multipart
        if (request.getContentType() != null &&
                request.getContentType().startsWith("multipart/form-data")) {

            try {
                return objectMapper.readValue(source, DirectoryDto.class);
            } catch (final JsonProcessingException e) {
                throw new IllegalArgumentException("Invalid JSON for DirectoryDto: " + source, e);
            }
        }

        // Caso contrário, não converte — deixa outro conversor lidar
        return null;
    }
}

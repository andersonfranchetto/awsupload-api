package br.com.mydocs.awsupload.dto.directory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Informações do diretório principal onde o arquivo será alocado.")
public class DirectoryDto {

    @NotNull(message = "O campo 'id' do diretório é obrigatório.")
    @Schema(description = "Identificador único do diretório no sistema.", example = "60c72b9a7c8d9e0001a1b2c3")
    private String id;

    @Schema(description = "Caminho lógico completo do diretório.", example = "clientes/empresa-alfa/documentos")
    private String path;
}

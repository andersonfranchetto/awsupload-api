package br.com.mydocs.awsupload.dto.file;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(description = "Metadados essenciais do arquivo para processamento.")
public class FileMetadataDto {

    @Schema(description = "Nome original do arquivo sem o caminho.", example = "contrato_janeiro_2025")
    private String name;

    @Schema(description = "Extensão do arquivo, incluindo o ponto.", example = ".pdf")
    private String extension;

    @Schema(description = "Tamanho do arquivo em bytes.", example = "580480")
    private Long size;

    @Schema(description = "Tipo de conteúdo MIME do arquivo.", example = "application/pdf")
    private String contentType;
}
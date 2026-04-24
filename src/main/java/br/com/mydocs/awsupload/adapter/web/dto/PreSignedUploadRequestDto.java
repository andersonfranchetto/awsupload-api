package br.com.mydocs.awsupload.adapter.web.dto;

import br.com.mydocs.awsupload.dto.directory.DirectoryDto;
import br.com.mydocs.awsupload.dto.file.FileMetadataDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PreSignedUploadRequestDto {
    @Schema(description = "Metadados do Arquivo")
    private FileMetadataDto fileMetadata;

    @Schema(description = "Caminho relativo/subdiretorios até o arquivo", example = "imagens/eventos/IMG_202509.jpg")
    private String webKitRelativePath;

    @Schema(description = "Dados do diretório principal")
    private DirectoryDto directory;
}

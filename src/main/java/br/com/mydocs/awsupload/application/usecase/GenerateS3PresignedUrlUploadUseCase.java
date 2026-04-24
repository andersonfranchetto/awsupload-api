package br.com.mydocs.awsupload.application.usecase;

import br.com.mydocs.awsupload.adapter.web.dto.PreSignedUploadRequestDto;

import java.net.URL;
import java.util.List;
import java.util.Map;

public interface GenerateS3PresignedUrlUploadUseCase {

    /**
     * Gera uma URL pré-assinada (Signed URL) para envio temporário ao s3.
     * <p>
     * Este método recupera primeiro o nome do bucket do usuário a partir do cache e, em seguida,
     * delega a responsabilidade de gerar a URL assinada ao port de comunicação com o serviço de armazenamento
     * de arquivos (como S3 ou similar).
     * @param tenantId O ID do inquilino cujo bucket deve ser acessado.
     * @param userId O ID do usuário cujo bucket deve ser acessado.
     * @param files lista de arquivos a serem recebidos.
     * @return Um objeto {@link URL} representando a URL pré-assinada, que permite acesso temporário e seguro ao arquivo.
     * @throws RuntimeException (ou exceção específica) Se o nome do bucket não puder ser recuperado do cache ou se houver um erro na geração da URL.
     */
    Map<String, Object> execute(String tenantId,
                                String userId,
                                List<PreSignedUploadRequestDto> files);
}

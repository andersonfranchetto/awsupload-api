package br.com.mydocs.awsupload.application.usecase;

import java.net.URL;

public interface GenerateS3PresignedUrlOnlyOfficeUseCase {

    /**
     * Gera uma URL pré-assinada (Signed URL) para acesso temporário a um arquivo específico no storage.
     * <p>
     * Este método recupera primeiro o nome do bucket do usuário a partir do cache e, em seguida,
     * delega a responsabilidade de gerar a URL assinada ao port de comunicação com o serviço de armazenamento
     * de arquivos (como S3 ou similar).
     * @param tenantId O ID do inquilino.
     * @param userId O ID do usuário cujo bucket deve ser acessado.
     * @param key A chave (key) única do arquivo dentro do bucket (o caminho completo para o arquivo).
     * @param expiresIn O tempo de expiração da URL em segundos, após o qual ela se tornará inválida.
     * @return Um objeto {@link java.net.URL} representando a URL pré-assinada, que permite acesso temporário e seguro ao arquivo.
     * @throws RuntimeException (ou exceção específica) Se o nome do bucket não puder ser recuperado do cache ou se houver um erro na geração da URL.
     */
    URL execute(String tenantId, String userId, String key, Long expiresIn);
}

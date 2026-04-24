package br.com.mydocs.awsupload.application.usecase;

import br.com.mydocs.awsupload.dto.onlyoffice.OnlyOfficeEditorConfig;

/**
 * Caso de uso: Gerar URL de edição do OnlyOffice.
 * Define o contrato da operação de negócio.
 */
public interface GenerateOnlyOfficeUrlUseCase {

    /**
     * Executa a lógica para construir e assinar a configuração necessária
     * para iniciar uma sessão de edição de documentos no OnlyOffice.
     * <p>
     * O processo envolve a obtenção de metadados do arquivo, geração de URLs de acesso e callback,
     * consulta de informações do usuário e, finalmente, a assinatura da configuração
     * gerada com um token JWT para garantir a segurança e autenticidade.
     *
     * @param tenantId O ID do inquilino.
     * @param userId O ID do usuário que está solicitando a sessão de edição.
     * @param fileKey A chave (key) única do arquivo no storage (S3 ou similar).
     * @param token O token de sessão (geralmente JWT) usado para autenticação
     * em chamadas subsequentes (como a URL do arquivo e o callback).
     * @return Um objeto {@link OnlyOfficeEditorConfig} completo, contendo todas as URLs,
     * metadados do arquivo e o token JWT de segurança para o OnlyOffice.
     * @throws RuntimeException Se o bucket ou os metadados do arquivo não puderem ser recuperados.
     */
    OnlyOfficeEditorConfig execute(String tenantId, String userId, String fileKey, String token);
}

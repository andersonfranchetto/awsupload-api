package br.com.mydocs.awsupload.application.usecase;

import br.com.mydocs.awsupload.adapter.web.dto.CallbackRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.CallbackResponseDto;

/**
 * Caso de uso: Url de Save para OnlyOffice.
 * Define o contrato da operação de negócio.
 */
public interface HandleOnlyOfficeCallbackUseCase {

    /**
     * Processa as requisições de callback enviadas pelo OnlyOffice após a finalização
     * de uma sessão de edição de documentos ou em outros eventos de status.
     * * O método lida especificamente com os status '2' (salvo com sucesso) e '6' (salvo com erro, mas o documento está disponível),
     * orquestrando o download do arquivo atualizado, a detecção do seu tipo MIME (content type),
     * o upload do novo conteúdo para o storage (S3) e a emissão de um evento para o core da aplicação.
     *
     * @param userId O ID do usuário associado à sessão de edição.
     * @param tenantId O ID do inquilino (tenant) ao qual o arquivo pertence.
     * @param key A chave única do arquivo no storage que foi modificado.
     * @param callbackRequestDto O DTO contendo o status do callback e a URL do documento atualizado no servidor do OnlyOffice.
     * @return Um objeto {@link CallbackResponseDto} indicando o status do processamento do callback. Retorna o status original
     * do OnlyOffice (2 ou 6) em caso de sucesso, '0' para status não tratados e '1' em caso de erro interno.
     */
    CallbackResponseDto execute(String userId, String tenantId, String key, CallbackRequestDto callbackRequestDto);
}

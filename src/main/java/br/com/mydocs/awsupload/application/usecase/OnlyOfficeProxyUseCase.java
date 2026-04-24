package br.com.mydocs.awsupload.application.usecase;

import jakarta.servlet.http.HttpServletResponse;

public interface OnlyOfficeProxyUseCase {

    /**
     * Atua como um proxy para download, buscando um arquivo de um storage externo
     * (via URL pré-assinada) e realizando o streaming do seu conteúdo diretamente para a resposta HTTP.
     * <p>
     * O método primeiro decodifica a chave do arquivo (key), gera uma URL pré-assinada de curta duração,
     * e então abre um fluxo de dados (stream) para transmitir o conteúdo do arquivo em *chunks* para
     * o {@link HttpServletResponse} do cliente. Ele também configura os cabeçalhos HTTP
     * adequados para o download ou visualização inline do arquivo.
     *
     * @param tenantId O ID do inquilino.
     * @param userId O ID do usuário que solicita o download (usado para determinar o bucket de acesso).
     * @param encodedKey A chave do arquivo codificada (geralmente URL-encoded) conforme recebida na requisição.
     * @param response O objeto {@link HttpServletResponse} usado para enviar os cabeçalhos e o conteúdo do arquivo de volta ao cliente.
     */
    void execute(String tenantId, String userId, String encodedKey, HttpServletResponse response);
}

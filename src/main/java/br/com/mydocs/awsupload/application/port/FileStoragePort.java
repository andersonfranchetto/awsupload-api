package br.com.mydocs.awsupload.application.port;

import br.com.mydocs.awsupload.adapter.infrastructure.domain.model.CompleteMultipartRequestDto;
import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteResponseDto;
import br.com.mydocs.awsupload.adapter.web.dto.PreSignedUploadRequestDto;
import br.com.mydocs.awsupload.dto.file.FileBase64ResponseDto;
import br.com.mydocs.awsupload.dto.file.FileMetadataDto;

import java.io.InputStream;
import java.net.URL;
import java.util.List;
import java.util.Map;

/**
 * Porta para operações de armazenamento de arquivos.
 * Interface que será implementada pela camada de infraestrutura.
 */
public interface FileStoragePort {
    /**
     * Realiza o upload de um array de bytes para o Amazon S3, utilizado tipicamente
     * para persistir o conteúdo de um arquivo atualizado (ex: após um callback de edição).
     * <p/>
     * O método constrói um objeto {@link software.amazon.awssdk.services.s3.model.PutObjectRequest}
     * com o bucket, chave e tipo de conteúdo fornecidos, e usa o SDK do S3 para enviar os dados.
     *
     * @param bucket      O nome do bucket S3 de destino.
     * @param key         A chave (key) sob a qual o conteúdo será armazenado no bucket (o caminho completo).
     * @param content     O array de bytes (byte[]) contendo o conteúdo do arquivo a ser carregado.
     * @param contentType O tipo MIME (Content-Type) do arquivo (ex: "application/pdf", "image/jpeg").
     * @throws RuntimeException                                     Se ocorrer um erro durante a comunicação com o S3 ou durante o upload.
     * @throws software.amazon.awssdk.services.s3.model.S3Exception Se a chamada ao S3 falhar devido a problemas de serviço ou permissão.
     */
    void updateFile(String bucket, String key, byte[] content, String contentType);

    /**
     * Consulta e recupera os metadados de um arquivo no S3 usando a operação {@code HeadObject},
     * que é otimizada para não realizar o download completo do conteúdo.
     * <p/>
     * O método constrói um DTO de metadados enriquecido, que inclui o nome, a extensão,
     * o tamanho e o Content-Type do arquivo, essenciais para iniciar operações subsequentes,
     * como visualização ou edição.
     *
     * @param storage O nome do bucket S3 onde o arquivo está armazenado.
     * @param key     A chave (key) completa do arquivo no bucket (incluindo caminho e nome).
     * @return Um objeto {@link FileMetadataDto} contendo as informações essenciais do arquivo.
     * @throws software.amazon.awssdk.services.s3.model.NoSuchKeyException Se o arquivo com a chave especificada não for encontrado no bucket.
     * @throws software.amazon.awssdk.services.s3.model.S3Exception        Se a chamada ao S3 falhar devido a problemas de serviço ou permissão.
     */
    FileMetadataDto getFileMetadata(String storage, String key);

    /**
     * Gera uma URL pré-assinada (Signed URL) que permite acesso temporário de leitura (GET)
     * a um objeto específico no Amazon S3, sem a necessidade de credenciais AWS.
     * <p/>
     * A duração da validade da URL é determinada pelo parâmetro {@code expiresIn}.
     * Este método utiliza o {@code S3Presigner} do SDK AWS V2 para criar uma requisição
     * segura.
     *
     * @param storage   O nome do bucket S3 onde o arquivo está armazenado.
     * @param key       A chave (key) completa do arquivo no bucket (caminho completo).
     * @param expiresIn O tempo de expiração da URL em segundos (Long). Após este período, a URL se tornará inválida.
     * @return Um objeto {@link java.net.URL} representando a URL pré-assinada de acesso direto ao recurso.
     * @throws software.amazon.awssdk.services.s3.model.S3Exception Se a chave (key) for inválida ou o bucket não existir.
     */
    URL generatePresignedUrlForOnlyOffice(String storage, String key, Long expiresIn);

    /**
     * Gera URLs assinadas para upload de múltiplos arquivos em um storage remoto.
     * <p>
     * As URLs retornadas permitem que o cliente realize uploads diretos para o storage
     * (ex.: S3, object storage compatível), sem que o backend precise intermediar
     * o tráfego de dados, reduzindo custo e latência.
     * <p>
     * Cada URL possui um tempo de expiração configurável, após o qual o upload
     * não será mais permitido.
     *
     * @param userId            identificador do usuario responsável pelos arquivos.
     * @param tenantId          identificador do tenant responsável pelos arquivos.
     * @param storage           identificador do storage de destino (ex.: bucket, container).
     * @param files             lista de arquivos/diretórios para os quais serão geradas
     *                          URLs assinadas de upload.
     * @param expiresInSeconds  tempo de expiração das URLs em segundos.
     *
     * @return {@link Map} contendo os metadados do upload e as URLs assinadas,
     *         geralmente mapeadas por chave do arquivo ou identificador lógico.
     *
     * @throws IllegalArgumentException se algum parâmetro obrigatório for inválido ou nulo.
     */
    Map<String, Object> generateMultiplePreSignedUrlsForUpload(String userId,
                                                               String tenantId,
                                                               String storage,
                                                               List<PreSignedUploadRequestDto> files,
                                                               Long expiresInSeconds);

    boolean completeMultipartUpload(final CompleteMultipartRequestDto dto, final String bucket);

    /**
     * Recupera o conteúdo de um arquivo armazenado no S3, converte-o para Base64 e
     * retorna os metadados em um DTO de resposta.
     * <p/>
     * Este método é útil para servir arquivos diretamente a clientes (como navegadores
     * via JSON) que consomem a representação Base64 (ex: para visualização de imagens,
     * PDFs ou documentos embutidos).
     * <p/>
     * O conteúdo do arquivo é lido como um array de bytes e, em seguida, codificado
     * usando {@code Base64.getEncoder().encodeToString()}.
     *
     * @param storage O nome do bucket S3 onde o arquivo está armazenado.
     * @param key     A chave completa do objeto no bucket S3 (caminho + nome do arquivo).
     * @return Um {@link FileBase64ResponseDto} contendo a string Base64 do conteúdo do arquivo,
     * o tamanho do conteúdo ({@code contentLength}) e o tipo de mídia ({@code contentType}).
     * @throws RuntimeException Se o arquivo não for encontrado no bucket (lança uma exceção
     *                          específica após capturar {@code NoSuchKeyException}) ou se ocorrer qualquer
     *                          outro erro durante a leitura do S3.
     * @see FileBase64ResponseDto
     */
    FileBase64ResponseDto getFileAsBase64(String storage, String key);

    /**
     * Recupera um arquivo de um object storage e o disponibiliza como {@link InputStream}.
     * <p>
     * O conteúdo é fornecido em modo streaming, permitindo o consumo eficiente
     * de arquivos grandes sem impacto significativo de memória.
     *
     * @param storage nome do bucket ou container de armazenamento.
     * @param key     chave do objeto (path relativo dentro do storage).
     * @return {@link InputStream} do arquivo armazenado.
     */
    InputStream getFileAsStream(String storage, String key);

    /**
     * Remove múltiplos arquivos de um storage remoto.
     * <p>
     * A exclusão é realizada de forma idempotente: caso um ou mais arquivos
     * não existam, a operação não falhará para essas chaves.
     * <p>
     * Este método é indicado para exclusões em lote, como remoção de pastas,
     * limpeza de arquivos órfãos ou operações de hard delete após soft delete.
     *
     * @param storage identificador do storage onde os arquivos estão localizados
     *                (ex.: bucket, container ou namespace).
     * @param keys    lista de chaves (paths relativos) dos arquivos a serem excluídos.
     *
     * @throws IllegalArgumentException se {@code storage} ou {@code keys} forem nulos
     *                                  ou se a lista de chaves estiver vazia.
     */
    FileDeleteResponseDto deleteFiles(String storage, List<String> keys);

}

package br.com.mydocs.awsupload.application.usecase;

import br.com.mydocs.awsupload.adapter.web.dto.FileDeleteResponseDto;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Caso de uso responsável por orquestrar o upload de um diretorio com arquivos e sub-diretorios.
 */
public interface DeleteFileUseCase {

    /**
     * Inicia o processo de upload de um único arquivo de forma assíncrona, enfileirando-o
     * para processamento posterior.
     * <p>
     * Este método delega a responsabilidade de manipulação e persistência do arquivo
     * (representado pelo {@link MultipartFile})
     * a um serviço de fila (via {@code queueUploadPort}), permitindo que o cliente
     * receba uma resposta imediata enquanto o upload de fato acontece em segundo plano.
     *
     * @param keys Lista de Keys dos arquivo a serem removidos.
     * @param userId O ID do usuário que está realizando a exclusão.
     * @return {@code true} se o delete do arquivo foi executado com sucesso, {@code false} caso contrário.
     */
    FileDeleteResponseDto execute(List<String> keys, String userId);
}

package br.com.mydocs.awsupload.application.usecase;

import br.com.mydocs.awsupload.dto.file.FileBase64ResponseDto;

/**
 * Caso de uso responsável por orquestrar o upload de um diretorio com arquivos e sub-diretorios.
 */
public interface DownloadFileAsBase64UseCase {

    FileBase64ResponseDto execute(String key, String userId);
}

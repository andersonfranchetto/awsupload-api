package br.com.mydocs.awsupload.application.usecase;

import java.io.InputStream;

/**
 * Caso de uso responsável por orquestrar o upload de um diretorio com arquivos e sub-diretorios.
 */
public interface DownloadFileAsStreamUseCase {

    InputStream execute(String key, String userId);
}

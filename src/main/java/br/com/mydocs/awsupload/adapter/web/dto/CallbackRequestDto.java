package br.com.mydocs.awsupload.adapter.web.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO genérico para receber qualquer tipo de callback do OnlyOffice Document Server.
 *
 * Exemplos cobertos:
 *  - Coedição (status 1)
 *  - Salvamento (status 2)
 *  - Fechamento sem alterações (status 4)
 *  - ForceSave (status 6)
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@AllArgsConstructor
@NoArgsConstructor
public class CallbackRequestDto {

    /** Identificador único do documento */
    private String key;

    /** Status da operação (1, 2, 4, 6 etc.) */
    private Integer status;

    /** Tipo de arquivo (ex: docx, xlsx, pptx) */
    private String filetype;

    /** URL do arquivo atualizado */
    private String url;

    /** URL do arquivo de mudanças (ZIP) */
    private String changesurl;

    /** Tipo do ForceSave, quando aplicável */
    private Integer forcesavetype;

    /** Dados customizados opcionais enviados pelo cliente */
    private String userdata;

    /** Lista de usuários ativos ou envolvidos */
    private List<String> users;

    /** Lista de ações realizadas pelos usuários */
    private List<Action> actions;

    /** Histórico de alterações */
    private History history;

    // ======= Subclasses =======

    @Data
    public static class Action {
        /** Tipo da ação (0 = fechamento, 1 = edição) */
        private Integer type;

        /** ID do usuário associado à ação */
        private String userid;
    }

    @Data
    public static class History {
        /** Alterações realizadas (estrutura dinâmica, pode ser Map ou List) */
        private Object changes;

        /** Versão do servidor do Document Server */
        private String serverVersion;
    }
}

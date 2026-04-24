package br.com.mydocs.awsupload.application.port;

/**
 * Porta responsável pela comunicação com o SQS (Simple Queue Service).
 *
 * <p>Define o contrato para implementações que consumem mensagens de filas SQS,
 * independentemente da infraestrutura utilizada (AWS real, LocalStack, ElasticMQ, etc).</p>
 *
 * <p>Implementações devem garantir:
 * <ul>
 * <li>Long Polling para reduzir custos e latência</li>
 * <li>Processamento assíncrono com CompletableFuture</li>
 * <li>Agendamento controlado de polls</li>
 * <li>Tratamento robusto de erros e retry</li>
 * <li>Graceful shutdown ao desligar a aplicação</li>
 * </ul>
 * </p>
 */
public interface SqsPort {

    /**
     * Inicia o consumidor de mensagens SQS.
     *
     * <p>Deve ser chamado automaticamente via {@link jakarta.annotation.PostConstruct}
     * quando o bean é instanciado. Dá início ao polling contínuo da fila.</p>
     *
     * @see jakarta.annotation.PostConstruct
     */
    void startConsumer();

    /**
     * Realiza uma iteração de polling na fila SQS.
     *
     * <p>Executa Long Polling para receber mensagens, processa-as de forma assíncrona
     * e agenda o próximo poll após o intervalo configurado.</p>
     *
     * <p>Chamada automaticamente pelo {@link #startConsumer()} e reagendada
     * após cada execução (sucesso ou falha).</p>
     */
    void poll();

    /**
     * Encerra o consumidor de forma graceful.
     *
     * <p>Deve ser chamado automaticamente via {@link jakarta.annotation.PreDestroy}
     * quando a aplicação é desligada. Responsável por:
     * <ul>
     * <li>Parar o agendamento de novos polls</li>
     * <li>Aguardar conclusão de processamentos em andamento</li>
     * <li>Fechar conexões com SQS</li>
     * <li>Liberar recursos do executor</li>
     * </ul>
     * </p>
     *
     * @see jakarta.annotation.PreDestroy
     */
    void shutdown();
}

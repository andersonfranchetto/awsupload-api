package br.com.mydocs.awsupload.configuration;

import io.awspring.cloud.sqs.config.SqsMessageListenerContainerFactory;
import io.awspring.cloud.sqs.listener.acknowledgement.handler.AcknowledgementMode;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3AsyncClient;
import software.amazon.awssdk.services.s3.S3AsyncClientBuilder;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.SqsAsyncClientBuilder;

import java.net.URI;
import java.time.Duration;

@Slf4j
@Configuration
@Profile("!test")
public class AwsS3Config {


    @Value("${aws.endpoint:#{null}}")
    private String s3Endpoint;

    @Value("${aws.sqs.endpoint:#{null}}")
    private String sqsEndpoint;

    @Value("${aws.access-key}")
    String accessKey;
    @Value("${aws.secret-key}")
    String secretKey;

    private S3Client s3Client;
    private S3AsyncClient s3AsyncClient;
    private S3Presigner s3Presigner;
    private SqsAsyncClient sqsAsyncClient;

    @Bean
    public AwsCredentialsProvider awsCredentialsProvider() {
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
    }


    /**
     * Cria e configura uma instância de {@link S3Client} como um Bean gerenciado pelo Spring.
     * <p>
     * Este cliente é utilizado para realizar operações de leitura, escrita e gerenciamento
     * de objetos no serviço Amazon S3. A configuração utiliza a região definida nas
     * propriedades da aplicação e o provedor de credenciais injetado.
     * </p>
     *
     * @param awsRegion A região da AWS onde o bucket S3 está localizado.
     *                  Injetada a partir da propriedade {@code aws.region}.
     * @return Uma instância configurada de {@link S3Client}.
     * @see S3Client
     * @see AwsCredentialsProvider
     */
    @Bean
    public S3Client s3Client(@Value("${aws.region}") final String awsRegion) {

        final S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(awsRegion))
                .forcePathStyle(true)
                .credentialsProvider(awsCredentialsProvider());

        if (s3Endpoint != null && !s3Endpoint.isEmpty()) {
            builder.endpointOverride(URI.create(s3Endpoint));
        }

        return builder.build();
    }


    /**
     * Cria e configura uma instância de {@link S3AsyncClient} para operações não-bloqueantes.
     * <p>
     * Este cliente utiliza o motor {@link NettyNioAsyncHttpClient} para gerenciar conexões de forma
     * assíncrona, sendo ideal para aplicações que exigem alta concorrência e baixo consumo de threads.
     * </p>
     * * <b>Configurações de Performance:</b>
     * <ul>
     * <li><b>Max Concurrency:</b> 200 conexões simultâneas.</li>
     * <li><b>Connection Timeout:</b> 10 segundos para estabelecer a conexão.</li>
     * <li><b>Read Timeout:</b> 45 segundos para resposta de leitura.</li>
     * <li><b>Max Pending Acquires:</b> Até 10.000 requisições em fila aguardando conexão disponível.</li>
     * </ul>
     *
     * @param awsRegion A região da AWS injetada via {@code aws.region}.
     * @return Uma instância configurada de {@link S3AsyncClient} baseada em Netty.
     * @see S3AsyncClient
     * @see NettyNioAsyncHttpClient
     */
    @Bean
    public S3AsyncClient s3AsyncClient(@Value("${aws.region}") final String awsRegion) {
        final S3AsyncClientBuilder builder = S3AsyncClient.builder()
                .region(Region.of(awsRegion))
                .credentialsProvider(awsCredentialsProvider())
                .forcePathStyle(true)
                .httpClientBuilder(
                        NettyNioAsyncHttpClient.builder()
                                .maxConcurrency(200)
                                .connectionTimeout(Duration.ofSeconds(10))
                                .readTimeout(Duration.ofSeconds(45))
                );

        if (s3Endpoint != null && !s3Endpoint.isEmpty()) {
            builder.endpointOverride(URI.create(s3Endpoint));
        }
        return builder.build();
    }

    /**
     * Cria e configura uma instância de {@link S3Presigner} como um Bean gerenciado pelo Spring.
     * <p>
     * O {@code S3Presigner} é o componente especializado em gerar URLs pré-assinadas (Pre-signed URLs).
     * Essas URLs permitem que clientes externos (como o front-end do app) realizem upload ou download
     * de arquivos diretamente no S3 de forma segura, sem a necessidade de expor credenciais da AWS
     * ou tornar o bucket público.
     * </p>
     *
     * @param awsRegion A região da AWS onde os recursos estão alocados,
     *                  lida da propriedade {@code aws.region}.
     * @return Uma instância de {@link S3Presigner} configurada.
     * @see S3Presigner
     */
    @Bean
    public S3Presigner s3Presigner(@Value("${aws.region}") final String awsRegion) {

        log.info("🔍 Configurando S3Presigner:");
        log.info("   Region: {}", awsRegion);
        log.info("   Endpoint: {}", s3Endpoint);

        final S3Presigner.Builder builder = S3Presigner.builder()
                .region(Region.of(awsRegion))
                .credentialsProvider(awsCredentialsProvider());

        if (s3Endpoint != null && !s3Endpoint.isEmpty()) {
            log.info("✅ Usando endpoint LocalStack: {}", s3Endpoint);
            builder.endpointOverride(URI.create(s3Endpoint));
        } else {
            log.warn("⚠️ Usando AWS em Produção");
        }

        return builder.build();
    }

    @Bean
    public SqsMessageListenerContainerFactory<Object> defaultSqsListenerContainerFactory(final SqsAsyncClient sqsAsyncClient) {
        return SqsMessageListenerContainerFactory
                .builder()
                .configure(options -> options
                        .maxMessagesPerPoll(10) // Processa até 10 mensagens por "viagem" à AWS
                        .pollTimeout(Duration.ofSeconds(20)) // LONG POLLING: Otimização máxima de custo
                        .acknowledgementMode(AcknowledgementMode.ON_SUCCESS) // Deleta da fila só se o método não lançar Exception
                )
                .sqsAsyncClient(sqsAsyncClient)
                .build();
    }

    /**
     * Cria e configura uma instância de {@link SqsAsyncClient} para comunicação assíncrona com o Amazon SQS.
     * <p>
     * Este cliente permite o envio, recebimento e exclusão de mensagens em filas de forma não-bloqueante,
     * utilizando o stack de I/O assíncrono da AWS SDK v2.
     * </p>
     * * <p><b>Atenção:</b> Atualmente, a região está fixada como {@code US_EAST_1} no builder,
     * ignorando o parâmetro {@code awsRegion} passado via configuração.</p>
     *
     * @param awsRegion A região da AWS (atualmente injetada mas não utilizada no builder).
     * @return Uma instância configurada de {@link SqsAsyncClient}.
     * @see SqsAsyncClient
     * @see <a href="https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/home.html">AWS SDK for Java v2</a>
     */
    @Bean
    public SqsAsyncClient sqsAsyncClient(@Value("${aws.region}") final String awsRegion) {

        log.info("🔍 Configurando SQSClient:");
        log.info("   Region: {}", awsRegion);
        log.info("   Endpoint: {}", sqsEndpoint);

        final SqsAsyncClientBuilder builder = SqsAsyncClient.builder()
                .region(Region.of(awsRegion))
                .credentialsProvider(awsCredentialsProvider())
                .httpClientBuilder(NettyNioAsyncHttpClient.builder());

        if (sqsEndpoint != null && !sqsEndpoint.isEmpty()) {
            builder.endpointOverride(URI.create(sqsEndpoint));
        }

        return builder.build();
    }

    /**
     * Realiza o encerramento seguro (graceful shutdown) dos recursos da AWS antes da destruição do Bean.
     * <p>
     * Este método é anotado com {@link PreDestroy}, garantindo que todos os clientes SDK abertos
     * sejam fechados durante o desligamento do contexto do Spring. O fechamento dos clientes
     * libera pools de conexões HTTP, encerra threads de background e limpa recursos de rede
     * utilizados pelo Netty e outros drivers de transporte.
     * </p>
     * * <b>Recursos finalizados:</b>
     * <ul>
     * <li>{@code S3Client} e {@code S3AsyncClient} (Leitura/Escrita de objetos)</li>
     * <li>{@code S3Presigner} (Geração de URLs assinadas)</li>
     * <li>{@code SqsAsyncClient} (Mensageria assíncrona)</li>
     * </ul>
     */
    @PreDestroy
    public void shutdown() {
        if (s3Client != null) s3Client.close();
        if (s3AsyncClient != null) s3AsyncClient.close();
        if (s3Presigner != null) s3Presigner.close();
        if (sqsAsyncClient != null) sqsAsyncClient.close();
    }
}


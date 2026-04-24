package br.com.mydocs.awsupload.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    /**
     * Configura a especificação OpenAPI para a documentação interativa do Swagger.
     * <p>
     * Este Bean define as informações gerais da API, como título, versão e descrição,
     * além de configurar o esquema de segurança global. A configuração permite que os
     * desenvolvedores testem os endpoints protegidos diretamente pela interface do Swagger
     * utilizando tokens JWT.
     * </p>
     * * <b>Configurações incluídas:</b>
     * <ul>
     * <li><b>Info:</b> Metadados sobre a API MyDocs Aws Upload.</li>
     * <li><b>Security Requirement:</b> Define que a autenticação Bearer é necessária para os recursos.</li>
     * <li><b>Security Schemes:</b> Configura o formato de segurança como HTTP Bearer (JWT).</li>
     * </ul>
     *
     * @return Uma instância de {@link OpenAPI} configurada com suporte a autenticação JWT.
     * @see <a href="https://swagger.io/specification/">OpenAPI Specification</a>
     */
    @Bean
    public OpenAPI mydocsOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MyDocs Aws Upload API")
                        .version("v1.0.0")
                        .description("Documentação da API do sistema de Upload e edição de arquivos"))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                        )
                );
    }
}

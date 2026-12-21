package br.com.assistente.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI assistenteFinanceiroOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Assistente Financeiro API")
                        .version("1.0.0")
                        .description("API REST (HTTP :8080) e gRPC/Protobuf (:9090) do Assistente Financeiro para integração com Bot do Telegram. Controle de fluxo de caixa pessoal, cota diária dinâmica com lazy rollover e provisão de compromissos recorrentes e parcelados.")
                        .contact(new Contact().name("Equipe Assistente Financeiro")))
                .addSecurityItem(new SecurityRequirement().addList("ServiceToken").addList("TelegramId"))
                .components(new Components()
                        .addSecuritySchemes("ServiceToken", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Service-Token")
                                .description("Chave secreta compartilhada entre o Bot Telegram e o Backend Spring Boot"))
                        .addSecuritySchemes("TelegramId", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-Telegram-Id")
                                .description("Identificador único do usuário no Telegram (número positivo)")));
    }
}

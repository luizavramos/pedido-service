package com.pedidos.pedido.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Pedido Service API")
                        .description("API para processamento e orquestração de pedidos do sistema de e-commerce")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipe de Desenvolvimento")
                                .email("dev@pedidos.com")
                                .url("https://github.com/pedidos/pedido-service"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8084")
                                .description("Ambiente de Desenvolvimento"),
                        new Server()
                                .url("https://api.pedidos.com")
                                .description("Ambiente de Produção")
                ))
                .tags(List.of(
                        new Tag()
                                .name("Pedidos")
                                .description("Operações relacionadas ao gerenciamento de pedidos"),
                        new Tag()
                                .name("Status")
                                .description("Operações de consulta de status dos pedidos")
                ));
    }
}
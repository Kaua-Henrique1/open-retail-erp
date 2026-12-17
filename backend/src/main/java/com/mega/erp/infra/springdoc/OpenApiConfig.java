package com.mega.erp.infra.springdoc;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;

import java.util.Map;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                .info(new Info()
                        .title("VendaMais ERP - API")
                        .version("v1.0")
                        .description("Documentação dos endpoints do sistema ERP para Gestão de Estoque e Frente de Caixa (PDV).")
                        .contact(new Contact()
                                .name("Equipe de Desenvolvimento")
                                .email("kaua2006henrique@gmail.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }

    @Bean
    @Profile("dev")
    public OpenApiCustomizer seedAdminLoginExample() {
        return openApi -> {
            var loginPath = openApi.getPaths().get("/api/v1/autenticacao/entrar");
            if (loginPath != null) {
                loginPath.getPost().getRequestBody().getContent()
                        .get(MediaType.APPLICATION_JSON_VALUE)
                        .setExample(Map.of("email", "admin@megaerp.com", "password", "MegaErpDev@123"));
            }
        };
    }
}

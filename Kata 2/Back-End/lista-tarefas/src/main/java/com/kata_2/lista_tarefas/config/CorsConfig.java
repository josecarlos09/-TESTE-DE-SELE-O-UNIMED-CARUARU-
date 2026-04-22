package com.kata_2.lista_tarefas.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuração global de CORS (Cross-Origin Resource Sharing).
 * Sem essa configuração, o Spring rejeita o preflight com 403,
 * e o browser cancela a requisição original.
 *
 * Em produção: substituir "*" pela URL real do frontend.
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // aplica a todos os endpoints
                .allowedOriginPatterns("*") // qualquer origem (dev)
                .allowedMethods(  // métodos usados pelo frontend
                    "GET", "POST", "PUT",
                    "PATCH", "DELETE", "OPTIONS"
                )
                .allowedHeaders("*") // todos os headers
                .allowCredentials(false) // sem cookies/auth por enquanto
                .maxAge(3600); // cacheia preflight por 1h
    }
}

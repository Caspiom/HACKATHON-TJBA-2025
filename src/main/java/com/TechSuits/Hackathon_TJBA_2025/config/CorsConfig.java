package com.TechSuits.Hackathon_TJBA_2025.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.Arrays;

/**
 * Configuração de CORS para permitir requisições do frontend React.
 * <p>
 * Durante desenvolvimento, permite requisições de localhost:5173 (porta padrão do Vite).
 *
 * @author TechSuits - Hackathon TJBA 2025
 */
@Configuration
public class CorsConfig {

    /**
     * Configura o filtro CORS para toda a aplicação.
     * <p>
     * Permite:
     * - Requisições de http://localhost:5173 (Vite dev server)
     * - Todos os métodos HTTP (GET, POST, PUT, DELETE, OPTIONS)
     * - Todos os headers
     * - Credenciais (cookies, authorization headers)
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // Permitir requisições de localhost:5173 (Vite) e localhost:3000 (caso use outra porta)
        config.setAllowedOrigins(Arrays.asList(
                "http://localhost:5173",
                "http://localhost:3000",
                "http://127.0.0.1:5173",
                "http://127.0.0.1:3000"
        ));

        // Permitir credenciais (cookies, authorization)
        config.setAllowCredentials(true);

        // Permitir todos os headers
        config.addAllowedHeader("*");

        // Permitir todos os métodos HTTP
        config.setAllowedMethods(Arrays.asList(
                "GET",
                "POST",
                "PUT",
                "DELETE",
                "OPTIONS",
                "PATCH"
        ));

        // Headers que podem ser expostos ao cliente
        config.setExposedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Total-Count"
        ));

        // Configurar para todas as rotas
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);

        return new CorsFilter(source);
    }
}


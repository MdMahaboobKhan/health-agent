package com.vita.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CorsConfig — Cross-Origin Resource Sharing configuration
 *
 * WHAT IS CORS?
 * Browsers enforce a security policy called the "Same-Origin Policy".
 * By default, a webpage can only make API calls to the SAME domain it
 * was loaded from.
 *
 * Our setup:
 *   Frontend: https://yourusername.github.io   (different domain)
 *   Backend:  https://vita-api.railway.app     (different domain)
 *
 * Without CORS config: browser BLOCKS the frontend from calling the backend.
 * With CORS config: we tell the browser "yes, these origins are allowed".
 *
 * @Configuration — marks this as a Spring configuration class.
 * @Bean methods inside @Configuration classes are managed by Spring.
 * Spring calls webMvcConfigurer() once and stores the result as a bean.
 */
@Configuration
public class CorsConfig {

    /**
     * Reads the comma-separated allowed origins from application.properties
     * e.g. "http://localhost:3000,https://yourusername.github.io"
     */
    @Value("${vita.cors.allowed.origins}")
    private String allowedOrigins;

    @Bean
    public WebMvcConfigurer webMvcConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry
                    // Apply to all API endpoints
                    .addMapping("/api/**")
                    // Split the comma-separated string into an array
                    .allowedOrigins(allowedOrigins.split(","))
                    // Allow these HTTP methods
                    .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                    // Allow all headers (including our custom ones if needed)
                    .allowedHeaders("*")
                    // How long browsers can cache the CORS preflight response (seconds)
                    .maxAge(3600);
            }
        };
    }
}

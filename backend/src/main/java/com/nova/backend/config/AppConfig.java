package com.nova.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * Application-level beans.
 * Configures RestTemplate with connection and read timeouts.
 */
@Configuration
public class AppConfig {

    /** Connection timeout in milliseconds (default: 10 seconds) */
    @Value("${nova.ai.connect-timeout:10000}")
    private int connectTimeout;

    /** Read timeout in milliseconds (default: 60 seconds — LLM APIs can be slow) */
    @Value("${nova.ai.read-timeout:60000}")
    private int readTimeout;

    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return new RestTemplate(factory);
    }
}

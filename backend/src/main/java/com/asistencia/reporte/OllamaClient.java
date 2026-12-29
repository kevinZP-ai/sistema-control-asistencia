package com.asistencia.reporte;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Component
public class OllamaClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);

    private final boolean enabled;
    private final String model;
    private final RestClient restClient;

    public OllamaClient(
            @Value("${app.ai.enabled:true}") boolean enabled,
            @Value("${app.ai.ollama-url:http://localhost:11434}") String ollamaUrl,
            @Value("${app.ai.model:llama3.2}") String model,
            @Value("${app.ai.timeout-seconds:12}") int timeoutSeconds
    ) {
        this.enabled = enabled;
        this.model = model;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(Math.min(5, Math.max(1, timeoutSeconds))));
        factory.setReadTimeout(Duration.ofSeconds(Math.max(2, timeoutSeconds)));
        this.restClient = RestClient.builder()
                .baseUrl(ollamaUrl)
                .requestFactory(factory)
                .build();
    }

    public String getModel() {
        return model;
    }

    public Optional<String> generarResumen(String prompt) {
        if (!enabled) {
            return Optional.empty();
        }
        try {
            JsonNode response = restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", model,
                            "prompt", prompt,
                            "stream", false
                    ))
                    .retrieve()
                    .body(JsonNode.class);
            if (response != null && response.hasNonNull("response")) {
                String text = response.get("response").asText("").trim();
                if (!text.isBlank()) {
                    return Optional.of(text);
                }
            }
            return Optional.empty();
        } catch (Exception ex) {
            log.warn("Ollama local no disponible ({}); aplicando degradación elegante determinística.", ex.getMessage());
            return Optional.empty();
        }
    }
}

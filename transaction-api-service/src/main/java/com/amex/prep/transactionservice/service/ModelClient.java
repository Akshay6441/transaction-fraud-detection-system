package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.exception.ApiException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Talks to the model service about the model itself (scoring is done by fraud-check-service). */
@Component
@Slf4j
public class ModelClient {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient restClient;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public ModelClient(RestClient.Builder builder, ObjectMapper objectMapper,
                       @Value("${app.ml.url:}") String url,
                       @Value("${app.ml.api-key:}") String apiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(120_000); // retraining takes a while
        this.restClient = url.isBlank() ? null : builder.baseUrl(url).requestFactory(factory).build();
        this.apiKey = apiKey;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> info() {
        return call(() -> restClient.get().uri("/model").header("X-API-Key", apiKey)
                .retrieve().body(JSON));
    }

    public Map<String, Object> retrain(List<Map<String, Object>> examples) {
        return call(() -> restClient.post().uri("/retrain").header("X-API-Key", apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("examples", examples))
                .retrieve().body(JSON));
    }

    public Map<String, Object> reset() {
        return call(() -> restClient.post().uri("/model/reset").header("X-API-Key", apiKey)
                .retrieve().body(JSON));
    }

    private Map<String, Object> call(Supplier<Map<String, Object>> request) {
        if (restClient == null) {
            throw unavailable();
        }
        try {
            return request.get();
        } catch (RestClientResponseException e) {
            // Pass on the model service's own explanation, such as "not enough reviewed payments".
            int status = e.getStatusCode().value();
            if (status == 400 || status == 409) {
                throw new ApiException(HttpStatus.valueOf(status), detail(e.getResponseBodyAsString()));
            }
            log.warn("Model service answered {}", status);
            throw unavailable();
        } catch (RestClientException e) {
            log.warn("Model service unavailable: {}", e.getMessage());
            throw unavailable();
        }
    }

    private String detail(String body) {
        try {
            return objectMapper.readTree(body).path("detail").asText("The model service refused the request");
        } catch (JsonProcessingException e) {
            return "The model service refused the request";
        }
    }

    private static ApiException unavailable() {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The model service is not available");
    }
}

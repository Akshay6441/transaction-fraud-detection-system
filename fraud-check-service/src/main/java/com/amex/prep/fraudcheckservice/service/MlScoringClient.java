package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Calls the FastAPI /score endpoint. Returns empty when it cannot give a score. */
@Component
@Slf4j
public class MlScoringClient {

    public record Score(@JsonProperty("fraud_probability") Double probability,
                        @JsonProperty("is_fraud") Boolean fraud) {
    }

    private final RestClient restClient;
    private final String apiKey;

    public MlScoringClient(@Value("${app.ml.url:}") String url,
                           @Value("${app.ml.api-key:}") String apiKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.restClient = url.isBlank() ? null
                : RestClient.builder().baseUrl(url).requestFactory(factory).build();
        this.apiKey = apiKey;
    }

    public Optional<Score> score(TransactionEvent event) {
        if (restClient == null || event.getFeatures() == null) {
            return Optional.empty();
        }
        Map<String, Object> body = new HashMap<>(event.getFeatures());
        body.put("Amount", event.getAmount());
        try {
            Score score = restClient.post()
                    .uri("/score")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-API-Key", apiKey)
                    .body(body)
                    .retrieve()
                    .body(Score.class);
            return Optional.ofNullable(score)
                    .filter(s -> s.probability() != null && s.fraud() != null);
        } catch (RestClientException e) {
            log.warn("ML scoring unavailable for [{}], using rule only: {}",
                    event.getTransactionId(), e.getMessage());
            return Optional.empty();
        }
    }
}

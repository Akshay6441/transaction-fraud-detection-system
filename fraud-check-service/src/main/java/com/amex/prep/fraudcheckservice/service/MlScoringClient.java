package com.amex.prep.fraudcheckservice.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Optional;

/** Calls the FastAPI /score/transaction endpoint. Returns empty when it cannot give a score. */
@Component
@Slf4j
public class MlScoringClient {

    public record Features(double amount, int hour,
                           @JsonProperty("txns_last_10_min") long recentCount,
                           @JsonProperty("amount_ratio") double amountRatio,
                           @JsonProperty("new_device") boolean newDevice,
                           boolean foreign, String category) {
    }

    public record Factor(String label, double impact) {
    }

    public record Score(@JsonProperty("fraud_probability") Double probability, List<Factor> reasons) {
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

    public Optional<Score> score(Features features) {
        if (restClient == null) {
            return Optional.empty();
        }
        try {
            Score score = restClient.post()
                    .uri("/score/transaction")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-API-Key", apiKey)
                    .body(features)
                    .retrieve()
                    .body(Score.class);
            return Optional.ofNullable(score).filter(s -> s.probability() != null);
        } catch (RestClientException e) {
            log.warn("ML scoring unavailable, using rules only: {}", e.getMessage());
            return Optional.empty();
        }
    }
}

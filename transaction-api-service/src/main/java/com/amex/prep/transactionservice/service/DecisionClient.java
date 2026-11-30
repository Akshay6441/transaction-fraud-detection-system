package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.TransactionEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Asks fraud-check-service to decide a payment now instead of waiting for the Kafka event. */
@Component
@Slf4j
public class DecisionClient {

    private final RestClient restClient;
    private final String key;

    public DecisionClient(RestClient.Builder builder,
                          @Value("${app.fraud.url:}") String url,
                          @Value("${app.fraud.internal-key:}") String key) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1000);
        factory.setReadTimeout(6000);
        this.restClient = url.isBlank() || key.isBlank() ? null
                : builder.baseUrl(url).requestFactory(factory).build();
        this.key = key;
    }

    /** Returns false if no decision was made; the queued event will still be processed. */
    public boolean evaluate(TransactionEvent event) {
        if (restClient == null) {
            return false;
        }
        try {
            restClient.post().uri("/internal/decisions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Internal-Key", key)
                    .body(event)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.warn("Instant decision unavailable, leaving payment queued: {}", e.getMessage());
            return false;
        }
    }
}

package com.amex.prep.fraudcheckservice.kafka;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/** Reads a message shaped like the API service's, using the real application.yml settings. */
class TransactionEventDeserializationTest {

    @Test
    void readsEventPublishedByTransactionApiService() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new FileSystemResource("src/main/resources/application.yml"));
        Properties properties = yaml.getObject();

        String prefix = "spring.kafka.consumer.properties.";
        Map<String, Object> config = new HashMap<>();
        properties.forEach((key, value) -> {
            String name = key.toString();
            if (name.startsWith(prefix + "spring.json.")) {
                config.put(name.substring(prefix.length()), value.toString());
            }
        });

        RecordHeaders headers = new RecordHeaders();
        headers.add("__TypeId__", "com.amex.prep.transactionservice.dto.TransactionEvent"
                .getBytes(StandardCharsets.UTF_8));
        String json = "{\"transactionId\":\"txn-1\",\"amount\":75000,\"currency\":\"INR\","
                + "\"createdAt\":\"2026-01-01T00:00:00Z\"}";

        try (JsonDeserializer<Object> deserializer = new JsonDeserializer<>()) {
            deserializer.configure(config, false);
            Object result = deserializer.deserialize(
                    "transaction-events", headers, json.getBytes(StandardCharsets.UTF_8));

            assertThat(result).isInstanceOf(TransactionEvent.class);
            assertThat(((TransactionEvent) result).getTransactionId()).isEqualTo("txn-1");
        }
    }
}

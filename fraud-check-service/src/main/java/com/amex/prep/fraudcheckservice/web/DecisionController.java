package com.amex.prep.fraudcheckservice.web;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.service.DecisionRecorder;
import com.amex.prep.fraudcheckservice.service.FraudCheckService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Internal endpoint for instant decisions. Disabled unless a shared key is configured. */
@RestController
@RequestMapping("/internal/decisions")
public class DecisionController {

    private final FraudCheckService fraudCheckService;
    private final DecisionRecorder recorder;
    private final byte[] key;

    public DecisionController(FraudCheckService fraudCheckService, DecisionRecorder recorder,
                              @Value("${app.internal-key:}") String key) {
        this.fraudCheckService = fraudCheckService;
        this.recorder = recorder;
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    @PostMapping
    public ResponseEntity<Void> decide(
            @RequestHeader(name = "X-Internal-Key", defaultValue = "") String given,
            @RequestBody TransactionEvent event) {
        if (key.length == 0 || !MessageDigest.isEqual(key, given.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        recorder.record(event, fraudCheckService.evaluate(event));
        return ResponseEntity.noContent().build();
    }
}

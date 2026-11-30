package com.amex.prep.transactionservice.controller;

import com.amex.prep.transactionservice.dto.AlertsResponse;
import com.amex.prep.transactionservice.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertRepository alerts;

    @GetMapping
    public AlertsResponse list(@RequestParam(name = "all", defaultValue = "false") boolean all) {
        return new AlertsResponse(alerts.countByAcknowledgedAtIsNull(), all
                ? alerts.findTop50ByOrderByIdDesc()
                : alerts.findTop50ByAcknowledgedAtIsNullOrderByIdDesc());
    }

    /** Marking an alert that is already read changes nothing. */
    @PostMapping("/{id}/acknowledge")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acknowledge(@PathVariable("id") Long id, Principal principal) {
        alerts.acknowledge(id, principal.getName(), Instant.now());
    }

    @PostMapping("/acknowledge-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acknowledgeAll(Principal principal) {
        alerts.acknowledgeAll(principal.getName(), Instant.now());
    }
}

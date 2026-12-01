package com.amex.prep.transactionservice.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SessionServiceTest {

    private final SessionService service = new SessionService();

    @Test
    void aTicketWorksOnceAndOnlyWithItsVerifier() {
        String wrong = service.ticket("sam", "right");
        assertThat(service.redeem(wrong, "wrong")).isEmpty();
        assertThat(service.redeem(wrong, "right")).isEmpty();

        String ticket = service.ticket("sam", "right");
        String token = service.redeem(ticket, "right").orElseThrow().token();
        assertThat(service.redeem(ticket, "right")).isEmpty();
        assertThat(service.username(token)).contains("sam");

        service.end(token);
        assertThat(service.username(token)).isEmpty();
    }
}

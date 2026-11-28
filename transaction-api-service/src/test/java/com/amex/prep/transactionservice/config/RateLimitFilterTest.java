package com.amex.prep.transactionservice.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    @Test
    void blocksAfterLimit_andResetsNextMinute() {
        RateLimitFilter filter = new RateLimitFilter(2);

        assertThat(filter.allow("a", 0)).isTrue();
        assertThat(filter.allow("a", 1)).isTrue();
        assertThat(filter.allow("a", 2)).isFalse();
        assertThat(filter.allow("b", 3)).isTrue();
        assertThat(filter.allow("a", 60_000)).isTrue();
    }
}

package com.amex.prep.transactionservice.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record StatsResponse(long total, Map<String, Long> byStatus, BigDecimal flaggedAmount,
                            List<DailyCount> lastSevenDays) {

    public record DailyCount(LocalDate date, long total, long flagged) {
    }
}

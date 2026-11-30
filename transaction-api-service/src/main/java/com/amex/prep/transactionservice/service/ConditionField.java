package com.amex.prep.transactionservice.service;

import java.util.Set;

/** The payment facts a custom rule can test. Must match what fraud-check-service provides. */
public enum ConditionField {
    AMOUNT(Kind.NUMBER),
    HOUR(Kind.NUMBER),
    RECENT_COUNT(Kind.NUMBER),
    AMOUNT_RATIO(Kind.NUMBER),
    NEW_DEVICE(Kind.YES_NO),
    COUNTRY(Kind.TEXT),
    CATEGORY(Kind.TEXT),
    MERCHANT(Kind.TEXT),
    CUSTOMER(Kind.TEXT),
    EMAIL_DOMAIN(Kind.TEXT),
    IP_ADDRESS(Kind.TEXT),
    SHARED_USERS(Kind.NUMBER);

    public enum Kind {
        NUMBER(Set.of("GT", "GTE", "LT", "LTE", "EQ", "NEQ")),
        YES_NO(Set.of("EQ", "NEQ")),
        TEXT(Set.of("EQ", "NEQ", "CONTAINS"));

        private final Set<String> operators;

        Kind(Set<String> operators) {
            this.operators = operators;
        }
    }

    private final Kind kind;

    ConditionField(Kind kind) {
        this.kind = kind;
    }

    public boolean accepts(String operator, String value) {
        if (!kind.operators.contains(operator)) {
            return false;
        }
        return switch (kind) {
            case NUMBER -> value.matches("-?\\d{1,15}(\\.\\d{1,4})?");
            case YES_NO -> value.equals("true") || value.equals("false");
            case TEXT -> true;
        };
    }
}

package com.amex.prep.fraudcheckservice.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Tests the conditions of a custom rule against the facts known about a payment. */
final class CustomRuleMatcher {

    record Condition(String field, String operator, String value) {
    }

    private CustomRuleMatcher() {
    }

    /** All conditions must hold. An unknown field or value never matches. */
    static boolean matches(List<Condition> conditions, Map<String, Object> facts) {
        return !conditions.isEmpty()
                && conditions.stream().allMatch(c -> matches(c, facts.get(c.field())));
    }

    private static boolean matches(Condition c, Object actual) {
        if (actual == null) {
            return false;
        }
        if (actual instanceof Number number) {
            double left = number.doubleValue();
            double right;
            try {
                right = Double.parseDouble(c.value());
            } catch (NumberFormatException e) {
                return false;
            }
            return switch (c.operator()) {
                case "GT" -> left > right;
                case "GTE" -> left >= right;
                case "LT" -> left < right;
                case "LTE" -> left <= right;
                case "EQ" -> left == right;
                case "NEQ" -> left != right;
                default -> false;
            };
        }
        String left = actual.toString().toLowerCase(Locale.ROOT);
        String right = c.value().trim().toLowerCase(Locale.ROOT);
        return switch (c.operator()) {
            case "EQ" -> left.equals(right);
            case "NEQ" -> !left.equals(right);
            case "CONTAINS" -> left.contains(right);
            default -> false;
        };
    }

    static String describe(List<Condition> conditions) {
        return String.join(" and ", conditions.stream().map(c -> {
            String operator = switch (c.operator()) {
                case "GT" -> ">";
                case "GTE" -> ">=";
                case "LT" -> "<";
                case "LTE" -> "<=";
                case "EQ" -> "is";
                case "NEQ" -> "is not";
                default -> "contains";
            };
            return c.field().toLowerCase(Locale.ROOT).replace('_', ' ') + " " + operator + " " + c.value();
        }).toList());
    }
}

package com.amex.prep.fraudcheckservice.service;

/**
 * @param recentCount   other payments in the 10 minutes before this one
 * @param approvedCount earlier approved payments
 * @param averageAmount average of those payments, 0 when there are none
 * @param newDevice     customer has approved history, but not on this device
 */
public record CustomerHistory(long recentCount, long approvedCount, double averageAmount, boolean newDevice) {
}

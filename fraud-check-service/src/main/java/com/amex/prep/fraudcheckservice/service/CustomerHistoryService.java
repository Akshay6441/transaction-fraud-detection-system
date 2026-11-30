package com.amex.prep.fraudcheckservice.service;

import com.amex.prep.fraudcheckservice.dto.TransactionEvent;
import com.amex.prep.fraudcheckservice.model.TransactionStatus;
import com.amex.prep.fraudcheckservice.repository.TransactionRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class CustomerHistoryService {

    private final TransactionRecordRepository repository;

    public CustomerHistory load(TransactionEvent event) {
        String customer = event.getCustomerId();
        if (customer == null || event.getCreatedAt() == null) {
            return new CustomerHistory(0, 0, 0, false);
        }
        String id = event.getTransactionId();
        long recent = repository.countByCustomerIdAndCreatedAtGreaterThanEqualAndCreatedAtLessThanEqualAndIdNot(
                customer, event.getCreatedAt().minus(Duration.ofMinutes(10)), event.getCreatedAt(), id);
        long approved = repository.countByCustomerIdAndStatusAndIdNot(customer, TransactionStatus.APPROVED, id);
        Double average = repository.averageAmount(customer, TransactionStatus.APPROVED, id);
        boolean newDevice = approved > 0 && event.getDeviceId() != null
                && !repository.existsByCustomerIdAndDeviceIdAndStatusAndIdNot(
                        customer, event.getDeviceId(), TransactionStatus.APPROVED, id);
        return new CustomerHistory(recent, approved, average == null ? 0 : average, newDevice);
    }

    /** How many other customers used this device, email, phone or IP address. */
    public long sharedUsers(TransactionEvent event) {
        if (event.getCustomerId() == null) {
            return 0;
        }
        return repository.otherCustomersSharing(event.getCustomerId(), orEmpty(event.getDeviceId()),
                orEmpty(event.getEmail()), orEmpty(event.getPhone()), orEmpty(event.getIpAddress()));
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}

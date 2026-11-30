package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.repository.AppUserRepository;
import com.amex.prep.transactionservice.repository.EvidenceRepository;
import com.amex.prep.transactionservice.repository.TransactionRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class CaseServiceTest {

    private final CaseService service = new CaseService(mock(TransactionRepository.class),
            mock(EvidenceRepository.class), mock(AppUserRepository.class), mock(AuditService.class));

    @Test
    void assign_rejectsAnUnknownUser() {
        assertThatThrownBy(() -> service.assign("txn-1", "nobody", "admin"))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void fileTypeMustAgreeWithTheContent() {
        assertThat(CaseService.contentType("proof.pdf", "%PDF-1.4".getBytes())).isEqualTo("application/pdf");
        assertThatThrownBy(() -> CaseService.contentType("proof.pdf", "MZ program".getBytes()))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> CaseService.contentType("page.html", "<html>".getBytes()))
                .isInstanceOf(ApiException.class);
    }
}

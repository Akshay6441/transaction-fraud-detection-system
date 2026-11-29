package com.amex.prep.transactionservice.service;

import com.amex.prep.transactionservice.dto.ListEntryRequest;
import com.amex.prep.transactionservice.exception.ApiException;
import com.amex.prep.transactionservice.model.ListEntry;
import com.amex.prep.transactionservice.repository.ListEntryRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListServiceTest {

    private final ListEntryRepository repository = mock(ListEntryRepository.class);
    private final ListService service = new ListService(repository, mock(AuditService.class));

    private ListEntryRequest request(String value) {
        ListEntryRequest request = new ListEntryRequest();
        request.setListType(ListEntry.ListType.BLOCK);
        request.setSubjectType(ListEntry.SubjectType.DEVICE);
        request.setValue(value);
        return request;
    }

    @Test
    void add_storesTheValueInLowerCase() {
        when(repository.save(any(ListEntry.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.add(request("  Laptop-9 "), "admin").getSubjectValue()).isEqualTo("laptop-9");
    }

    @Test
    void add_rejectsAValueAlreadyListed() {
        when(repository.existsBySubjectTypeAndSubjectValue(ListEntry.SubjectType.DEVICE, "laptop-9"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.add(request("laptop-9"), "admin"))
                .isInstanceOf(ApiException.class);
    }
}

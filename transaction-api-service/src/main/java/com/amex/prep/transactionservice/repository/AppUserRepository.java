package com.amex.prep.transactionservice.repository;

import com.amex.prep.transactionservice.model.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppUserRepository extends JpaRepository<AppUser, String> {
}

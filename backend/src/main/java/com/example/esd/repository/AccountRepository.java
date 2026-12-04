package com.example.esd.repository;

import com.example.esd.entity.Account;
import com.example.esd.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {
    Optional<Account> findByProviderIdAndAccountId(String providerId, String accountId);
    Optional<Account> findByUserAndProviderId(User user, String providerId);
}

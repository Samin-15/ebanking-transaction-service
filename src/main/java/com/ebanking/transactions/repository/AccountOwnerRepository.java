package com.ebanking.transactions.repository;

import com.ebanking.transactions.entity.AccountOwner;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for resolving IBANs to customer IDs.
 */
public interface AccountOwnerRepository extends JpaRepository<AccountOwner, String> {
}

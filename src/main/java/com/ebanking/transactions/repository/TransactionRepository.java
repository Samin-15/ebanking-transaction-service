package com.ebanking.transactions.repository;

import com.ebanking.transactions.entity.TransactionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for persisting and querying customer transactions.
 */
public interface TransactionRepository extends JpaRepository<TransactionEntity, String> {
}

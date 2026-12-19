package com.ebanking.transactions.repository;

import com.ebanking.transactions.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
/**
 * Spring Data JPA repository for persisting and querying customer transactions.
 */
public interface TransactionRepository extends JpaRepository<TransactionEntity, String> {

    /**
     * Fetches a paginated slice of transactions for a specific customer within an inclusive date range,
     * ordered newest-first. Leverages the composite index (customer_id, value_date DESC).
     */
    Page<TransactionEntity> findByCustomerIdAndValueDateBetweenOrderByValueDateDesc(
            String customerId,
            LocalDate startDate,
            LocalDate endDate,
            Pageable pageable
    );
}

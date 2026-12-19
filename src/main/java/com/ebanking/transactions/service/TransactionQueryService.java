package com.ebanking.transactions.service;

import com.ebanking.transactions.dto.TransactionItemResponse;
import com.ebanking.transactions.dto.TransactionPageResponse;
import com.ebanking.transactions.entity.TransactionEntity;
import com.ebanking.transactions.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Coordinates paginated transaction queries and computes page-level credit/debit totals
 * at current exchange rates.
 */
@Service
@RequiredArgsConstructor
public class TransactionQueryService {

    private final TransactionRepository transactionRepository;
    private final ExchangeRateService exchangeRateService;

    /**
     * Retrieves one page of transactions for a customer in the specified calendar month
     * and calculates total credits and total debits for that page in the target currency.
     */
    @Transactional(readOnly = true)
    public TransactionPageResponse getMonthlyTransactions(
            String customerId,
            YearMonth month,
            String targetCurrency,
            int page,
            int size
    ) {
        LocalDate startDate = month.atDay(1);
        LocalDate endDate = month.atEndOfMonth();

        Page<TransactionEntity> txPage = transactionRepository
                .findByCustomerIdAndValueDateBetweenOrderByValueDateDesc(
                        customerId, startDate, endDate, PageRequest.of(page, size)
                );

        BigDecimal totalCredit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDebit = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        // Calculate credit and debit sums strictly for the transactions on the current page
        for (TransactionEntity tx : txPage.getContent()) {
            BigDecimal converted = exchangeRateService.convert(tx.getAmount(), tx.getCurrency(), targetCurrency);
            if (converted.compareTo(BigDecimal.ZERO) >= 0) {
                totalCredit = totalCredit.add(converted);
            } else {
                // Report totalDebit as a positive magnitude representing total outgoing funds
                totalDebit = totalDebit.add(converted.abs());
            }
        }

        List<TransactionItemResponse> items = txPage.getContent().stream()
                .map(tx -> new TransactionItemResponse(
                        tx.getId(),
                        tx.getIban(),
                        tx.getAmount(),
                        tx.getCurrency(),
                        tx.getValueDate(),
                        tx.getDescription()
                ))
                .toList();

        return new TransactionPageResponse(
                customerId,
                month.toString(),
                targetCurrency.toUpperCase(),
                txPage.getNumber(),
                txPage.getSize(),
                txPage.getTotalElements(),
                txPage.getTotalPages(),
                totalCredit,
                totalDebit,
                items
        );
    }
}


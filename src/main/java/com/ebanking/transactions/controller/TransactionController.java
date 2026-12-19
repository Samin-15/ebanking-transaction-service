package com.ebanking.transactions.controller;

import com.ebanking.transactions.dto.TransactionPageResponse;
import com.ebanking.transactions.service.TransactionQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

/**
 * REST controller exposing paginated monthly money account transactions for authenticated customers.
 */
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Validated
public class TransactionController {

    private final TransactionQueryService queryService;

    /**
     * Returns a paginated list of transactions for the authenticated user in the requested calendar month.
     * The customer identity is extracted exclusively from the verified JWT 'sub' claim to prevent
     * horizontal privilege escalation (IDOR).
     */
    @GetMapping
    @Operation(summary = "Get paginated monthly transactions with converted credit/debit page totals")
    public TransactionPageResponse getTransactions(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Calendar month in YYYY-MM format", example = "2020-10")
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            @Parameter(description = "Target ISO 4217 currency code for page totals", example = "CHF")
            @RequestParam(defaultValue = "CHF") @Pattern(regexp = "^[A-Za-z]{3}$") String targetCurrency,
            @Parameter(description = "Zero-based page index", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Number of records per page (1-100)", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        String customerId = jwt.getSubject();
        return queryService.getMonthlyTransactions(customerId, month, targetCurrency, page, size);
    }
}


package com.ebanking.transactions.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * JPA entity mapping an account IBAN to its owning e-Banking customer identifier.
 */
@Entity
@Table(name = "account_owners")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AccountOwner {

    @Id
    private String iban;

    @Column(name = "customer_id", nullable = false)
    private String customerId;
}


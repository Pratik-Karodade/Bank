package com.calderbridge.banking.accounts;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    @EntityGraph(attributePaths = "customer")
    Page<Loan> findAll(Pageable pageable);
}

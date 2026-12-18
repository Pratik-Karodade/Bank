package com.calderbridge.banking.accounts;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardRepository extends JpaRepository<Card, Long> {
    @EntityGraph(attributePaths = "customer")
    Page<Card> findAll(Pageable pageable);
}

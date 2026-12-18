package com.calderbridge.banking.accounts;

import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, Long> {
    @Query("""
        select t from BankTransaction t
        where t.account.id = :accountId and t.occurredAt >= :from and t.occurredAt < :to""")
    Page<BankTransaction> statement(@Param("accountId") Long accountId, @Param("from") Instant from,
                                    @Param("to") Instant to, Pageable pageable);

    /** History across all of one customer's accounts. */
    @Query(value = """
        select t from BankTransaction t join fetch t.account a
        where a.customer.id = :customerId and t.type in :types and t.occurredAt >= :from and t.occurredAt < :to""",
        countQuery = """
        select count(t) from BankTransaction t
        where t.account.customer.id = :customerId and t.type in :types and t.occurredAt >= :from and t.occurredAt < :to""")
    Page<BankTransaction> history(@Param("customerId") Long customerId, @Param("types") java.util.Collection<BankTransaction.Type> types,
                                  @Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    /** Bank-wide ledger for staff. */
    @Query(value = """
        select t from BankTransaction t join fetch t.account a join fetch a.customer
        where t.type in :types and t.occurredAt >= :from and t.occurredAt < :to""",
        countQuery = "select count(t) from BankTransaction t where t.type in :types and t.occurredAt >= :from and t.occurredAt < :to")
    Page<BankTransaction> ledger(@Param("types") java.util.Collection<BankTransaction.Type> types,
                                 @Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    List<BankTransaction> findTop5ByAccountCustomerIdOrderByOccurredAtDescIdDesc(Long customerId);
}

package com.calderbridge.banking.accounts;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AccountRepository extends JpaRepository<Account, Long> {
    @EntityGraph(attributePaths = "customer")
    Page<Account> findAll(Pageable pageable);

    List<Account> findByCustomerIdOrderByAccountNumber(Long customerId);

    Optional<Account> findByAccountNumberAndCustomerId(String accountNumber, Long customerId);

    @Query("select a.id from Account a where a.accountNumber = :number")
    Optional<Long> idOf(@Param("number") String accountNumber);

    @Query("select a.id from Account a where a.accountNumber = :number and a.customer.id = :customerId")
    Optional<Long> idOfOwned(@Param("number") String accountNumber, @Param("customerId") Long customerId);

    /** Row-locks the accounts; callers must pass ids in ascending order to avoid deadlocks. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id in :ids order by a.id")
    List<Account> lockAllById(@Param("ids") List<Long> ids);
}

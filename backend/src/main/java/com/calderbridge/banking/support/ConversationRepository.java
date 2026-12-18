package com.calderbridge.banking.support;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<SupportConversation, Long> {
    Optional<SupportConversation> findFirstByCustomerIdOrderByIdDesc(Long customerId);

    /** Row lock so two concurrent first messages cannot open two conversations for one customer. */
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from SupportConversation c where c.id = :id")
    Optional<SupportConversation> lockById(@Param("id") Long id);

    @EntityGraph(attributePaths = "customer")
    @Query("select c from SupportConversation c where (:status is null or c.status = :status) order by c.updatedAt desc, c.id desc")
    List<SupportConversation> inbox(@Param("status") SupportConversation.Status status, Pageable pageable);

    @EntityGraph(attributePaths = "customer")
    @Query("select c from SupportConversation c where c.id = :id")
    Optional<SupportConversation> withCustomer(@Param("id") Long id);
}

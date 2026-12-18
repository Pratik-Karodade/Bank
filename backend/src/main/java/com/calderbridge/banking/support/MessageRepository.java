package com.calderbridge.banking.support;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<SupportMessage, Long> {
    List<SupportMessage> findByConversationIdAndIdGreaterThanOrderById(Long conversationId, Long after, Pageable pageable);

    Optional<SupportMessage> findFirstByConversationIdOrderByIdDesc(Long conversationId);
}

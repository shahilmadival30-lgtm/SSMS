package com.ssms.repository;

import com.ssms.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
    List<Message> findBySenderIdOrderByCreatedAtDesc(Long senderId);
    long countByRecipientIdAndReadFalse(Long recipientId);
}

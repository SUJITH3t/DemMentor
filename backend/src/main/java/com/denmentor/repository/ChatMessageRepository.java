package com.denmentor.repository;

import com.denmentor.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findAllByConversation_IdOrderByCreatedAtAsc(UUID conversationId);
}


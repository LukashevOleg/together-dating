package com.together.dating.repository;

import com.together.dating.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** История чата — последние N сообщений (от старых к новым) */
    @Query("""
        SELECT m FROM ChatMessage m
        WHERE m.dateEventId = :eventId
        ORDER BY m.createdAt ASC
        """)
    List<ChatMessage> findByDateEventId(@Param("eventId") Long eventId);

    /** Постраничная загрузка (для infinite scroll вверх) */
    @Query("""
        SELECT m FROM ChatMessage m
        WHERE m.dateEventId = :eventId
        ORDER BY m.createdAt DESC
        """)
    List<ChatMessage> findByDateEventIdPaged(@Param("eventId") Long eventId, Pageable pageable);

    /** Кол-во непрочитанных для конкретного пользователя */
    @Query("""
        SELECT COUNT(m) FROM ChatMessage m
        WHERE m.dateEventId = :eventId
          AND m.senderId <> :userId
          AND m.isRead = false
        """)
    long countUnread(@Param("eventId") Long eventId, @Param("userId") Long userId);

    /** Пометить все сообщения в чате как прочитанные (кроме своих) */
    @Modifying
    @Query("""
        UPDATE ChatMessage m SET m.isRead = true
        WHERE m.dateEventId = :eventId
          AND m.senderId <> :userId
          AND m.isRead = false
        """)
    void markAllRead(@Param("eventId") Long eventId, @Param("userId") Long userId);

    /** Суммарные непрочитанные по всем чатам пользователя */
    @Query("""
        SELECT COUNT(m) FROM ChatMessage m
        WHERE m.dateEventId IN :eventIds
          AND m.senderId <> :userId
          AND m.isRead = false
        """)
    long countUnreadForEvents(@Param("eventIds") List<Long> eventIds,
                              @Param("userId") Long userId);
}
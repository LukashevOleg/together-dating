package com.together.dating.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Сообщение в чате свидания.
 * Каждый DateEvent имеет свой чат — chatRoomId = dateEventId.
 */
@Entity
@Table(name = "chat_messages",
        indexes = @Index(name = "idx_chat_event_id", columnList = "dateEventId"))
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Ссылка на свидание (= ID чат-комнаты) */
    @Column(nullable = false)
    private Long dateEventId;

    /** Кто отправил */
    @Column(nullable = false)
    private Long senderId;

    @Column(nullable = false, length = 4000)
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MessageType type;

    /** true = партнёр прочитал сообщение */
    @Column(nullable = false)
    private Boolean isRead;

    @Column
    @Builder.Default
    private Boolean edited = false;

    @CreationTimestamp
    private LocalDateTime createdAt;

    public enum MessageType {
        TEXT,   // обычный текст
        SYSTEM  // системное: «Анастасия приняла приглашение» и т.п.
    }
}
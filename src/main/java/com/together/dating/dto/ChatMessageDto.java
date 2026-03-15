package com.together.dating.dto;

import com.together.dating.entity.ChatMessage.MessageType;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

public class ChatMessageDto {

    // ── Входящее сообщение через WebSocket ───────────────────────────────

    @Data
    public static class SendRequest {
        @NotBlank
        @Size(max = 4000)
        private String content;

        // senderId подставляется на сервере из X-User-Id / STOMP principal
    }

    // ── Исходящее сообщение (в топик и в REST-историю) ───────────────────

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Response {
        private Long        id;
        private Long        dateEventId;
        private Long        senderId;
        private String      content;
        private MessageType type;
        private Boolean     isRead;
        private Boolean     edited;
        private LocalDateTime createdAt;
    }

    // ── Запрос редактирования ──────────────────────────────────────────────

    @Data
    public static class EditRequest {
        @NotBlank @Size(max = 4000)
        private String content;
    }

    // ── Системное событие (статус изменился) ─────────────────────────────

    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class SystemEvent {
        private Long        dateEventId;
        private String      text;      // «Анастасия приняла приглашение ❤️»
        private String      eventType; // ACCEPTED | DECLINED | CANCELLED | UPDATED
        private LocalDateTime createdAt;
    }
}
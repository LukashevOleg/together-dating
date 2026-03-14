package com.together.dating.controllers;

import com.together.dating.config.WebSocketAuthInterceptor;
import com.together.dating.dto.ChatMessageDto.*;
import com.together.dating.services.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.*;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

/**
 * WebSocket / STOMP контроллер чата.
 *
 * Клиент отправляет:
 *   SEND destination:/app/chat/{eventId}/send
 *   body: { "content": "Привет!" }
 *
 * Сервер рассылает всем подписчикам /topic/chat/{eventId}:
 *   { id, dateEventId, senderId, content, type, isRead, createdAt }
 *
 * Подписка клиента:
 *   SUBSCRIBE destination:/topic/chat/{eventId}
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatWsController {

    private final ChatService chatService;

    /**
     * Принять текстовое сообщение от клиента и разослать всем в топик.
     * userId берётся из WS-сессии (записан при CONNECT через X-User-Id).
     */
    @MessageMapping("/chat/{eventId}/send")
    public void sendMessage(
            @DestinationVariable Long eventId,
            @Payload SendRequest request,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        Long userId = (Long) headerAccessor.getSessionAttributes()
                .get(WebSocketAuthInterceptor.USER_ID_SESSION_KEY);

        if (userId == null) {
            log.warn("Unauthenticated WS message for event {}", eventId);
            return;
        }

        log.debug("WS message: eventId={}, userId={}, content={}",
                eventId, userId, request.getContent());

        // chatService сохраняет в БД и рассылает через SimpMessagingTemplate
        chatService.sendMessage(userId, eventId, request.getContent());
    }

    /**
     * Клиент сообщает что открыл чат — помечаем все входящие прочитанными.
     * SEND destination:/app/chat/{eventId}/read
     */
    @MessageMapping("/chat/{eventId}/read")
    public void markRead(
            @DestinationVariable Long eventId,
            SimpMessageHeaderAccessor headerAccessor
    ) {
        Long userId = (Long) headerAccessor.getSessionAttributes()
                .get(WebSocketAuthInterceptor.USER_ID_SESSION_KEY);
        if (userId != null) chatService.markRead(userId, eventId);
    }
}
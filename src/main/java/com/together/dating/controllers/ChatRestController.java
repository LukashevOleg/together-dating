package com.together.dating.controllers;

import com.together.dating.dto.ChatMessageDto.*;
import com.together.dating.services.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST-эндпоинты чата.
 * WebSocket используется для real-time, REST — для загрузки истории при открытии чата.
 */
@RestController
@RequestMapping("/api/dates/{eventId}/chat")
@RequiredArgsConstructor
public class ChatRestController {

    private final ChatService chatService;

    /**
     * GET /api/dates/{eventId}/chat/messages
     * Полная история сообщений (от старых к новым).
     */
    @GetMapping("/messages")
    public ResponseEntity<List<Response>> getHistory(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long eventId
    ) {
        return ResponseEntity.ok(chatService.getHistory(userId, eventId));
    }

    /**
     * PATCH /api/dates/{eventId}/chat/messages/{messageId}
     * Редактировать своё сообщение. Обновление рассылается через WS всем участникам.
     */
    @PatchMapping("/messages/{messageId}")
    public ResponseEntity<Response> editMessage(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long eventId,
            @PathVariable Long messageId,
            @RequestBody EditRequest req) {
        return ResponseEntity.ok(chatService.editMessage(userId, messageId, req.getContent()));
    }


    /**
     * GET /api/dates/{eventId}/chat/messages?page=0&size=30
     * Постраничная загрузка — для infinite scroll (загрузка старых сообщений).
     */
    @GetMapping("/messages/paged")
    public ResponseEntity<List<Response>> getHistoryPaged(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        return ResponseEntity.ok(chatService.getHistoryPaged(userId, eventId, page, size));
    }

    /**
     * POST /api/dates/{eventId}/chat/read
     * Пометить все входящие сообщения прочитанными (альтернатива WS /read).
     */
    @PostMapping("/read")
    public ResponseEntity<Void> markRead(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long eventId
    ) {
        chatService.markRead(userId, eventId);
        return ResponseEntity.noContent().build();
    }

    /**
     * GET /api/dates/{eventId}/chat/unread
     * Кол-во непрочитанных сообщений в чате.
     */
    @GetMapping("/unread")
    public ResponseEntity<Map<String, Long>> countUnread(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long eventId
    ) {
        return ResponseEntity.ok(Map.of("count", chatService.countUnread(userId, eventId)));
    }
}
package com.together.dating.services;

import com.together.dating.dto.ChatMessageDto.*;
import com.together.dating.entity.ChatMessage;
import com.together.dating.entity.ChatMessage.MessageType;
import com.together.dating.entity.DateEvent;
import com.together.dating.exceptions.DatingException.*;
import com.together.dating.repository.ChatMessageRepository;
import com.together.dating.repository.DateEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository  messageRepo;
    private final DateEventRepository    eventRepo;
    private final SimpMessagingTemplate  broker; // отправляет в STOMP-топики

    /**
     * Маршрут топика для конкретного свидания.
     * Клиент подписывается на /topic/chat/{eventId}
     */
    private String topic(Long eventId) {
        return "/topic/chat/" + eventId;
    }

    // ── Отправить текстовое сообщение ─────────────────────────────────────

    @Transactional
    public Response sendMessage(Long senderId, Long eventId, String content) {
        // Проверяем что пользователь является участником свидания
        DateEvent event = getEventAndCheckAccess(senderId, eventId);

        ChatMessage msg = ChatMessage.builder()
                .dateEventId(eventId)
                .senderId(senderId)
                .content(content)
                .type(MessageType.TEXT)
                .isRead(false)
                .build();

        Response response = toResponse(messageRepo.save(msg));

        // Рассылаем через WebSocket всем подписчикам топика
        broker.convertAndSend(topic(eventId), response);
        log.debug("Message sent to {}: userId={}", topic(eventId), senderId);

        return response;
    }

    // ── Системное сообщение при смене статуса DateEvent ───────────────────

    @Transactional
    public void sendSystemMessage(Long eventId, String text, String eventType) {
        ChatMessage msg = ChatMessage.builder()
                .dateEventId(eventId)
                .senderId(0L) // 0 = система
                .content(text)
                .type(MessageType.SYSTEM)
                .isRead(false)
                .build();

        messageRepo.save(msg);

        // Отправляем в топик
        SystemEvent systemEvent = SystemEvent.builder()
                .dateEventId(eventId)
                .text(text)
                .eventType(eventType)
                .createdAt(msg.getCreatedAt())
                .build();

        broker.convertAndSend(topic(eventId), systemEvent);
        log.debug("System event [{}] sent to {}", eventType, topic(eventId));
    }

    // ── Загрузить историю чата ────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getHistory(Long userId, Long eventId) {
        getEventAndCheckAccess(userId, eventId);
        return messageRepo.findByDateEventId(eventId)
                .stream().map(this::toResponse).toList();
    }

    /**
     * Постраничная загрузка — для infinite scroll вверх.
     * page=0 → самые свежие; page=1 → старше и т.д.
     */
    @Transactional(readOnly = true)
    public List<Response> getHistoryPaged(Long userId, Long eventId, int page, int size) {
        getEventAndCheckAccess(userId, eventId);
        var pageable = PageRequest.of(page, size);
        return messageRepo.findByDateEventIdPaged(eventId, pageable)
                .stream()
                .map(this::toResponse)
                .toList()
                .reversed(); // вернуть в хронологическом порядке
    }

    // ── Пометить прочитанными ─────────────────────────────────────────────

    @Transactional
    public void markRead(Long userId, Long eventId) {
        getEventAndCheckAccess(userId, eventId);
        messageRepo.markAllRead(eventId, userId);
    }

    // ── Кол-во непрочитанных ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public long countUnread(Long userId, Long eventId) {
        getEventAndCheckAccess(userId, eventId);
        return messageRepo.countUnread(eventId, userId);
    }

    /** Редактировать своё сообщение — сохраняем в БД и рассылаем через WS */
    public Response editMessage(Long userId, Long messageId) {
        // Найдём сообщение
        ChatMessage msg = messageRepo.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found: " + messageId));
        // Проверим доступ к чату
        getEventAndCheckAccess(userId, msg.getDateEventId());
        // Только автор может редактировать
        if (!msg.getSenderId().equals(userId)) {
            throw new AccessDeniedException();
        }
        return toResponse(msg); // возвращаем для получения dateEventId
    }

    public Response editMessage(Long userId, Long messageId, String newContent) {
        ChatMessage msg = messageRepo.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found: " + messageId));
        getEventAndCheckAccess(userId, msg.getDateEventId());
        if (!msg.getSenderId().equals(userId)) {
            throw new AccessDeniedException();
        }
        msg.setContent(newContent);
        msg.setEdited(true);
        Response response = toResponse(messageRepo.save(msg));
        // Рассылаем обновлённое сообщение всем в топик
        broker.convertAndSend(topic(msg.getDateEventId()), response);
        return response;
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private DateEvent getEventAndCheckAccess(Long userId, Long eventId) {
        DateEvent event = eventRepo.findById(eventId)
                .orElseThrow(() -> new DateEventNotFoundException(eventId));
        if (!event.getInviterId().equals(userId) && !event.getReceiverId().equals(userId)) {
            throw new AccessDeniedException();
        }
        return event;
    }

    private Response toResponse(ChatMessage m) {
        return Response.builder()
                .id(m.getId())
                .dateEventId(m.getDateEventId())
                .senderId(m.getSenderId())
                .content(m.getContent())
                .type(m.getType())
                .isRead(m.getIsRead())
                .edited(m.getEdited() != null && m.getEdited())
                .createdAt(m.getCreatedAt())
                .build();
    }
}
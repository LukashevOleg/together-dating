package com.together.dating.services;

import com.together.dating.dto.DateEventDto.*;
import com.together.dating.entity.DateEvent;
import com.together.dating.entity.DateEvent.Status;
import com.together.dating.exceptions.DatingException.*;
import com.together.dating.repository.DateEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DateEventService {

    private final DateEventRepository      repo;
    private final SimpMessagingTemplate broker;

    private final ChatService chatService;

    // ── Создать ───────────────────────────────────────────────────────────

    @Transactional
    public Response create(Long inviterId, Long partnerId, CreateRequest req) {
        if (inviterId.equals(partnerId)) throw new SelfInviteException();

        DateEvent event = DateEvent.builder()
                .inviterId(inviterId)
                .receiverId(partnerId)
                .ideaId(req.getIdeaId())
                .ideaTitle(req.getIdeaTitle())
                .ideaCategory(req.getIdeaCategory())
                .scheduledDate(req.getScheduledDate())
                .scheduledTime(req.getScheduledTime())
                .isSurprise(Boolean.TRUE.equals(req.getIsSurprise()))
                .hint(req.getHint())
                .source(req.getSource())
                .status(Status.PENDING)
                .build();

        DateEvent saved = repo.save(event);

        // Системное сообщение — чат открыт
        chatService.sendSystemMessage(saved.getId(),
                "💌 Приглашение на свидание отправлено", "CREATED");

        // Уведомление получателю по персональному каналу — новый чат появится сразу
        Response response = toResponse(saved);
        broker.convertAndSend("/topic/user/" + partnerId, response);

        return response;
    }

    // ── Принять ───────────────────────────────────────────────────────────

    @Transactional
    public Response accept(Long userId, Long eventId) {
        DateEvent event = getAndCheckReceiver(userId, eventId);
        System.out.println(event);
        requireStatus(event, Status.PENDING);
        event.setStatus(Status.ACCEPTED);
        DateEvent saved = repo.save(event);

        chatService.sendSystemMessage(eventId,
                "✅ Приглашение принято — до встречи!", "ACCEPTED");

        return toResponse(saved);
    }

    // ── Отклонить ─────────────────────────────────────────────────────────

    @Transactional
    public Response decline(Long userId, Long eventId) {
        DateEvent event = getAndCheckReceiver(userId, eventId);
        requireStatus(event, Status.PENDING);
        event.setStatus(Status.DECLINED);
        DateEvent saved = repo.save(event);

        chatService.sendSystemMessage(eventId,
                "❌ Приглашение отклонено", "DECLINED");

        // Уведомляем отправителя — приглашение отклонено
        Response response = toResponse(saved);
        broker.convertAndSend("/topic/user/" + event.getInviterId(), response);
        return response;
    }

    // ── Редактировать ─────────────────────────────────────────────────────

    @Transactional
    public Response update(Long userId, Long eventId, UpdateRequest req) {
        DateEvent event = getAndCheckInviter(userId, eventId);
        requireStatus(event, Status.PENDING);

        event.setScheduledDate(req.getScheduledDate());
        event.setScheduledTime(req.getScheduledTime());
        if (req.getHint() != null) event.setHint(req.getHint());

        DateEvent saved = repo.save(event);

        chatService.sendSystemMessage(eventId,
                "✏️ Дата или время свидания изменены", "UPDATED");

        return toResponse(saved);
    }

    // ── Отменить ──────────────────────────────────────────────────────────

    @Transactional
    public Response cancel(Long userId, Long eventId) {
        DateEvent event = getAndCheckInviter(userId, eventId);
        if (event.getStatus() == Status.COMPLETED || event.getStatus() == Status.CANCELLED) {
            throw new InvalidStatusTransitionException(event.getStatus().name(), "CANCELLED");
        }
        event.setStatus(Status.CANCELLED);
        DateEvent saved = repo.save(event);

        chatService.sendSystemMessage(eventId,
                "🚫 Свидание отменено", "CANCELLED");

        // Уведомляем получателя — свидание отменено
        Response response = toResponse(saved);
        broker.convertAndSend("/topic/user/" + event.getReceiverId(), response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<Response> getAllChatsChat(Long userId) {
        return repo.findAllForUser(userId)
                .stream().map(this::toResponse).toList();
    }

    // ── Будущие свидания ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getUpcoming(Long userId) {
        return repo.findUpcoming(userId, LocalDate.now())
                .stream().map(this::toResponse).toList();
    }

    // ── История ───────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getHistory(Long userId) {
        return repo.findHistory(userId, LocalDate.now())
                .stream().map(this::toResponse).toList();
    }

    // ── Входящие PENDING ──────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getPending(Long userId) {
        return repo.findByReceiverIdAndStatusOrderByCreatedAtDesc(userId, Status.PENDING)
                .stream().map(this::toResponse).toList();
    }

    // ── Исходящие PENDING ─────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getSent(Long userId) {
        return repo.findByInviterIdAndStatusOrderByCreatedAtDesc(userId, Status.PENDING)
                .stream().map(this::toResponse).toList();
    }

    // ── По ID ─────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Response getById(Long userId, Long eventId) {
        DateEvent event = repo.findById(eventId)
                .orElseThrow(() -> new DateEventNotFoundException(eventId));
        if (!event.getInviterId().equals(userId) && !event.getReceiverId().equals(userId)) {
            throw new AccessDeniedException();
        }
        return toResponse(event);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private DateEvent getAndCheckReceiver(Long userId, Long eventId) {
        DateEvent event = repo.findById(eventId)
                .orElseThrow(() -> new DateEventNotFoundException(eventId));
        if (!event.getReceiverId().equals(userId)) throw new AccessDeniedException();
        return event;
    }

    private DateEvent getAndCheckInviter(Long userId, Long eventId) {
        DateEvent event = repo.findById(eventId)
                .orElseThrow(() -> new DateEventNotFoundException(eventId));
        if (!event.getInviterId().equals(userId)) throw new AccessDeniedException();
        return event;
    }

    private void requireStatus(DateEvent event, Status expected) {
        if (event.getStatus() != expected) {
            throw new InvalidStatusTransitionException(event.getStatus().name(), "operation");
        }
    }

    public Response toResponse(DateEvent e) {
        return Response.builder()
                .id(e.getId())
                .inviterId(e.getInviterId())
                .receiverId(e.getReceiverId())
                .ideaId(e.getIdeaId())
                .ideaTitle(e.getIdeaTitle())
                .ideaCategory(e.getIdeaCategory())
                .scheduledDate(e.getScheduledDate())
                .scheduledTime(e.getScheduledTime())
                .isSurprise(e.getIsSurprise())
                .hint(e.getHint())
                .source(e.getSource())
                .status(e.getStatus())
                .createdAt(e.getCreatedAt())
                .updatedAt(e.getUpdatedAt())
                .build();
    }
}
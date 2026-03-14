package com.together.dating.services;

import com.together.dating.dto.DateEventDto.*;
import com.together.dating.entity.DateEvent;
import com.together.dating.entity.DateEvent.Status;
import com.together.dating.exceptions.DatingException.*;
import com.together.dating.repository.DateEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DateEventService {

    private final DateEventRepository repo;

    // ── 1. Создать приглашение ────────────────────────────────────────────

    @Transactional
    public Response create(Long inviterId, Long partnerId, CreateRequest req) {
        if (inviterId.equals(partnerId)) throw new SelfInviteException();

        DateEvent inv = DateEvent.builder()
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

        return toResponse(repo.save(inv));
    }

    // ── 2a. Принять приглашение ───────────────────────────────────────────

    @Transactional
    public Response accept(Long userId, Long invitationId) {
        DateEvent inv = getAndCheckReceiver(userId, invitationId);
        requireStatus(inv, Status.PENDING);
        inv.setStatus(Status.ACCEPTED);
        return toResponse(repo.save(inv));
    }

    // ── 2b. Отклонить приглашение ─────────────────────────────────────────

    @Transactional
    public Response decline(Long userId, Long invitationId) {
        DateEvent inv = getAndCheckReceiver(userId, invitationId);
        requireStatus(inv, Status.PENDING);
        inv.setStatus(Status.DECLINED);
        return toResponse(repo.save(inv));
    }

    // ── 3. Редактировать приглашение (только инициатор, только PENDING) ───

    @Transactional
    public Response update(Long userId, Long invitationId, UpdateRequest req) {
        DateEvent inv = getAndCheckInviter(userId, invitationId);
        requireStatus(inv, Status.PENDING);

        inv.setScheduledDate(req.getScheduledDate());
        inv.setScheduledTime(req.getScheduledTime());
        if (req.getHint() != null) inv.setHint(req.getHint());

        return toResponse(repo.save(inv));
    }

    // ── 4. Отменить приглашение (инициатор) ──────────────────────────────

    @Transactional
    public Response cancel(Long userId, Long invitationId) {
        DateEvent inv = getAndCheckInviter(userId, invitationId);
        if (inv.getStatus() == Status.COMPLETED || inv.getStatus() == Status.CANCELLED) {
            throw new InvalidStatusTransitionException(inv.getStatus().name(), "CANCELLED");
        }
        inv.setStatus(Status.CANCELLED);
        return toResponse(repo.save(inv));
    }

    // ── 5. Будущие свидания ───────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getUpcoming(Long userId) {
        return repo.findUpcoming(userId, LocalDate.now())
                .stream().map(this::toResponse).toList();
    }

    // ── 6. История прошедших свиданий ─────────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getHistory(Long userId) {
        return repo.findHistory(userId, LocalDate.now())
                .stream().map(this::toResponse).toList();
    }

    // ── 7. Входящие ожидающие приглашения ─────────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getPending(Long userId) {
        return repo.findByReceiverIdAndStatusOrderByCreatedAtDesc(userId, Status.PENDING)
                .stream().map(this::toResponse).toList();
    }

    // ── 8. Исходящие ожидающие приглашения ───────────────────────────────

    @Transactional(readOnly = true)
    public List<Response> getSent(Long userId) {
        return repo.findByInviterIdAndStatusOrderByCreatedAtDesc(userId, Status.PENDING)
                .stream().map(this::toResponse).toList();
    }

    // ── 9. Одно приглашение ───────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Response getById(Long userId, Long invitationId) {
        DateEvent inv = repo.findById(invitationId)
                .orElseThrow(() -> new DateEventNotFoundException(invitationId));
        if (!inv.getInviterId().equals(userId) && !inv.getReceiverId().equals(userId)) {
            throw new AccessDeniedException();
        }
        return toResponse(inv);
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private DateEvent getAndCheckReceiver(Long userId, Long invitationId) {
        DateEvent inv = repo.findById(invitationId)
                .orElseThrow(() -> new DateEventNotFoundException(invitationId));
        if (!inv.getReceiverId().equals(userId)) throw new AccessDeniedException();
        return inv;
    }

    private DateEvent getAndCheckInviter(Long userId, Long invitationId) {
        DateEvent inv = repo.findById(invitationId)
                .orElseThrow(() -> new DateEventNotFoundException(invitationId));
        if (!inv.getInviterId().equals(userId)) throw new AccessDeniedException();
        return inv;
    }

    private void requireStatus(DateEvent inv, Status expected) {
        if (inv.getStatus() != expected) {
            throw new InvalidStatusTransitionException(inv.getStatus().name(), "operation");
        }
    }

    private Response toResponse(DateEvent inv) {
        return Response.builder()
                .id(inv.getId())
                .inviterId(inv.getInviterId())
                .receiverId(inv.getReceiverId())
                .ideaId(inv.getIdeaId())
                .ideaTitle(inv.getIdeaTitle())
                .ideaCategory(inv.getIdeaCategory())
                .scheduledDate(inv.getScheduledDate())
                .scheduledTime(inv.getScheduledTime())
                .isSurprise(inv.getIsSurprise())
                .hint(inv.getHint())
                .source(inv.getSource())
                .status(inv.getStatus())
                .createdAt(inv.getCreatedAt())
                .updatedAt(inv.getUpdatedAt())
                .build();
    }
}
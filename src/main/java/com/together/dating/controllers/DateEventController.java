package com.together.dating.controllers;

import com.together.dating.dto.DateEventDto.*;
import com.together.dating.services.DateEventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Все эндпоинты требуют авторизации.
 * X-User-Id и X-Partner-Id прокидываются Gateway после валидации JWT.
 *
 * X-Partner-Id — Gateway получает его из profiler при создании приглашения.
 * Пока в Gateway его нет — передаём через заголовок с фронта как X-Partner-Id
 */
@RestController
@RequestMapping("/api/dates")
@RequiredArgsConstructor
public class DateEventController {

    private final DateEventService service;

    // ── Создать приглашение ───────────────────────────────────────────────

    /**
     * POST /api/dates/invitations
     * Body: CreateRequest
     * Заголовок X-Partner-Id — ID партнёра (из profiler, пробрасывается с фронта пока)
     */
    @PostMapping("/invitations")
    public ResponseEntity<Response> create(
            @RequestHeader("X-User-Id")    Long userId,
            @RequestHeader("X-Partner-Id") Long partnerId,
            @Valid @RequestBody CreateRequest req
    ) {
        Response response = service.create(userId, partnerId, req);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ── Принять ───────────────────────────────────────────────────────────

    @PostMapping("/invitations/{id}/accept")
    public ResponseEntity<Response> accept(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.accept(userId, id));
    }

    // ── Отклонить ─────────────────────────────────────────────────────────

    @PostMapping("/invitations/{id}/decline")
    public ResponseEntity<Response> decline(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @RequestBody(required = false) DeclineRequest req
    ) {
        return ResponseEntity.ok(service.decline(userId, id));
    }

    // ── Редактировать (только инициатор, только PENDING) ─────────────────

    @PutMapping("/invitations/{id}")
    public ResponseEntity<Response> update(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRequest req
    ) {
        return ResponseEntity.ok(service.update(userId, id, req));
    }

    // ── Отменить ──────────────────────────────────────────────────────────

    @DeleteMapping("/invitations/{id}")
    public ResponseEntity<Response> cancel(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.cancel(userId, id));
    }

    // ── Одно приглашение ──────────────────────────────────────────────────

    @GetMapping("/invitations/{id}")
    public ResponseEntity<Response> getById(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(service.getById(userId, id));
    }

    // ── Чат-лист: PENDING + ACCEPTED (для страницы чатов) ────────────────

    @GetMapping("/chats")
    public ResponseEntity<List<Response>> getChats(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getActiveForChat(userId));
    }

    // ── Будущие свидания (ACCEPTED, дата >= сегодня) ─────────────────────

    @GetMapping("/upcoming")
    public ResponseEntity<List<Response>> upcoming(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getUpcoming(userId));
    }

    // ── История (прошедшие / завершённые) ─────────────────────────────────

    @GetMapping("/history")
    public ResponseEntity<List<Response>> history(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getHistory(userId));
    }

    // ── Входящие ожидающие приглашения ────────────────────────────────────

    @GetMapping("/invitations/pending")
    public ResponseEntity<List<Response>> pending(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getPending(userId));
    }

    // ── Исходящие ожидающие приглашения ───────────────────────────────────

    @GetMapping("/invitations/sent")
    public ResponseEntity<List<Response>> sent(
            @RequestHeader("X-User-Id") Long userId
    ) {
        return ResponseEntity.ok(service.getSent(userId));
    }
}
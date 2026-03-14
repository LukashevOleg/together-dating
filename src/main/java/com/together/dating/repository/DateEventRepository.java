package com.together.dating.repository;

import com.together.dating.entity.DateEvent;
import com.together.dating.entity.DateEvent.Status;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface DateEventRepository extends JpaRepository<DateEvent, Long> {

    // ── Входящие ожидающие приглашения ────────────────────────────────────

    List<DateEvent> findByReceiverIdAndStatusOrderByCreatedAtDesc(Long receiverId, Status status);

    // ── Исходящие ожидающие приглашения ───────────────────────────────────

    List<DateEvent> findByInviterIdAndStatusOrderByCreatedAtDesc(Long inviterId, Status status);

    // ── Все активные события для чат-листа (PENDING + ACCEPTED будущие) ────

    @Query("""
        SELECT d FROM DateEvent d
        WHERE (d.inviterId = :userId OR d.receiverId = :userId)
          AND d.status IN ('PENDING', 'ACCEPTED')
        ORDER BY d.updatedAt DESC
        """)
    List<DateEvent> findActiveForChat(@Param("userId") Long userId);

    // ── Будущие свидания (ACCEPTED, дата >= сегодня) ─────────────────────

    @Query("""
        SELECT d FROM DateEvent d
        WHERE (d.inviterId = :userId OR d.receiverId = :userId)
          AND d.status = 'ACCEPTED'
          AND d.scheduledDate >= :today
        ORDER BY d.scheduledDate ASC, d.scheduledTime ASC NULLS LAST
        """)
    List<DateEvent> findUpcoming(@Param("userId") Long userId,
                                 @Param("today") LocalDate today);

    // ── История (COMPLETED или ACCEPTED с прошедшей датой) ───────────────

    @Query("""
        SELECT d FROM DateEvent d
        WHERE (d.inviterId = :userId OR d.receiverId = :userId)
          AND (d.status = 'COMPLETED'
               OR (d.status = 'ACCEPTED' AND d.scheduledDate < :today))
        ORDER BY d.scheduledDate DESC
        """)
    List<DateEvent> findHistory(@Param("userId") Long userId,
                                @Param("today") LocalDate today);

    // ── Все приглашения пользователя (для фронт-проверок) ─────────────────

    @Query("""
        SELECT d FROM DateEvent d
        WHERE d.inviterId = :userId OR d.receiverId = :userId
        ORDER BY d.createdAt DESC
        """)
    List<DateEvent> findAllForUser(@Param("userId") Long userId);
}
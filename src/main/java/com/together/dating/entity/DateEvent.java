package com.together.dating.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

/**
 * Свидание
 */
@Entity
@Table(name = "date_event")
@Getter @Setter @Builder @ToString
@NoArgsConstructor @AllArgsConstructor
public class DateEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long inviterId;

    /** Пользователь, которому адресовано приглашение (партнёр) */
    @Column(nullable = false)
    private Long receiverId;

    /** ID идеи из idea-hub */
    @Column(nullable = false)
    private Long ideaId;

    /**
     * Снимок названия идеи на момент создания — чтобы история не ломалась
     * если идея будет удалена из idea-hub
     */
    @Column(nullable = false, length = 300)
    private String ideaTitle;

    /** Снимок эмодзи/категории идеи */
    @Column(length = 50)
    private String ideaCategory;

    /** Дата свидания */
    @Column(nullable = false)
    private LocalDate scheduledDate;

    /** Время свидания (null = свидание спонтанное, без конкретного времени) */
    private LocalTime scheduledTime;

    /** true = партнёр не знает место до встречи */
    @Column(nullable = false)
    private Boolean isSurprise;

    /** Подсказка для сюрприза (что надеть, что взять) */
    @Column(length = 1000)
    private String hint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Source source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;

    // ── Enums ──────────────────────────────────────────────────────────────

    public enum Status {
        PENDING,
        ACCEPTED,
        DECLINED,
        CANCELLED,
        COMPLETED
    }

    public enum Source {
        SPONTANEOUS,
        PLANNED
    }
}
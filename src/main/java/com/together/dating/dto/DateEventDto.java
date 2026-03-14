package com.together.dating.dto;

import com.together.dating.entity.DateEvent.Source;
import com.together.dating.entity.DateEvent.Status;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;

public class DateEventDto {

    // ── CREATE ────────────────────────────────────────────────────────────
    @Data
    public static class CreateRequest {

        @NotNull(message = "ideaId is required")
        private Long ideaId;

        /** Название идеи — снимается на фронте при открытии карточки */
        @NotBlank(message = "ideaTitle is required")
        @Size(max = 300)
        private String ideaTitle;

        /** Категория идеи (ROMANTIC, FOOD, ...) — для отображения в истории */
        @Size(max = 50)
        private String ideaCategory;

        @NotNull(message = "scheduledDate is required")
        @FutureOrPresent(message = "scheduledDate must not be in the past")
        private LocalDate scheduledDate;

        /** Может быть null для спонтанного свидания */
        private LocalTime scheduledTime;

        @NotNull
        private Boolean isSurprise;

        @Size(max = 1000)
        private String hint;

        @NotNull(message = "source is required")
        private Source source;
    }

    // ── UPDATE ────────────────────────────────────────────────────────────
    @Data
    public static class UpdateRequest {

        @NotNull(message = "scheduledDate is required")
        @FutureOrPresent(message = "scheduledDate must not be in the past")
        private LocalDate scheduledDate;

        private LocalTime scheduledTime;

        @Size(max = 1000)
        private String hint;
    }

    // ── RESPONSE ──────────────────────────────────────────────────────────
    @Data @Builder @NoArgsConstructor @AllArgsConstructor
    public static class Response {
        private Long     id;
        private Long     inviterId;
        private Long     receiverId;
        private Long     ideaId;
        private String   ideaTitle;
        private String   ideaCategory;
        private LocalDate scheduledDate;
        private LocalTime scheduledTime;
        private Boolean  isSurprise;
        private String   hint;
        private Source   source;
        private Status   status;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    // ── RESPOND TO INVITE ─────────────────────────────────────────────────
    /** Тело при отклонении — опциональная причина */
    @Data
    public static class DeclineRequest {
        @Size(max = 500)
        private String reason;
    }
}
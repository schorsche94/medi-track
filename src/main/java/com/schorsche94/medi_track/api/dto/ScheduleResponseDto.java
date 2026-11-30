package com.schorsche94.medi_track.api.dto;

import com.schorsche94.medi_track.domain.enums.IntakeInstruction;
import com.schorsche94.medi_track.domain.enums.ScheduleStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ScheduleResponseDto(
        Long id,
        LocalDateTime createdDate,
        LocalDateTime updatedDate,
        Long medicationId,
        String medicationName,
        Long chatId,
        LocalDate startDate,
        Integer durationDays,
        LocalDate endDate,
        Integer frequencyPerDay,
        String scheduledTimes,
        Integer intervalDays,
        Integer pauseDays,
        IntakeInstruction intakeInstruction,
        String customInstruction,
        ScheduleStatus status
) {
}

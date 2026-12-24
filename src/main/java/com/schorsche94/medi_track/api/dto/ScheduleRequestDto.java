package com.schorsche94.medi_track.api.dto;

import com.schorsche94.medi_track.domain.enums.IntakeInstruction;
import com.schorsche94.medi_track.domain.enums.ScheduleStatus;

import java.time.LocalDate;

public record ScheduleRequestDto(
        Long medicationId,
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

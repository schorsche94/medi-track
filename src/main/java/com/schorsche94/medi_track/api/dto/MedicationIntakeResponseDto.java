package com.schorsche94.medi_track.api.dto;

import com.schorsche94.medi_track.domain.mongodb.enums.IntakeStatus;

import java.time.Instant;

public record MedicationIntakeResponseDto(
        String id,
        String userId,
        MedicationIntakeDetailsDto medication,
        String scheduledLocal,
        String timeZone,
        Instant scheduledAt,
        String dosage,
        IntakeStatus status,
        Instant statusUpdatedAt,
        String statusUpdatedAtLocal,
        Instant takenAt,
        Instant postponedTo,
        String skipReason
) {
}

package com.schorsche94.medi_track.api.dto;

import com.schorsche94.medi_track.domain.mongodb.enums.IntakeStatus;

public record MedicationIntakeStatusRequestDto(IntakeStatus status) {
}

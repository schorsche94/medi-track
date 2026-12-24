package com.schorsche94.medi_track.api.dto;

public record MedicationRequestDto(
        String name,
        String activeSubstance,
        String dosage,
        Long formId,
        Long categoryId,
        String description,
        String instructions
) {
}

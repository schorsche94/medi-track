package com.schorsche94.medi_track.api.dto;

import java.time.LocalDateTime;

public record MedicationResponseDto(
        String id,
        LocalDateTime createdDate,
        LocalDateTime updatedDate,
        String name,
        String activeSubstance,
        String dosage,
        Long formId,
        String formName,
        Long categoryId,
        String categoryName,
        String description,
        String instructions,
        Long addedBy
) {
}

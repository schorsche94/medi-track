package com.schorsche94.medi_track.api.dto;

import java.time.LocalDateTime;

public record UserResponseDto(
        Long chatId,
        String firstName,
        String lastName,
        String username,
        LocalDateTime registeredAt,
        LocalDateTime createdDate,
        LocalDateTime updatedDate
) {
}

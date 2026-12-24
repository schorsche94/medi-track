package com.schorsche94.medi_track.api.controller;

import com.schorsche94.medi_track.api.dto.MedicationIntakeResponseDto;
import com.schorsche94.medi_track.api.dto.MedicationIntakeStatusRequestDto;
import com.schorsche94.medi_track.api.mapper.MedicationIntakeApiMapper;
import com.schorsche94.medi_track.domain.mongodb.enums.IntakeStatus;
import com.schorsche94.medi_track.service.MedicationIntakeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/v1/medication-intakes")
@RequiredArgsConstructor
public class MedicationIntakeController {

    private final MedicationIntakeService intakeService;
    private final MedicationIntakeApiMapper intakeMapper;

    @GetMapping
    public List<MedicationIntakeResponseDto> getToday(@RequestParam Long chatId) {
        return intakeMapper.toResponseDtoList(intakeService.getIntakesForToday(chatId));
    }

    @PostMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateStatus(@RequestParam Long chatId,
                             @PathVariable String id,
                             @RequestBody MedicationIntakeStatusRequestDto request) {
        if (request == null || request.status() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        if (request.status() != IntakeStatus.TAKEN && request.status() != IntakeStatus.SKIPPED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Only TAKEN or SKIPPED status can be set");
        }
        if (!intakeService.setIntakeStatus(id, chatId, request.status())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Medication intake not found");
        }
    }
}

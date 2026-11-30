package com.schorsche94.medi_track.api.controller;

import com.schorsche94.medi_track.api.dto.ScheduleRequestDto;
import com.schorsche94.medi_track.api.dto.ScheduleResponseDto;
import com.schorsche94.medi_track.api.mapper.ScheduleApiMapper;
import com.schorsche94.medi_track.domain.model.Medication;
import com.schorsche94.medi_track.domain.model.Schedule;
import com.schorsche94.medi_track.service.MedicationService;
import com.schorsche94.medi_track.service.ScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/v1/schedules")
@RequiredArgsConstructor
public class ScheduleController {

    private final ScheduleService scheduleService;
    private final MedicationService medicationService;
    private final ScheduleApiMapper scheduleMapper;

    @GetMapping
    public List<ScheduleResponseDto> getAll(@RequestParam Long chatId) {
        return scheduleMapper.toResponseDtoList(scheduleService.getSchedules(chatId));
    }

    @GetMapping("/{id}")
    public ScheduleResponseDto get(@RequestParam Long chatId, @PathVariable String id) {
        Schedule schedule = scheduleService.getSchedule(id, chatId);
        if (schedule == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Schedule not found");
        }
        return scheduleMapper.toResponseDto(schedule);
    }

    @GetMapping("/medication/{medicationId}")
    public List<ScheduleResponseDto> getByMedication(@RequestParam Long chatId,
                                                     @PathVariable Long medicationId) {
        requireMedication(medicationId, chatId);
        return scheduleMapper.toResponseDtoList(
                scheduleService.getSchedulesByMedicationId(chatId, medicationId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleResponseDto create(@RequestParam Long chatId,
                                      @RequestBody ScheduleRequestDto request) {
        Schedule schedule = scheduleMapper.toModel(request);
        attachMedication(schedule, request.medicationId(), chatId);
        return scheduleMapper.toResponseDto(scheduleService.createSchedule(schedule, chatId));
    }

    @PutMapping("/{id}")
    public ScheduleResponseDto update(@RequestParam Long chatId,
                                      @PathVariable String id,
                                      @RequestBody ScheduleRequestDto request) {
        Schedule existing = scheduleService.getSchedule(id, chatId);
        if (existing == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Schedule not found");
        }

        Schedule schedule = scheduleMapper.toModel(request);
        schedule.setId(existing.getId());
        attachMedication(schedule, request.medicationId(), chatId);
        try {
            return scheduleMapper.toResponseDto(scheduleService.updateSchedule(schedule, chatId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestParam Long chatId, @PathVariable String id) {
        try {
            scheduleService.deleteSchedule(id, chatId);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to delete schedule", exception);
        }
    }

    private void attachMedication(Schedule schedule, Long medicationId, Long chatId) {
        if (medicationId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "medicationId is required");
        }
        Medication medication = requireMedication(medicationId, chatId);
        schedule.setMedicine(medication);
    }

    private Medication requireMedication(Long medicationId, Long chatId) {
        Medication medication = medicationService.getMedication(String.valueOf(medicationId), chatId);
        if (medication == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Medication not found for this user");
        }
        return medication;
    }
}

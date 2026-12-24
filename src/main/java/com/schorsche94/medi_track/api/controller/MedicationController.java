package com.schorsche94.medi_track.api.controller;

import com.schorsche94.medi_track.api.dto.LookupResponseDto;
import com.schorsche94.medi_track.api.dto.MedicationRequestDto;
import com.schorsche94.medi_track.api.dto.MedicationResponseDto;
import com.schorsche94.medi_track.api.mapper.MedicationApiMapper;
import com.schorsche94.medi_track.domain.model.Medication;
import com.schorsche94.medi_track.service.MedicationCategoryService;
import com.schorsche94.medi_track.service.MedicationFormService;
import com.schorsche94.medi_track.service.MedicationService;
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
@RequestMapping("/v1/medication")
@RequiredArgsConstructor
public class MedicationController {

    private final MedicationService medicationService;
    private final MedicationCategoryService categoryService;
    private final MedicationFormService formService;
    private final MedicationApiMapper medicationMapper;

    @GetMapping
    public List<MedicationResponseDto> getAll(@RequestParam Long chatId) {
        return medicationMapper.toResponseDtoList(medicationService.getMedications(chatId));
    }

    @GetMapping("/{id}")
    public MedicationResponseDto get(@RequestParam Long chatId, @PathVariable String id) {
        Medication medication = medicationService.getMedication(id, chatId);
        if (medication == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Medication not found");
        }
        return medicationMapper.toResponseDto(medication);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicationResponseDto create(@RequestParam Long chatId,
                                        @RequestBody MedicationRequestDto request) {
        Medication medication = medicationMapper.toModel(request);
        resolveReferences(medication);
        return medicationMapper.toResponseDto(medicationService.createMedication(medication, chatId));
    }

    @PutMapping("/{id}")
    public MedicationResponseDto update(@RequestParam Long chatId,
                                        @PathVariable String id,
                                        @RequestBody MedicationRequestDto request) {
        Medication medication = medicationMapper.toModel(request);
        medication.setId(id);
        resolveReferences(medication);
        try {
            return medicationMapper.toResponseDto(medicationService.updateMedication(medication, chatId));
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestParam Long chatId, @PathVariable String id) {
        try {
            medicationService.deleteMedication(id, chatId);
        } catch (Exception exception) {
            if ("Medication not found".equals(exception.getMessage())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage(), exception);
            }
            if ("You cannot delete this medication".equals(exception.getMessage())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, exception.getMessage(), exception);
            }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to delete medication", exception);
        }
    }

    @GetMapping("/categories")
    public List<LookupResponseDto> getCategories() {
        return categoryService.getCategories().stream()
                .map(category -> new LookupResponseDto(category.getId(), category.getCode(),
                        category.getName(), category.getDescription()))
                .toList();
    }

    @GetMapping("/forms")
    public List<LookupResponseDto> getForms() {
        return formService.getForms().stream()
                .map(form -> new LookupResponseDto(form.getId(), form.getCode(),
                        form.getName(), form.getDescription()))
                .toList();
    }

    private void resolveReferences(Medication medication) {
        if (medication.getForm() == null || medication.getForm().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "formId is required");
        }
        if (medication.getCategory() == null || medication.getCategory().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId is required");
        }
        var form = formService.getForm(medication.getForm().getId());
        if (form == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown formId");
        }
        var category = categoryService.getCategory(medication.getCategory().getId());
        if (category == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown categoryId");
        }
        medication.setForm(form);
        medication.setCategory(category);
    }
}

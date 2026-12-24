package com.schorsche94.medi_track.telegram_bot.client;

import com.schorsche94.medi_track.api.dto.LookupResponseDto;
import com.schorsche94.medi_track.api.dto.MedicationIntakeResponseDto;
import com.schorsche94.medi_track.api.dto.MedicationResponseDto;
import com.schorsche94.medi_track.api.dto.ScheduleResponseDto;
import com.schorsche94.medi_track.domain.model.Medication;
import com.schorsche94.medi_track.domain.model.MedicationCategory;
import com.schorsche94.medi_track.domain.model.MedicationForm;
import com.schorsche94.medi_track.domain.model.MedicationIntake;
import com.schorsche94.medi_track.domain.model.MedicationIntakeDetails;
import com.schorsche94.medi_track.domain.model.Schedule;
import org.springframework.stereotype.Component;

@Component
public class BotApiMapper {
    public Medication toMedication(MedicationResponseDto dto) {
        if (dto == null) return null;
        return Medication.builder()
                .id(dto.id()).createdDate(dto.createdDate()).updatedDate(dto.updatedDate())
                .name(dto.name()).activeSubstance(dto.activeSubstance()).dosage(dto.dosage())
                .form(MedicationForm.builder().id(dto.formId()).name(dto.formName()).build())
                .category(MedicationCategory.builder().id(dto.categoryId()).name(dto.categoryName()).build())
                .description(dto.description()).instructions(dto.instructions()).addedBy(dto.addedBy())
                .build();
    }

    public MedicationForm toForm(LookupResponseDto dto) {
        return MedicationForm.builder().id(dto.id()).code(dto.code()).name(dto.name()).description(dto.description()).build();
    }

    public MedicationCategory toCategory(LookupResponseDto dto) {
        return MedicationCategory.builder().id(dto.id()).code(dto.code()).name(dto.name()).description(dto.description()).build();
    }

    public Schedule toSchedule(ScheduleResponseDto dto) {
        return Schedule.builder()
                .id(dto.id())
                .medicine(Medication.builder()
                        .id(dto.medicationId() == null ? null : dto.medicationId().toString())
                        .name(dto.medicationName()).build())
                .startDate(dto.startDate()).durationDays(dto.durationDays()).endDate(dto.endDate())
                .frequencyPerDay(dto.frequencyPerDay()).scheduledTimes(dto.scheduledTimes())
                .intervalDays(dto.intervalDays()).pauseDays(dto.pauseDays())
                .intakeInstruction(dto.intakeInstruction()).customInstruction(dto.customInstruction())
                .status(dto.status()).build();
    }

    public MedicationIntake toIntake(MedicationIntakeResponseDto dto) {
        var source = dto.medication();
        var details = MedicationIntakeDetails.builder()
                .id(source.id()).createdDate(source.createdDate()).updatedDate(source.updatedDate())
                .name(source.name()).activeSubstance(source.activeSubstance()).dosage(source.dosage())
                .form(MedicationForm.builder().id(source.formId()).name(source.formName()).build())
                .category(MedicationCategory.builder().id(source.categoryId()).name(source.categoryName()).build())
                .description(source.description()).instructions(source.instructions()).addedBy(source.addedBy())
                .intakeInstruction(source.intakeInstruction()).customInstruction(source.customInstruction())
                .build();
        return MedicationIntake.builder()
                .id(dto.id()).userId(dto.userId()).medication(details)
                .scheduledLocal(dto.scheduledLocal()).timeZone(dto.timeZone()).scheduledAt(dto.scheduledAt())
                .dosage(dto.dosage()).status(dto.status()).statusUpdatedAt(dto.statusUpdatedAt())
                .statusUpdatedAtLocal(dto.statusUpdatedAtLocal()).takenAt(dto.takenAt())
                .postponedTo(dto.postponedTo()).skipReason(dto.skipReason()).build();
    }
}

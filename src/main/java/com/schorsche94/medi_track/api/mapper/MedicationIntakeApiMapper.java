package com.schorsche94.medi_track.api.mapper;

import com.schorsche94.medi_track.api.dto.MedicationIntakeDetailsDto;
import com.schorsche94.medi_track.api.dto.MedicationIntakeResponseDto;
import com.schorsche94.medi_track.domain.model.MedicationIntake;
import com.schorsche94.medi_track.domain.model.MedicationIntakeDetails;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface MedicationIntakeApiMapper {

    @Mapping(source = "form.id", target = "formId")
    @Mapping(source = "form.name", target = "formName")
    @Mapping(source = "category.id", target = "categoryId")
    @Mapping(source = "category.name", target = "categoryName")
    MedicationIntakeDetailsDto toDetailsDto(MedicationIntakeDetails medication);

    MedicationIntakeResponseDto toResponseDto(MedicationIntake intake);

    List<MedicationIntakeResponseDto> toResponseDtoList(List<MedicationIntake> intakes);
}

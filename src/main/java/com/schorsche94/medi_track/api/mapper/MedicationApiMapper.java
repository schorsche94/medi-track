package com.schorsche94.medi_track.api.mapper;

import com.schorsche94.medi_track.api.dto.MedicationRequestDto;
import com.schorsche94.medi_track.api.dto.MedicationResponseDto;
import com.schorsche94.medi_track.domain.model.Medication;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface MedicationApiMapper {

    @Mapping(source = "form.id", target = "formId")
    @Mapping(source = "form.name", target = "formName")
    @Mapping(source = "category.id", target = "categoryId")
    @Mapping(source = "category.name", target = "categoryName")
    MedicationResponseDto toResponseDto(Medication medication);

    @Mapping(source = "formId", target = "form.id")
    @Mapping(source = "categoryId", target = "category.id")
    Medication toModel(MedicationRequestDto request);

    List<MedicationResponseDto> toResponseDtoList(List<Medication> medications);
}

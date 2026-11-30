package com.schorsche94.medi_track.api.mapper;

import com.schorsche94.medi_track.api.dto.ScheduleRequestDto;
import com.schorsche94.medi_track.api.dto.ScheduleResponseDto;
import com.schorsche94.medi_track.domain.model.Schedule;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ScheduleApiMapper {

    @Mapping(source = "medicine.id", target = "medicationId")
    @Mapping(source = "medicine.name", target = "medicationName")
    @Mapping(source = "user.chatId", target = "chatId")
    ScheduleResponseDto toResponseDto(Schedule schedule);

    @Mapping(source = "medicationId", target = "medicine.id")
    @Mapping(target = "user", ignore = true)
    Schedule toModel(ScheduleRequestDto request);

    List<ScheduleResponseDto> toResponseDtoList(List<Schedule> schedules);
}

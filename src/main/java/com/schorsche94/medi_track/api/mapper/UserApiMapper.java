package com.schorsche94.medi_track.api.mapper;

import com.schorsche94.medi_track.api.dto.UserResponseDto;
import com.schorsche94.medi_track.domain.model.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserApiMapper {
    UserResponseDto toResponseDto(User user);
}

package com.company.authservice.mapper;

import ch.qos.logback.core.model.ComponentModel;
import com.company.authservice.dto.dtoRequest.RegisterRequest;
import com.company.authservice.dto.dtoResponse.RegisterResponse;
import com.company.authservice.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "email", ignore = true)
    @Mapping(target = "passwordHash", ignore = true)
    @Mapping(target = "roles", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    User toEntity(RegisterRequest request);

    RegisterResponse toResponse(User user);

}

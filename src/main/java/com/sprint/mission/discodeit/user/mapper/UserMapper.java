package com.sprint.mission.discodeit.user.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

import com.sprint.mission.discodeit.auth.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.binaryContent.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.dto.UserDto;

@Mapper(componentModel = "spring", uses = BinaryContentMapper.class)
public abstract class UserMapper {

    @Autowired
    protected JwtRegistry jwtRegistry;

    @Mapping(target = "username", source = "userName")
    @Mapping(target = "online", expression = "java(isOnline(user))")
    public abstract UserDto toDto(User user);

    protected boolean isOnline(User user) {
        return jwtRegistry.hasActiveJwtInformationByUserId(user.getId());
    }
}

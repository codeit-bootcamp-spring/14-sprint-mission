package com.sprint.mission.discodeit.user.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.session.SessionRegistry;

import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.binaryContent.mapper.BinaryContentMapper;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.dto.UserDto;

@Mapper(componentModel = "spring", uses = BinaryContentMapper.class)
public abstract class UserMapper {

    @Autowired
    protected SessionRegistry sessionRegistry;

    @Mapping(target = "username", source = "userName")
    @Mapping(target = "online", expression = "java(isOnline(user))")
    public abstract UserDto toDto(User user);

    protected boolean isOnline(User user) {
        return sessionRegistry.getAllPrincipals().stream()
            .anyMatch(principal -> principal instanceof DiscodeitUserDetails details
                && details.getUserDto().id().equals(user.getId())
                && !sessionRegistry.getAllSessions(principal, false).isEmpty());
    }
}

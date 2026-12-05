package com.sprint.mission.discodeit.mapper;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.security.UserSessionManager;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.session.SessionRegistry;

@Mapper(componentModel = "spring", uses = {BinaryContentMapper.class})
public abstract class UserMapper {

    @Autowired
    protected UserSessionManager userSessionManager;

    //한 명만 변환할 때: 그 사용자의 세션만 확인합니다.
    public UserDto toDto(User user) {
        if (user == null) {
            return null;
        }
        return toDto(user, userSessionManager.isOnline(user.getId()));
    }

    //여러 명을 변환할 때: 호출하는 쪽에서 온라인 id 목록을 한 번만 만들어 넘겨줍니다.
    @Mapping(target = "online", source = "online")
    public abstract UserDto toDto(User user, boolean online);
}
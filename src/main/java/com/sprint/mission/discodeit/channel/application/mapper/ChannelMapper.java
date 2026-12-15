package com.sprint.mission.discodeit.channel.application.mapper;

import com.sprint.mission.discodeit.channel.application.dto.ChannelDto;
import com.sprint.mission.discodeit.channel.domain.Channel;
import com.sprint.mission.discodeit.user.application.UserDtoAssembler;
import com.sprint.mission.discodeit.user.application.dto.UserDto;
import com.sprint.mission.discodeit.user.domain.User;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ChannelMapper {

  private final UserDtoAssembler dtoAssembler;

  public ChannelDto toDto(Channel channel, List<User> participants, Instant lastMessageAt) {
    List<UserDto> userDtos = participants.stream().map(dtoAssembler::toDto).toList();
    return new ChannelDto(
        channel.getId(),
        channel.getType(),
        channel.getName(),
        channel.getDescription(),
        userDtos,
        lastMessageAt
    );
  }
}

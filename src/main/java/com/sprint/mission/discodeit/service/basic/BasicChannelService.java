package com.sprint.mission.discodeit.service.basic;

import com.sprint.mission.discodeit.dto.channel.ChannelResponseDto;
import com.sprint.mission.discodeit.dto.channel.ChannelUpdateRequestDto;
import com.sprint.mission.discodeit.dto.channel.PrivateChannelCreateRequestDto;
import com.sprint.mission.discodeit.dto.channel.PublicChannelCreateRequestDto;
import com.sprint.mission.discodeit.dto.user.UserResponseDto;
import com.sprint.mission.discodeit.entity.Channel;
import com.sprint.mission.discodeit.entity.ChannelType;
import com.sprint.mission.discodeit.entity.Message;
import com.sprint.mission.discodeit.entity.ReadStatus;
import com.sprint.mission.discodeit.entity.User;
import com.sprint.mission.discodeit.event.SseEvent;
import com.sprint.mission.discodeit.exception.channel.ChannelNotFoundException;
import com.sprint.mission.discodeit.exception.channel.PrivateChannelUpdateException;
import com.sprint.mission.discodeit.exception.user.UserNotFoundException;
import com.sprint.mission.discodeit.repository.ChannelRepository;
import com.sprint.mission.discodeit.repository.MessageRepository;
import com.sprint.mission.discodeit.repository.ReadStatusRepository;
import com.sprint.mission.discodeit.repository.UserRepository;
import com.sprint.mission.discodeit.security.jwt.JwtRegistry;
import com.sprint.mission.discodeit.service.IService.ChannelService;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class BasicChannelService  implements ChannelService {
    private final ChannelRepository channelRepository;
    private final ReadStatusRepository readStatusRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final JwtRegistry jwtRegistry;

    @Override
    @PreAuthorize("hasRole('CHANNEL_MANAGER')")
    @CacheEvict(value = "userChannels", allEntries = true)
    public ChannelResponseDto createPublic(PublicChannelCreateRequestDto request) {
        log.debug("public 채널 생성 요청: name={}", request.name());
        Channel channel = request.toEntity();
        channelRepository.save(channel);

        ChannelResponseDto response = ChannelResponseDto.from(channel, List.of(), null);
        eventPublisher.publishEvent(channelEvent("channels.created", response));

        log.info("public 채널 생성 완료: channelId={}", channel.getId());
        return response;
    }

    @Override
    @CacheEvict(value = "userChannels", allEntries = true)
    public ChannelResponseDto createPrivate(PrivateChannelCreateRequestDto request) {
        log.debug("private 채널 생성 요청: participantCount={}", request.participantIds().size());

        Channel channel = new Channel(ChannelType.PRIVATE);
        channelRepository.save(channel);

        for (UUID userId : request.participantIds()) {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("존재하지 않는 유저를 참여자로 채널 생성 시도: userId={}", userId);
                    return new UserNotFoundException(userId);
                });

            ReadStatus readStatus = new ReadStatus(user, channel, Instant.now());
            readStatusRepository.save(readStatus);
        }

        ChannelResponseDto response = ChannelResponseDto.from(channel, getParticipants(channel), null);
        eventPublisher.publishEvent(channelEvent("channels.created", response));
        log.info("private 채널 생성 완료: channelId={}, participantCount={}",
            channel.getId(), request.participantIds().size());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public ChannelResponseDto find(UUID id) {
        Channel channel = channelRepository.findById(id)
            .orElseThrow(() -> new ChannelNotFoundException(id));
        return ChannelResponseDto.from(channel, getParticipants(channel), getLastMessageAt(channel));
    }

    @Override
    @PreAuthorize("hasRole('CHANNEL_MANAGER')")
    @CacheEvict(value = "userChannels", allEntries = true)
    public ChannelResponseDto update(UUID id, ChannelUpdateRequestDto updateRequest) {
        log.debug("채널 수정 요청: channelId={}", id);

        Channel channel = channelRepository.findById(id)
            .orElseThrow(() -> {
                log.warn("존재하지 않는 채널 수정 시도: channelId={}", id);
                return new ChannelNotFoundException(id);
            });

        if (channel.getType() == ChannelType.PRIVATE) {
            log.warn("PRIVATE 채널 수정 시도: channelId={}", id);
            throw new PrivateChannelUpdateException(id);
        }

        channel.update(updateRequest.newName(), updateRequest.newDescription());

        ChannelResponseDto response = ChannelResponseDto.from(channel, List.of(), getLastMessageAt(channel));
        eventPublisher.publishEvent(channelEvent("channels.updated", response));

        log.info("채널 수정 완료: channelId={}", id);
        return response;
    }

    @Override
    @PreAuthorize("hasRole('CHANNEL_MANAGER')")
    @CacheEvict(value = "userChannels", allEntries = true)
    public void delete(UUID id) {
        log.debug("채널 삭제 요청: channelId={}", id);

        Channel channel = channelRepository.findById(id)
            .orElseThrow(() -> {
                log.warn("존재하지 않는 채널 삭제 시도: channelId={}", id);
                return new ChannelNotFoundException(id);
            });

        // 지우면 참여자를 못 찾으니까 삭제 전에 DTO 생성
        ChannelResponseDto response =
            ChannelResponseDto.from(channel, getParticipants(channel), getLastMessageAt(channel));

        channelRepository.deleteById(id);
        eventPublisher.publishEvent(channelEvent("channels.deleted", response));
        log.info("채널 삭제 완료: channelId={}", id);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "userChannels", key = "#userId")
    public List<ChannelResponseDto> findAllByUserId(UUID userId) {
        List<UUID> privateChannelIds = readStatusRepository.findAllByUser_Id(userId).stream()
            .map(rs -> rs.getChannel().getId())
            .toList();

        return channelRepository.findAll().stream()
            .filter(channel -> channel.getType() == ChannelType.PUBLIC
                || privateChannelIds.contains(channel.getId()))
            .map(channel -> ChannelResponseDto.from(
                channel, getParticipants(channel), getLastMessageAt(channel)))
            .toList();
    }
    private Instant getLastMessageAt(Channel channel) {
        return messageRepository.findTopByChannel_IdOrderByCreatedAtDesc(channel.getId())
            .map(Message::getCreatedAt)
            .orElse(null);
    }
    private List<UserResponseDto> getParticipants(Channel channel) {
        if (channel.getType() != ChannelType.PRIVATE) {
            return List.of();
        }
        return readStatusRepository.findAllByChannel_Id(channel.getId()).stream()
            .map(ReadStatus::getUser)
            .map(user -> UserResponseDto.from(
                user, jwtRegistry.hasActiveJwtInformationByUserId(user.getId())))   // JwtRegistry 기준
            .toList();
    }
    private SseEvent channelEvent(String eventName, ChannelResponseDto dto) {
        if (dto.type() == ChannelType.PUBLIC) {
            return SseEvent.broadcast(eventName, dto);
        }
        List<UUID> participantIds = dto.participants().stream()
            .map(UserResponseDto::id)
            .toList();
        return SseEvent.to(participantIds, eventName, dto);
    }
}

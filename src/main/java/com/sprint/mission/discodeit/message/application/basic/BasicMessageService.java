package com.sprint.mission.discodeit.message.application.basic;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.sprint.mission.discodeit.binaryContent.domain.BinaryContent;
import com.sprint.mission.discodeit.binaryContent.event.BinaryContentCreatedEvent;
import com.sprint.mission.discodeit.binaryContent.repository.BinaryContentRepository;
import com.sprint.mission.discodeit.channel.domain.Channel;
import com.sprint.mission.discodeit.channel.repository.ChannelRepository;
import com.sprint.mission.discodeit.common.dto.PageResponse;
import com.sprint.mission.discodeit.common.exception.ChannelNotFoundException;
import com.sprint.mission.discodeit.common.exception.MessageNotFoundException;
import com.sprint.mission.discodeit.common.exception.UserNotFoundException;
import com.sprint.mission.discodeit.common.mapper.PageResponseMapper;
import com.sprint.mission.discodeit.message.application.MessageService;
import com.sprint.mission.discodeit.message.domain.Message;
import com.sprint.mission.discodeit.message.dto.MessageCreateRequestDto;
import com.sprint.mission.discodeit.message.dto.MessageDto;
import com.sprint.mission.discodeit.message.dto.MessageUpdateRequestDto;
import com.sprint.mission.discodeit.message.mapper.MessageMapper;
import com.sprint.mission.discodeit.message.repository.MessageRepository;
import com.sprint.mission.discodeit.notification.event.MessageCreatedEvent;
import com.sprint.mission.discodeit.user.domain.User;
import com.sprint.mission.discodeit.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class BasicMessageService implements MessageService {

    private final MessageRepository messageRepository;
    private final ChannelRepository channelRepository;
    private final UserRepository userRepository;
    private final BinaryContentRepository binaryContentRepository;
    private final MessageMapper messageMapper;
    private final PageResponseMapper pageResponseMapper;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    @CacheEvict(value = "channels", allEntries = true)
    public MessageDto create(MessageCreateRequestDto request, List<MultipartFile> attachments) {

        Channel channel = channelRepository.findById(request.channelId()).orElseThrow(() -> {
            log.warn("메시지 생성 실패 - 존재하지 않는 채널: channelId = {}", request.channelId());
            return new ChannelNotFoundException(request.channelId());
        });
        User author = userRepository.findById(request.authorId()).orElseThrow(() -> {
            log.warn("메시지 생성 실패 - 존재하지 않는 사용자: authorId = {}", request.authorId());
            return new UserNotFoundException(request.authorId());
        });

        List<BinaryContent> attachmentList = new ArrayList<>();

        if (attachments != null) {
            for (MultipartFile file : attachments) {

                BinaryContent binaryContent = new BinaryContent(file.getOriginalFilename(), file.getSize(),
                    file.getContentType());
                binaryContentRepository.save(binaryContent);
                try {
                    eventPublisher.publishEvent(
                        new BinaryContentCreatedEvent(binaryContent.getId(), file.getBytes()));
                } catch (IOException e) {
                    log.error("메시지 첨부파일 저장 실패 - fileName = {}", file.getOriginalFilename(), e);
                    throw new UncheckedIOException(e);
                }
                attachmentList.add(binaryContent);
            }
        }

        Message message = Message.create(attachmentList, request.content(), channel, author);
        messageRepository.save(message);
        eventPublisher.publishEvent(new MessageCreatedEvent(
            channel.getId(), channel.getName(), author.getId(), author.getUserName(), message.getContent()));
        log.info("메시지 생성 성공 - messageId = {}, channelId = {}, attachments = {}",
            message.getId(), channel.getId(), attachmentList.size());
        return messageMapper.toDto(message);
    }

    @Override
    @Transactional(readOnly = true)
    public MessageDto find(UUID id) {
        Message message = check(id);
        log.debug("메시지 조회 성공 - messageId = {}", id);
        return messageMapper.toDto(message);
    }

    @Override
    @Transactional
    @PreAuthorize("@messageRepository.existsByIdAndAuthorId(#id, principal.userDto.id)")
    public MessageDto update(UUID id, MessageUpdateRequestDto request) {
        Message message = check(id);
        message.update(request.newContent());
        //        messageRepository.save(message);  // 변경 감지

        log.info("메시지 수정 성공 - messageId = {}", id);
        return messageMapper.toDto(message);
    }

    @Override
    @Transactional
    @PreAuthorize("@messageRepository.existsByIdAndAuthorId(#id, principal.userDto.id)")
    public void delete(UUID id) {
        Message message = check(id);

        List<BinaryContent> attachments = message.getAttachments();

        //        for (BinaryContent attachment : attachments) {
        //            binaryContentRepository.deleteById(attachment.getId());
        //        }
        // 안해도 삭제됨

        int attachmentCount = attachments.size();
        messageRepository.deleteById(id);
        log.info("메시지 삭제 성공 - messageId = {}, attachments = {}", id, attachmentCount);

    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MessageDto> findAllByChannelId(UUID channelId, Instant cursor, Pageable pageable) {
        Slice<Message> messages = (cursor == null)
            ? messageRepository.findAllByChannelId(channelId, pageable)
            : messageRepository.findAllByChannelIdAndCreatedAtLessThan(channelId, cursor, pageable);

        Slice<MessageDto> slice = messages.map(messageMapper::toDto);

        List<MessageDto> content = slice.getContent();
        Instant nextCursor = content.isEmpty() ? null : content.get(content.size() - 1).createdAt();
        log.debug("채널별 메시지 목록 조회 성공 - channelId = {}, count = {}, hasNext = {}",
            channelId, content.size(), slice.hasNext());
        return pageResponseMapper.fromSlice(slice, nextCursor);
    }

    private Message check(UUID id) {

        return messageRepository.findById(id).orElseThrow(() -> {
            log.warn("메시지 찾기 실패 - 존재하지 않는 메시지: messageId = {}", id);
            return new MessageNotFoundException(id);
        });
    }
}

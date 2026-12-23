package com.sprint.mission.discodeit.message.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.sprint.mission.discodeit.message.domain.Message;

public interface MessageRepository extends JpaRepository<Message, UUID> {
    void deleteByChannelId(UUID channelId);

    @EntityGraph(attributePaths = {"author", "author.profile"})
    Slice<Message> findAllByChannelId(UUID channelId, Pageable pageable);

    List<Message> findAllByChannelId(UUID channelId);

    @EntityGraph(attributePaths = {"author", "author.profile"})
    Slice<Message> findAllByChannelIdAndCreatedAtLessThan(UUID channelId, Instant createdAt, Pageable pageable);

    boolean existsByIdAndAuthorId(UUID id, UUID authorId);
}

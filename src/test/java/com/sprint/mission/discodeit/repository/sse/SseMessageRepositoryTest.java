package com.sprint.mission.discodeit.repository.sse;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SseMessageRepositoryTest {

    private final UUID user1 = UUID.randomUUID();
    private final UUID user2 = UUID.randomUUID();

    @Test
    @DisplayName("lastEventId 다음 이벤트 중 해당 사용자가 받을 것만 순서대로 돌려준다")
    void findAfter_ReturnsReceivableMessagesInOrder() {
        // given
        SseMessageRepository repository = new SseMessageRepository();
        SseMessage m1 = repository.save(SseMessage.of(List.of(user1), "e1", "d1"));
        SseMessage m2 = repository.save(SseMessage.of(List.of(user2), "e2", "d2"));  // user1 대상 아님
        SseMessage m3 = repository.save(SseMessage.ofBroadcast("e3", "d3"));
        SseMessage m4 = repository.save(SseMessage.of(List.of(user1), "e4", "d4"));

        // when
        List<SseMessage> result = repository.findAllByEventIdAfterAndReceiverId(m1.id(), user1);

        // then
        assertThat(result).containsExactly(m3, m4);
    }

    @Test
    @DisplayName("모르는 lastEventId면 빈 목록을 돌려준다")
    void findAfter_UnknownEventId_ReturnsEmpty() {
        SseMessageRepository repository = new SseMessageRepository();
        repository.save(SseMessage.of(List.of(user1), "e1", "d1"));

        assertThat(repository.findAllByEventIdAfterAndReceiverId(UUID.randomUUID(), user1)).isEmpty();
    }

    @Test
    @DisplayName("용량을 넘으면 가장 오래된 이벤트부터 버린다")
    void save_OverCapacity_EvictsOldest() {
        // given
        SseMessageRepository repository = new SseMessageRepository(2);
        SseMessage m1 = repository.save(SseMessage.of(List.of(user1), "e1", "d1"));
        SseMessage m2 = repository.save(SseMessage.of(List.of(user1), "e2", "d2"));
        SseMessage m3 = repository.save(SseMessage.of(List.of(user1), "e3", "d3"));  // m1이 밀려남

        // when & then
        assertThat(repository.findAllByEventIdAfterAndReceiverId(m1.id(), user1)).isEmpty();
        assertThat(repository.findAllByEventIdAfterAndReceiverId(m2.id(), user1)).containsExactly(m3);
    }
}

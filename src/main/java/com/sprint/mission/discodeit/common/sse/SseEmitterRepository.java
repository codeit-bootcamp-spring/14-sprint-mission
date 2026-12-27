package com.sprint.mission.discodeit.common.sse;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import org.springframework.stereotype.Repository;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Repository
public class SseEmitterRepository {

  private final ConcurrentHashMap<UUID, List<SseEmitter>> data
      = new ConcurrentHashMap<>();

  public void save(UUID receiverId, SseEmitter emitter) {
    data.compute(receiverId, (id, emitters) -> {
      if (emitters == null) {
        emitters = new CopyOnWriteArrayList<>();
      }
      emitters.add(emitter);

      return emitters;
    });
  }

  public List<SseEmitter> findAllByReceiverId(UUID receiverId) {
    return List.copyOf(
        data.getOrDefault(receiverId, List.of())
    );
  }

  public void delete(UUID receiverId, SseEmitter emitter) {
    data.computeIfPresent(receiverId, (id, emitters) -> {
      emitters.remove(emitter);

      return emitters.isEmpty() ? null : emitters;
    });
  }

  public void forEach(BiConsumer<UUID, SseEmitter> action) {
    data.forEach((receiverId, emitters) ->
        emitters.forEach(emitter ->
            action.accept(receiverId, emitter)));
  }

}

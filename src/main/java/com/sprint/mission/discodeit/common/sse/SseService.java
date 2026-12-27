package com.sprint.mission.discodeit.common.sse;

import com.sprint.mission.discodeit.common.config.SseProperties;
import java.io.IOException;
import java.util.Collection;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RequiredArgsConstructor
@Service
public class SseService {

  private final SseEmitterRepository emitterRepository;
  private final SseProperties sseProperties;

  public SseEmitter connect(UUID receiverId) {
    SseEmitter emitter = new SseEmitter(sseProperties.timeout().toMillis());

    Runnable remove = () ->
        emitterRepository.delete(receiverId, emitter);

    emitter.onCompletion(remove);
    emitter.onTimeout(remove);
    emitter.onError(error -> remove.run());
    emitterRepository.save(receiverId, emitter);
    ping(receiverId, emitter);
    return emitter;
  }

  public void send(
      Collection<UUID> receiverIds,
      SseEventName eventName,
      Object data
  ) {
    SseMessage message = SseMessage.create(receiverIds, eventName, data);

    for (UUID receiverId : message.receiverIds()) {
      for (SseEmitter emitter :
          emitterRepository.findAllByReceiverId(receiverId)) {

        sendToEmitter(receiverId, emitter, message);
      }
    }
  }

  public void broadcast(SseEventName eventName, Object data) {
    SseMessage message = SseMessage.broadcast(eventName, data);

    emitterRepository.forEach((receiverId, emitter) ->
        sendToEmitter(receiverId, emitter, message));
  }

  @Scheduled(fixedDelayString = "${discodeit.sse.ping-interval}")
  public void cleanUp() {
    emitterRepository.forEach(this::ping);
  }

  private void sendToEmitter(
      UUID receiverId,
      SseEmitter emitter,
      SseMessage message
  ) {
    write(
        receiverId,
        emitter,
        SseEmitter.event()
            .id(message.id().toString())
            .name(message.eventName().getValue())
            .data(message.data())
    );
  }

  private void ping(UUID receiverId, SseEmitter emitter) {
    write(receiverId, emitter, SseEmitter.event().comment(SseConstants.PING));
  }

  private void write(
      UUID receiverId,
      SseEmitter emitter,
      SseEmitter.SseEventBuilder event
  ) {
    try {
      emitter.send(event);
    } catch (IOException | IllegalStateException e) {
      emitterRepository.delete(receiverId, emitter);
    }
  }

}

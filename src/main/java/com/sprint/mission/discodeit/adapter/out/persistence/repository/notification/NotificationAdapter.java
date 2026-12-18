package com.sprint.mission.discodeit.adapter.out.persistence.repository.notification;

import com.sprint.mission.discodeit.core.application.notification.port.out.NotificationPort;
import com.sprint.mission.discodeit.core.domain.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class NotificationAdapter implements NotificationPort {

    private final NotificationJpaRepository repository;

    @Override
    public Notification save(Notification notification) {
        return repository.save(notification);
    }

    @Override
    public Optional<Notification> findById(UUID id) {
        return repository.findById(id);
    }

    @Override
    public List<Notification> findAll() {
        return repository.findAll();
    }

    @Override
    public boolean existsById(UUID id) {
        return repository.existsById(id);
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public void delete(Notification notification) {
        repository.delete(notification);
    }

    @Override
    public List<Notification> findAllByReceiverId(UUID userId) {
        return repository.findAllByReceiverId(userId);
    }

    @Override
    public List<Notification> saveAll(List<Notification> notifications) {
        return repository.saveAll(notifications);
    }
}

package com.sprint.mission.discodeit.notification.domain;

import java.util.UUID;

import com.sprint.mission.discodeit.common.entity.base.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "notifications")
@NoArgsConstructor
public class Notification extends BaseEntity {
    @Column(name = "receiver_id", nullable = false)
    private UUID receiverId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "content", nullable = false)
    private String content;

    public Notification(UUID receiverId, String title, String content) {
        super();
        this.receiverId = receiverId;
        this.title = title;
        this.content = content;
    }
}

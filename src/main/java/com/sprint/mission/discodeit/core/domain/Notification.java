package com.sprint.mission.discodeit.core.domain;

import com.sprint.mission.discodeit.core.domain.base.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Entity
@Getter
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification extends BaseEntity {

    @Column(nullable = false)
    private UUID receiverId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String content;

    public static Notification create(UUID receiverId,
                                      String title,
                                      String content) {
        Notification created = new Notification();
        created.receiverId = receiverId;
        created.title = title;
        created.content = content;
        return created;
    }
}

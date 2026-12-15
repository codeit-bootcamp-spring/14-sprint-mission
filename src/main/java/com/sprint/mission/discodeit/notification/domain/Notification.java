package com.sprint.mission.discodeit.notification.domain;

import com.sprint.mission.discodeit.common.domain.BaseEntity;
import com.sprint.mission.discodeit.common.exception.DiscodeitRuntimeException;
import com.sprint.mission.discodeit.common.exception.ErrorCode;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.FieldDefaults;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@FieldDefaults(level = AccessLevel.PRIVATE)
@Table(
    name = "notifications",
    indexes = @Index(
        name = "idx_notifications_user_id_id",
        columnList = "user_id, id DESC"
    )
)
public class Notification extends BaseEntity {

  @JoinColumn(name = "user_id", nullable = false)
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  User user;

  @Column(name = "title", nullable = false, length = 255)
  String title;


  @Column(name = "content", columnDefinition = "text")
  String content;

  private Notification(User user, String title, String content) {
    this.user = user;
    this.title = title;
    this.content = content;
  }

  public void validateReceiver(UUID requestId) {
    if (!user.getId().equals(requestId)) {
      throw new DiscodeitRuntimeException(
          ErrorCode.NOTIFICATION_ACCESS_DENIED
      );
    }
  }

  public static Notification roleChanged(User receiver, Role previousRole, Role newRole) {
    return new Notification(receiver, "권한이 변경되었습니다.",
        "%s -> %s".formatted(previousRole, newRole));
  }

  public static Notification messageCreated(User user, String authorName, String channelName,
      String content) {
    String title = channelName == null ? authorName : "%s (#%s)".formatted(authorName, channelName);

    return new Notification(user, title, content);
  }


}

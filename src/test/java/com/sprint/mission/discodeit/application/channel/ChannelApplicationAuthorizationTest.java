package com.sprint.mission.discodeit.application.channel;

import com.sprint.mission.discodeit.adapter.in.web.common.security.MethodSecurityTestConfig;
import com.sprint.mission.discodeit.core.application.binarycontent.port.out.BinaryContentPort;
import com.sprint.mission.discodeit.core.application.channel.port.in.ChannelUseCase;
import com.sprint.mission.discodeit.core.application.channel.port.out.ChannelPort;
import com.sprint.mission.discodeit.core.application.channel.service.ChannelApplication;
import com.sprint.mission.discodeit.core.application.channel.service.ChannelResultAssembler;
import com.sprint.mission.discodeit.core.application.message.port.out.MessagePort;
import com.sprint.mission.discodeit.core.application.readstatus.port.out.ReadStatusPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserPort;
import com.sprint.mission.discodeit.core.application.user.port.out.UserSessionPort;
import com.sprint.mission.discodeit.core.application.user.service.UserResultAssembler;
import com.sprint.mission.discodeit.core.config.CacheConfig;
import com.sprint.mission.discodeit.core.domain.channel.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(classes = {MethodSecurityTestConfig.class, ChannelApplication.class,
        ChannelResultAssembler.class, UserResultAssembler.class, CacheConfig.class},
        initializers = ConfigDataApplicationContextInitializer.class)
@ImportAutoConfiguration(CacheAutoConfiguration.class)
@MockitoBean(types = {MessagePort.class, ReadStatusPort.class, UserPort.class, UserSessionPort.class, BinaryContentPort.class})
@WithMockUser(roles = "USER")
class ChannelApplicationAuthorizationTest {
    @Autowired
    private ChannelUseCase application;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private ChannelPort channels;

    private final UUID channelId = UUID.randomUUID();

    @Test
    @WithMockUser(roles = "CHANNEL_MANAGER")
    void createPublicChannelAllowsChannelManager() {
        when(channels.save(any(Channel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(application.createPublicChannel("public", null).name()).isEqualTo("public");
    }

    @Test
    void createPublicChannelDeniesUser() {
        assertThatThrownBy(() -> application.createPublicChannel("public", null))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(channels);
    }

    @Test
    void getAllChannelsAllowsUser() {
        UUID userId = UUID.randomUUID();

        application.getAllChannelsByUserId(userId);

        verify(channels).findAccessibleByUserId(userId);
    }

    @Test
    @WithMockUser(roles = {"USER", "CHANNEL_MANAGER"})
    void cachedListsArePerUserAndEvictedAfterSuccessfulChannelChanges() {
        UUID firstUserId = UUID.randomUUID();
        UUID secondUserId = UUID.randomUUID();
        Cache cache = cacheManager.getCache("channels");
        when(channels.save(any(Channel.class)))
                .thenThrow(IllegalStateException.class)
                .thenAnswer(invocation -> invocation.getArgument(0));

        application.getAllChannelsByUserId(firstUserId);
        application.getAllChannelsByUserId(firstUserId);
        application.getAllChannelsByUserId(secondUserId);
        verify(channels).findAccessibleByUserId(firstUserId);
        verify(channels).findAccessibleByUserId(secondUserId);

        assertThatThrownBy(() -> application.createPublicChannel("failed", null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(cache.get(firstUserId)).isNotNull();

        application.createPublicChannel("created", null);
        assertThat(cache.get(firstUserId)).isNull();
        assertThat(cache.get(secondUserId)).isNull();
    }

    @Test
    @WithMockUser(authorities = "ANONYMOUS_USER")
    void getAllChannelsDeniesCallerWithoutUserRole() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> application.getAllChannelsByUserId(userId))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(channels);
    }

    @Test
    @WithMockUser(roles = "CHANNEL_MANAGER")
    void updateChannelNameAllowsChannelManager() {
        when(channels.get(channelId)).thenReturn(Channel.createPublicChannel("public", null));

        assertThat(application.updateChannelName(channelId, "updated", null).name()).isEqualTo("updated");
    }

    @Test
    void updateChannelNameDeniesUser() {
        assertThatThrownBy(() -> application.updateChannelName(channelId, "updated", null))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(channels);
    }

    @Test
    @WithMockUser(roles = "CHANNEL_MANAGER")
    void deleteChannelAllowsChannelManager() {
        Channel channel = Channel.createPublicChannel("public", null);
        when(channels.get(channelId)).thenReturn(channel);

        application.deleteChannel(channelId);

        verify(channels).delete(channel);
    }

    @Test
    void deleteChannelDeniesUser() {
        assertThatThrownBy(() -> application.deleteChannel(channelId))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(channels);
    }
}

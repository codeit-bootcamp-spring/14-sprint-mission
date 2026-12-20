package com.sprint.mission.discodeit.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        /* 웹소켓 핸드쉐이크 하는 엔드포인트 "/ws" */
        registry.addEndpoint("/ws")
            .setAllowedOriginPatterns("*")
            .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        /* "/sub" 으로 들어오는 요청을 브로커가 잡음
            다른사람이 보낸 메시지를 받는 다는거임 (이벤트 리스너)

            심플브로커의 역할이 두개
            1. 채널에 입장하는 얘들을 메모리에 리스트로 만들어서 구독자로 관리
            2. 메시지가 전송되면 해당 채널을 구독하는 구독자들한테 메시지 쏨
         */
        config.enableSimpleBroker("/sub")
            .setHeartbeatValue(new long[]{10000, 10000})
            /* 헬스체크하는 스레드풀 할당 */
            .setTaskScheduler(webSocketHeartbeatScheduler());

        /* "/pub" 으로 들어오는 요청은 브로커가 아닌 어플리케이션의 메시지 매핑이 잡음
           사용자가 메시지를 보내면 서버 안으로 들어와서 비즈니스 로직을 거친다는거임
         */
        config.setApplicationDestinationPrefixes("/pub");
    }

    @Bean
    public TaskScheduler webSocketHeartbeatScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("ws-heartbeat-");
        scheduler.initialize();
        return scheduler;
    }
}

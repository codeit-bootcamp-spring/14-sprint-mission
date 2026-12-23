package com.sprint.mission.discodeit.integration;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.testSecurityContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;

/**
 * @WithMockUser 등으로 만든 테스트용 인증 정보를 MockMvc 요청에 실어 준다.
 * (spring-security-test만으로는 자동 구성된 MockMvc에 테스트 SecurityContext가 연결되지 않는다)
 */
@TestConfiguration
class MockMvcSecurityTestConfig {

    @Bean
    MockMvcBuilderCustomizer testSecurityContextCustomizer() {
        return builder -> builder.defaultRequest(get("/").with(testSecurityContext()));
    }
}

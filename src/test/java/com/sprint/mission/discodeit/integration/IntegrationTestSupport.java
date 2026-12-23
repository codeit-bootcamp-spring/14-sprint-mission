package com.sprint.mission.discodeit.integration;

import com.jayway.jsonpath.JsonPath;
import com.sprint.mission.discodeit.auth.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.user.domain.Role;
import com.sprint.mission.discodeit.user.dto.UserDto;
import com.sprint.mission.discodeit.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 통합 테스트 공통 설정.
 * - 실제 애플리케이션 컨텍스트 전체를 H2(test 프로파일) 위에 띄운다.
 * - MockMvc 요청은 테스트와 같은 스레드에서 실행되므로 @Transactional로 테스트마다 롤백된다.
 * - 모든 API가 인증을 요구하므로 기본적으로 CHANNEL_MANAGER 권한의 가짜 사용자로 요청한다.
 *   (퍼블릭 채널 생성/수정/삭제에 CHANNEL_MANAGER 권한이 필요하다)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Import(MockMvcSecurityTestConfig.class)
@WithMockUser(roles = "CHANNEL_MANAGER")
abstract class IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    private UserRepository initialDataUserRepository;

    /**
     * AdminInitializer가 애플리케이션 시작 시 만든 어드민 계정을 테스트 트랜잭션 안에서 지운다.
     * 각 테스트는 "사용자가 없는 상태"에서 시작하고, 테스트가 끝나면 롤백되어 어드민 계정은 복구된다.
     */
    @Autowired
    private CacheManager testCacheManager;

    /**
     * 캐시는 트랜잭션이 롤백돼도 남는다. 앞 테스트가 캐시에 넣은(이미 롤백된) 목록을
     * 다음 테스트가 받지 않도록 테스트마다 캐시를 비우고 시작한다.
     */
    @BeforeEach
    void clearCaches() {
        testCacheManager.getCacheNames().forEach(name -> testCacheManager.getCache(name).clear());
    }

    @BeforeEach
    void clearInitialUsers() {
        initialDataUserRepository.deleteAll();
        initialDataUserRepository.flush();
    }

    protected MockMultipartFile jsonPart(String name, String json) {
        return new MockMultipartFile(name, "", MediaType.APPLICATION_JSON_VALUE, json.getBytes(StandardCharsets.UTF_8));
    }

    protected UUID idOf(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return UUID.fromString(JsonPath.read(body, "$.id"));
    }

    /**
     * 실제 로그인과 같은 형태(DiscodeitUserDetails)의 인증 정보로 요청한다.
     * "본인만 수정/삭제" 같은 @PreAuthorize가 principal.userDto.id를 보기 때문에 필요하다.
     */
    protected RequestPostProcessor loginAs(UUID userId, String username) {
        UserDto userDto = new UserDto(userId, username, username + "@test.com", null, true, Role.USER);
        return user(new DiscodeitUserDetails(userDto, "password1234"));
    }

    // ===== 다른 API 테스트의 사전 데이터를 실제 API로 만든다 =====

    protected UUID createUser(String username) throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/users")
                        .file(jsonPart("userCreateRequest", """
                                {"username": "%s", "email": "%s@test.com", "password": "password1234"}
                                """.formatted(username, username)))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(result);
    }

    protected UUID createPublicChannel(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/channels/public")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "description": "설명"}
                                """.formatted(name))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();
        return idOf(result);
    }

    protected UUID createMessage(UUID channelId, UUID authorId, String content) throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/messages")
                        .file(jsonPart("messageCreateRequest", """
                                {"content": "%s", "channelId": "%s", "authorId": "%s"}
                                """.formatted(content, channelId, authorId)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andReturn();
        return idOf(result);
    }
}

package kr.java.springtest.step06;

// 6

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import kr.java.springtest.model.dto.MemberRequest;
import kr.java.springtest.model.dto.MemberResponse;
import kr.java.springtest.model.entity.Member;
import kr.java.springtest.model.repository.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * REST API 통합 테스트
 *
 * @SpringBootTest: 전체 애플리케이션 컨텍스트 로딩
 * 실제 Service, Repository 사용 (Mock 없음)
 * 전체 흐름을 E2E로 검증
 *
 * 주의: TestEntityManager는 @DataJpaTest에서만 사용 가능
 *       @SpringBootTest에서는 EntityManager 직접 주입 또는 Repository 사용
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class MemberIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MemberRepository memberRepository;

    // @SpringBootTest에서는 EntityManager 직접 주입 (필요한 경우)
    @Autowired
    private EntityManager em;

    @BeforeEach
    void setUp() {
        memberRepository.deleteAll();
        em.flush();
        em.clear();
    }

    // =========================================
    // 회원 가입 → 조회 전체 흐름
    // =========================================

    @Test
    @DisplayName("회원 가입 후 조회까지 전체 흐름 테스트")
    void fullFlow_register_and_find() throws Exception {
        // Step 1: 회원 가입
        MemberRequest request = MemberRequest.builder()
                .email("integration@example.com")
                .name("통합테스터")
                .build();

        String responseBody = mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("integration@example.com"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        // 응답에서 ID 추출
        MemberResponse created = objectMapper.readValue(responseBody, MemberResponse.class);
        Long memberId = created.getId();

        // Step 2: ID로 조회
        mockMvc.perform(get("/api/members/" + memberId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(memberId))
                .andExpect(jsonPath("$.email").value("integration@example.com"))
                .andExpect(jsonPath("$.name").value("통합테스터"))
                .andExpect(jsonPath("$.point").value(0));

        // Step 3: DB 직접 확인
        Member inDb = memberRepository.findById(memberId).orElseThrow();
        assertThat(inDb.getEmail()).isEqualTo("integration@example.com");
    }

    // =========================================
    // 포인트 충전 흐름 테스트
    // =========================================

    @Test
    @DisplayName("회원 가입 → 포인트 충전 → 확인")
    void fullFlow_addPoint() throws Exception {
        // Step 1: 회원 가입
        MemberRequest request = MemberRequest.builder()
                .email("point@example.com")
                .name("포인트테스터")
                .build();

        String responseBody = mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long memberId = objectMapper.readValue(responseBody, MemberResponse.class).getId();

        // Step 2: 포인트 충전 (1000원)
        mockMvc.perform(patch("/api/members/" + memberId + "/points")
                        .param("amount", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.point").value(1000));

        // Step 3: 추가 충전 (500원)
        mockMvc.perform(patch("/api/members/" + memberId + "/points")
                        .param("amount", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.point").value(1500));

        // Step 4: DB 확인
        em.flush();
        em.clear();
        Member inDb = memberRepository.findById(memberId).orElseThrow();
        assertThat(inDb.getPoint()).isEqualTo(1500);
    }

    // =========================================
    // 회원 삭제 흐름 테스트
    // =========================================

    @Test
    @DisplayName("회원 가입 → 삭제 → 조회 불가 확인")
    void fullFlow_delete() throws Exception {
        // Step 1: 회원 가입
        MemberRequest request = MemberRequest.builder()
                .email("delete@example.com")
                .name("삭제테스터")
                .build();

        String responseBody = mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long memberId = objectMapper.readValue(responseBody, MemberResponse.class).getId();

        // Step 2: 삭제
        mockMvc.perform(delete("/api/members/" + memberId))
                .andExpect(status().isNoContent());

        // Step 3: 다시 조회하면 에러
        mockMvc.perform(get("/api/members/" + memberId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("회원을 찾을 수 없습니다: " + memberId));

        // Step 4: DB 확인
        assertThat(memberRepository.findById(memberId)).isEmpty();
    }

    // =========================================
    // 목록 조회 테스트
    // =========================================

    @Test
    @DisplayName("여러 회원 가입 후 전체 목록 조회")
    void fullFlow_findAll() throws Exception {
        // Step 1: 3명의 회원 가입
        for (int i = 1; i <= 3; i++) {
            MemberRequest request = MemberRequest.builder()
                    .email("user" + i + "@example.com")
                    .name("사용자" + i)
                    .build();

            mockMvc.perform(post("/api/members")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());
        }

        // Step 2: 전체 목록 조회
        mockMvc.perform(get("/api/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].email").value("user1@example.com"))
                .andExpect(jsonPath("$[1].email").value("user2@example.com"))
                .andExpect(jsonPath("$[2].email").value("user3@example.com"))
                .andDo(print());

        // Step 3: DB 카운트 확인
        assertThat(memberRepository.count()).isEqualTo(3);
    }

    // =========================================
    // 예외 상황 통합 테스트
    // =========================================

    @Test
    @DisplayName("중복 이메일로 가입 시 에러")
    void fullFlow_duplicateEmail() throws Exception {
        // Step 1: 첫 번째 가입 성공
        MemberRequest request = MemberRequest.builder()
                .email("duplicate@example.com")
                .name("첫번째")
                .build();

        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        // Step 2: 같은 이메일로 두 번째 가입 실패
        MemberRequest duplicateRequest = MemberRequest.builder()
                .email("duplicate@example.com")
                .name("두번째")
                .build();

        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이미 사용 중인 이메일입니다"));

        // Step 3: DB에는 1명만 존재
        assertThat(memberRepository.count()).isEqualTo(1);
    }

    // =========================================
    // 트랜잭션 롤백 확인
    // =========================================

    @Test
    @DisplayName("테스트 종료 후 데이터가 롤백되는지 확인용 - 첫 번째")
    void transactionRollback_test1() throws Exception {
        MemberRequest request = MemberRequest.builder()
                .email("rollback@example.com")
                .name("롤백테스트")
                .build();

        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        assertThat(memberRepository.existsByEmail("rollback@example.com")).isTrue();
    }

    @Test
    @DisplayName("테스트 종료 후 데이터가 롤백되는지 확인용 - 두 번째")
    void transactionRollback_test2() throws Exception {
        // 이전 테스트에서 저장한 데이터는 롤백되었으므로 없음
        assertThat(memberRepository.existsByEmail("rollback@example.com")).isFalse();

        MemberRequest request = MemberRequest.builder()
                .email("rollback@example.com")
                .name("롤백테스트2")
                .build();

        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }
}
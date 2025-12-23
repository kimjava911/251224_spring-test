package kr.java.springtest.step04;

import com.fasterxml.jackson.databind.ObjectMapper;
import kr.java.springtest.model.controller.MemberController;
import kr.java.springtest.model.dto.MemberRequest;
import kr.java.springtest.model.dto.MemberResponse;
import kr.java.springtest.service.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller 계층 테스트 (Spring Boot 3.4+ 버전)
 *
 * @WebMvcTest: Controller 관련 Bean만 로딩 (가벼움)
 * @MockitoBean: Spring Boot 3.4+에서 @MockBean 대체
 * MockMvc: 실제 서버 없이 HTTP 요청/응답 테스트
 */
@WebMvcTest(MemberController.class)
class MemberControllerTest {

    @Autowired
    private MockMvc mockMvc;

    // Spring Boot 3.4+: @MockBean 대신 @MockitoBean 사용
    // org.springframework.test.context.bean.override.mockito.MockitoBean
    @MockitoBean
    private MemberService memberService;

    @Autowired
    private ObjectMapper objectMapper;

    private MemberResponse sampleResponse;

    @BeforeEach
    void setUp() {
        sampleResponse = MemberResponse.builder()
                .id(1L)
                .email("test@example.com")
                .name("테스터")
                .point(1000)
                .createdAt(LocalDateTime.now())
                .build();
    }

    // =========================================
    // 회원 가입 API 테스트
    // =========================================

    @Test
    @DisplayName("POST /api/members - 회원 가입 성공")
    void register_success() throws Exception {
        // given
        MemberRequest request = MemberRequest.builder()
                .email("test@example.com")
                .name("테스터")
                .build();

        given(memberService.register(any(MemberRequest.class)))
                .willReturn(sampleResponse);

        // when & then
        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.name").value("테스터"))
                .andExpect(jsonPath("$.point").value(1000))
                .andDo(print());
    }

    @Test
    @DisplayName("POST /api/members - 이메일 누락 시 400 에러")
    void register_emailMissing_badRequest() throws Exception {
        // given: 이메일 없는 요청
        MemberRequest request = MemberRequest.builder()
                .name("테스터")
                .build();

        // when & then
        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("이메일은 필수입니다"))
                .andDo(print());

        // Service는 호출되지 않아야 함
        then(memberService).should(never()).register(any());
    }

    @Test
    @DisplayName("POST /api/members - 잘못된 이메일 형식 시 400 에러")
    void register_invalidEmail_badRequest() throws Exception {
        // given
        MemberRequest request = MemberRequest.builder()
                .email("invalid-email")
                .name("테스터")
                .build();

        // when & then
        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("올바른 이메일 형식이 아닙니다"))
                .andDo(print());
    }

    @Test
    @DisplayName("POST /api/members - 이름이 너무 짧으면 400 에러")
    void register_nameTooShort_badRequest() throws Exception {
        // given
        MemberRequest request = MemberRequest.builder()
                .email("test@example.com")
                .name("김")
                .build();

        // when & then
        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이름은 2~20자 사이여야 합니다"))
                .andDo(print());
    }

    @Test
    @DisplayName("POST /api/members - 중복 이메일 시 400 에러")
    void register_duplicateEmail_badRequest() throws Exception {
        // given
        MemberRequest request = MemberRequest.builder()
                .email("existing@example.com")
                .name("테스터")
                .build();

        given(memberService.register(any(MemberRequest.class)))
                .willThrow(new IllegalArgumentException("이미 사용 중인 이메일입니다"));

        // when & then
        mockMvc.perform(post("/api/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이미 사용 중인 이메일입니다"))
                .andDo(print());
    }

    // =========================================
    // 회원 조회 API 테스트
    // =========================================

    @Test
    @DisplayName("GET /api/members/{id} - 단건 조회 성공")
    void findById_success() throws Exception {
        // given
        given(memberService.findById(1L)).willReturn(sampleResponse);

        // when & then
        mockMvc.perform(get("/api/members/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andDo(print());
    }

    @Test
    @DisplayName("GET /api/members/{id} - 존재하지 않는 회원 조회 시 400 에러")
    void findById_notFound() throws Exception {
        // given
        given(memberService.findById(999L))
                .willThrow(new IllegalArgumentException("회원을 찾을 수 없습니다: 999"));

        // when & then
        mockMvc.perform(get("/api/members/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("회원을 찾을 수 없습니다: 999"))
                .andDo(print());
    }

    @Test
    @DisplayName("GET /api/members - 전체 조회 성공")
    void findAll_success() throws Exception {
        // given
        MemberResponse response2 = MemberResponse.builder()
                .id(2L)
                .email("user2@example.com")
                .name("사용자2")
                .point(2000)
                .createdAt(LocalDateTime.now())
                .build();

        given(memberService.findAll())
                .willReturn(List.of(sampleResponse, response2));

        // when & then
        mockMvc.perform(get("/api/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].email").value("test@example.com"))
                .andExpect(jsonPath("$[1].email").value("user2@example.com"))
                .andDo(print());
    }

    @Test
    @DisplayName("GET /api/members - 빈 목록")
    void findAll_empty() throws Exception {
        // given
        given(memberService.findAll()).willReturn(List.of());

        // when & then
        mockMvc.perform(get("/api/members"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0))
                .andDo(print());
    }

    // =========================================
    // 포인트 충전 API 테스트
    // =========================================

    @Test
    @DisplayName("PATCH /api/members/{id}/points - 포인트 충전 성공")
    void addPoint_success() throws Exception {
        // given
        MemberResponse updatedResponse = MemberResponse.builder()
                .id(1L)
                .email("test@example.com")
                .name("테스터")
                .point(1500)
                .createdAt(LocalDateTime.now())
                .build();

        given(memberService.addPoint(1L, 500)).willReturn(updatedResponse);

        // when & then
        mockMvc.perform(patch("/api/members/1/points")
                        .param("amount", "500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.point").value(1500))
                .andDo(print());
    }

    // =========================================
    // 회원 삭제 API 테스트
    // =========================================

    @Test
    @DisplayName("DELETE /api/members/{id} - 삭제 성공")
    void delete_success() throws Exception {
        // given
        willDoNothing().given(memberService).delete(1L);

        // when & then
        mockMvc.perform(delete("/api/members/1"))
                .andExpect(status().isNoContent())
                .andDo(print());

        then(memberService).should().delete(1L);
    }

    @Test
    @DisplayName("DELETE /api/members/{id} - 존재하지 않는 회원 삭제 시 400 에러")
    void delete_notFound() throws Exception {
        // given
        willThrow(new IllegalArgumentException("회원을 찾을 수 없습니다: 999"))
                .given(memberService).delete(999L);

        // when & then
        mockMvc.perform(delete("/api/members/999"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("회원을 찾을 수 없습니다: 999"))
                .andDo(print());
    }
}
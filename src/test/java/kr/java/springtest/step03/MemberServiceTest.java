package kr.java.springtest.step03;

import kr.java.springtest.model.dto.MemberRequest;
import kr.java.springtest.model.dto.MemberResponse;
import kr.java.springtest.model.entity.Member;
import kr.java.springtest.model.repository.MemberRepository;
import kr.java.springtest.service.MemberService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.*;

// 3-1
/**
 * Service 계층 단위 테스트
 *
 * Mockito를 사용하여 Repository를 가짜 객체로 대체
 * 실제 DB 없이 비즈니스 로직만 검증
 */
@ExtendWith(MockitoExtension.class)  // Mockito 기능 활성화
class MemberServiceTest {

    @Mock  // 가짜 Repository 객체 생성
    private MemberRepository memberRepository;

    @InjectMocks  // Mock을 주입받아 생성될 실제 테스트 대상
    private MemberService memberService;

    // 테스트에서 재사용할 샘플 데이터
    private Member sampleMember;
    private MemberRequest sampleRequest;

    @BeforeEach
    void setUp() {
        // 샘플 회원 (저장된 상태 가정)
        sampleMember = Member.builder()
                .email("test@example.com")
                .name("테스터")
                .point(1000)
                .build();

        // ID를 직접 설정할 수 없으므로 Reflection 사용 (테스트 목적)
        ReflectionTestUtils.setField(sampleMember, "id", 1L);

        // 샘플 요청
        sampleRequest = MemberRequest.builder()
                .email("test@example.com")
                .name("테스터")
                .build();
    }

    // =========================================
    // 회원 가입 테스트
    // =========================================

    @Test
    @DisplayName("회원 가입 성공")
    void register_success() {
        // given: Mock 동작 정의
        // existsByEmail() 호출 시 false 반환 (중복 없음)
        given(memberRepository.existsByEmail(anyString()))
                .willReturn(false);

        // save() 호출 시 샘플 회원 반환
        given(memberRepository.save(any(Member.class)))
                .willReturn(sampleMember);

        // when: 실제 메서드 호출
        MemberResponse response = memberService.register(sampleRequest);

        // then: 결과 검증
        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("test@example.com");
        assertThat(response.getName()).isEqualTo("테스터");

        // verify: Repository 메서드가 호출되었는지 확인
        then(memberRepository).should().existsByEmail("test@example.com");
        then(memberRepository).should().save(any(Member.class));
    }

    @Test
    @DisplayName("이메일 중복 시 예외 발생")
    void register_duplicateEmail_throwsException() {
        // given: 이미 존재하는 이메일
        given(memberRepository.existsByEmail("test@example.com"))
                .willReturn(true);

        // when & then: 예외 발생 검증
        assertThatThrownBy(() -> memberService.register(sampleRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("이미 사용 중인 이메일");

        // verify: save()는 호출되지 않아야 함
        then(memberRepository).should(never()).save(any(Member.class));
    }

    // =========================================
    // 회원 조회 테스트
    // =========================================

    @Test
    @DisplayName("ID로 회원 조회 성공")
    void findById_success() {
        // given
        given(memberRepository.findById(1L))
                .willReturn(Optional.of(sampleMember));

        // when
        MemberResponse response = memberService.findById(1L);

        // then
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("존재하지 않는 ID로 조회 시 예외 발생")
    void findById_notFound_throwsException() {
        // given: 빈 Optional 반환
        given(memberRepository.findById(999L))
                .willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> memberService.findById(999L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("회원을 찾을 수 없습니다");
    }

    @Test
    @DisplayName("이메일로 회원 조회 성공")
    void findByEmail_success() {
        // given
        given(memberRepository.findByEmail("test@example.com"))
                .willReturn(Optional.of(sampleMember));

        // when
        MemberResponse response = memberService.findByEmail("test@example.com");

        // then
        assertThat(response.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("전체 회원 조회")
    void findAll_success() {
        // given: 여러 회원 목록 반환
        Member member2 = Member.builder()
                .email("user2@example.com")
                .name("사용자2")
                .build();
        ReflectionTestUtils.setField(member2, "id", 2L);

        given(memberRepository.findAll())
                .willReturn(List.of(sampleMember, member2));

        // when
        List<MemberResponse> responses = memberService.findAll();

        // then
        assertThat(responses).hasSize(2);
        assertThat(responses)
                .extracting(MemberResponse::getEmail)
                .containsExactly("test@example.com", "user2@example.com");
    }

    // =========================================
    // 포인트 충전 테스트
    // =========================================

    @Test
    @DisplayName("포인트 충전 성공")
    void addPoint_success() {
        // given: 초기 포인트 1000
        given(memberRepository.findById(1L))
                .willReturn(Optional.of(sampleMember));

        // when: 500 포인트 충전
        MemberResponse response = memberService.addPoint(1L, 500);

        // then: 1000 + 500 = 1500
        assertThat(response.getPoint()).isEqualTo(1500);
    }

    @Test
    @DisplayName("음수 포인트 충전 시 예외 발생")
    void addPoint_negativeAmount_throwsException() {
        // given
        given(memberRepository.findById(1L))
                .willReturn(Optional.of(sampleMember));

        // when & then
        assertThatThrownBy(() -> memberService.addPoint(1L, -100))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("0 이상");
    }

    // =========================================
    // 회원 삭제 테스트
    // =========================================

    @Test
    @DisplayName("회원 삭제 성공")
    void delete_success() {
        // given
        given(memberRepository.existsById(1L))
                .willReturn(true);

        // when
        memberService.delete(1L);

        // then: deleteById가 호출되었는지 검증
        then(memberRepository).should().deleteById(1L);
    }

    @Test
    @DisplayName("존재하지 않는 회원 삭제 시 예외 발생")
    void delete_notFound_throwsException() {
        // given
        given(memberRepository.existsById(999L))
                .willReturn(false);

        // when & then
        assertThatThrownBy(() -> memberService.delete(999L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("회원을 찾을 수 없습니다");

        // deleteById는 호출되지 않아야 함
        then(memberRepository).should(never()).deleteById(anyLong());
    }

    // =========================================
    // Mockito 고급 기능
    // =========================================

    @Test
    @DisplayName("ArgumentCaptor로 저장된 객체 검증")
    void register_captureArgument() {
        // given
        given(memberRepository.existsByEmail(anyString())).willReturn(false);
        given(memberRepository.save(any(Member.class))).willReturn(sampleMember);

        // ArgumentCaptor: save()에 전달된 인자를 캡처
        ArgumentCaptor<Member> captor = ArgumentCaptor.forClass(Member.class);

        // when
        memberService.register(sampleRequest);

        // then: 캡처된 인자 검증
        then(memberRepository).should().save(captor.capture());
        Member capturedMember = captor.getValue();

        assertThat(capturedMember.getEmail()).isEqualTo("test@example.com");
        assertThat(capturedMember.getName()).isEqualTo("테스터");
        assertThat(capturedMember.getPoint()).isEqualTo(0);  // 초기값
    }

    @Test
    @DisplayName("호출 횟수 검증")
    void verifyCallCount() {
        // given
        given(memberRepository.findAll()).willReturn(List.of(sampleMember));

        // when: 3번 호출
        memberService.findAll();
        memberService.findAll();
        memberService.findAll();

        // then: 정확히 3번 호출되었는지 검증
        then(memberRepository).should(times(3)).findAll();
    }
}

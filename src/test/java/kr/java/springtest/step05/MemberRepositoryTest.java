package kr.java.springtest.step05;

// 5

import kr.java.springtest.model.entity.Member;
import kr.java.springtest.model.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * Repository 계층 테스트
 *
 * @DataJpaTest: JPA 관련 Bean만 로딩 (Entity, Repository)
 * 자동으로 H2 인메모리 DB 사용
 * 각 테스트 후 자동 롤백
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")  // application-test.yml 사용
class MemberRepositoryTest {

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private TestEntityManager em;  // 테스트용 EntityManager

    // =========================================
    // 기본 CRUD 테스트
    // =========================================

    @Test
    @DisplayName("회원 저장 및 조회")
    void save_and_find() {
        // given: 새 회원 생성
        Member member = Member.builder()
                .email("test@example.com")
                .name("테스터")
                .build();

        // when: 저장
        Member saved = memberRepository.save(member);

        // 영속성 컨텍스트 초기화 (실제 DB 조회 강제)
        em.flush();
        em.clear();

        // then: ID로 조회
        Member found = memberRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getEmail()).isEqualTo("test@example.com");
        assertThat(found.getName()).isEqualTo("테스터");
        assertThat(found.getPoint()).isEqualTo(0);  // 기본값
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("회원 삭제")
    void delete() {
        // given: 저장된 회원
        Member member = memberRepository.save(
                Member.builder()
                        .email("delete@example.com")
                        .name("삭제대상")
                        .build()
        );
        Long id = member.getId();

        // when: 삭제
        memberRepository.deleteById(id);
        em.flush();
        em.clear();

        // then: 조회 불가
        Optional<Member> found = memberRepository.findById(id);
        assertThat(found).isEmpty();
    }

    // =========================================
    // Query Method 테스트
    // =========================================

    @Test
    @DisplayName("이메일로 회원 조회 - 존재하는 경우")
    void findByEmail_exists() {
        // given
        memberRepository.save(
                Member.builder()
                        .email("find@example.com")
                        .name("찾을회원")
                        .build()
        );
        em.flush();
        em.clear();

        // when
        Optional<Member> found = memberRepository.findByEmail("find@example.com");

        // then
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("찾을회원");
    }

    @Test
    @DisplayName("이메일로 회원 조회 - 존재하지 않는 경우")
    void findByEmail_notExists() {
        // when
        Optional<Member> found = memberRepository.findByEmail("notfound@example.com");

        // then
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("이메일 존재 여부 확인")
    void existsByEmail() {
        // given
        memberRepository.save(
                Member.builder()
                        .email("exists@example.com")
                        .name("존재함")
                        .build()
        );

        // when & then
        assertThat(memberRepository.existsByEmail("exists@example.com")).isTrue();
        assertThat(memberRepository.existsByEmail("notexists@example.com")).isFalse();
    }

    @Test
    @DisplayName("특정 포인트 이상인 회원 조회")
    void findByPointGreaterThanEqual() {
        // given: 다양한 포인트를 가진 회원들
        memberRepository.save(Member.builder()
                .email("bronze@example.com").name("브론즈").point(500).build());
        memberRepository.save(Member.builder()
                .email("silver@example.com").name("실버").point(5000).build());
        memberRepository.save(Member.builder()
                .email("gold@example.com").name("골드").point(15000).build());
        em.flush();
        em.clear();

        // when: 5000 포인트 이상
        List<Member> members = memberRepository.findByPointGreaterThanEqual(5000);

        // then: 실버, 골드만 조회
        assertThat(members).hasSize(2);
        assertThat(members)
                .extracting(Member::getName)
                .containsExactlyInAnyOrder("실버", "골드");
    }

    // =========================================
    // 제약조건 테스트
    // =========================================

    @Test
    @DisplayName("이메일 중복 저장 시 예외 발생")
    void save_duplicateEmail_throwsException() {
        // given: 첫 번째 회원 저장
        memberRepository.save(
                Member.builder()
                        .email("duplicate@example.com")
                        .name("첫번째")
                        .build()
        );
        em.flush();

        // when: 같은 이메일로 두 번째 회원 저장 시도
        Member duplicate = Member.builder()
                .email("duplicate@example.com")
                .name("두번째")
                .build();

        // then: 예외 발생 (Unique 제약조건 위반)
        assertThatThrownBy(() -> {
            memberRepository.save(duplicate);
            em.flush();  // 실제 INSERT 실행
        }).isInstanceOf(DataIntegrityViolationException.class);
    }

    // =========================================
    // 엔티티 업데이트 테스트
    // =========================================

    @Test
    @DisplayName("회원 정보 수정")
    void update() {
        // given
        Member member = memberRepository.save(
                Member.builder()
                        .email("update@example.com")
                        .name("수정전")
                        .point(1000)
                        .build()
        );
        em.flush();
        em.clear();

        // when: Dirty Checking으로 업데이트
        Member found = memberRepository.findById(member.getId()).orElseThrow();
        found.changeName("수정후");
        found.addPoint(500);
        em.flush();
        em.clear();

        // then
        Member updated = memberRepository.findById(member.getId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("수정후");
        assertThat(updated.getPoint()).isEqualTo(1500);
    }

    // =========================================
    // 전체 조회 테스트
    // =========================================

    @Test
    @DisplayName("전체 회원 조회")
    void findAll() {
        // given
        memberRepository.save(Member.builder()
                .email("user1@example.com").name("사용자1").build());
        memberRepository.save(Member.builder()
                .email("user2@example.com").name("사용자2").build());
        memberRepository.save(Member.builder()
                .email("user3@example.com").name("사용자3").build());

        // when
        List<Member> members = memberRepository.findAll();

        // then
        assertThat(members).hasSize(3);
    }

    @Test
    @DisplayName("회원 수 조회")
    void count() {
        // given
        memberRepository.save(Member.builder()
                .email("count1@example.com").name("카운트1").build());
        memberRepository.save(Member.builder()
                .email("count2@example.com").name("카운트2").build());

        // when
        long count = memberRepository.count();

        // then
        assertThat(count).isEqualTo(2);
    }
}
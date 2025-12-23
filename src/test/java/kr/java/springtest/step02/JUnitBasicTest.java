package kr.java.springtest.step02;

import org.junit.jupiter.api.*;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 2-2
/**
 * JUnit5 기본 문법 학습
 *
 * Spring 없이 JUnit5 기능만 사용
 * 테스트 생명주기와 기본 Assertion 학습
 */
class JUnitBasicTest {

    // 테스트 간 공유되는 데이터 (주의: 테스트 간 독립성 유지 필요)
    private List<String> testList;

    // 모든 테스트 전에 한 번 실행 (static 필수)
    @BeforeAll
    static void beforeAll() {
        System.out.println("=== 테스트 클래스 시작 ===");
    }

    // 모든 테스트 후에 한 번 실행 (static 필수)
    @AfterAll
    static void afterAll() {
        System.out.println("=== 테스트 클래스 종료 ===");
    }

    // 각 테스트 전에 실행
    @BeforeEach
    void setUp() {
        System.out.println("테스트 준비");
        testList = new ArrayList<>();
    }

    // 각 테스트 후에 실행
    @AfterEach
    void tearDown() {
        System.out.println("테스트 정리");
        testList.clear();
    }

    @Test
    @DisplayName("기본 assertEquals 테스트")
    void basicAssertion() {
        // given
        int a = 1;
        int b = 2;

        // when
        int result = a + b;

        // then: JUnit5 기본 assertion
        assertEquals(3, result);
    }

    @Test
    @DisplayName("AssertJ를 사용한 가독성 좋은 테스트")
    void assertJTest() {
        // given
        String actual = "Hello Spring Test";

        // then: AssertJ의 fluent API
        assertThat(actual)
                .isNotNull()                      // null이 아님
                .startsWith("Hello")              // "Hello"로 시작
                .contains("Spring")               // "Spring" 포함
                .endsWith("Test")                 // "Test"로 끝남
                .hasSize(17);                     // 길이가 17
    }

    @Test
    @DisplayName("컬렉션 테스트")
    void collectionTest() {
        // given
        testList.add("apple");
        testList.add("banana");
        testList.add("cherry");

        // then
        assertThat(testList)
                .hasSize(3)                       // 크기가 3
                .contains("apple", "banana")      // apple, banana 포함
                .doesNotContain("grape")          // grape 미포함
                .containsExactly("apple", "banana", "cherry");  // 순서까지 일치
    }

    @Test
    @DisplayName("예외 테스트 - assertThrows")
    void exceptionTest_junitStyle() {
        // given
        List<String> emptyList = List.of();

        // when & then: JUnit5 스타일
        assertThrows(IndexOutOfBoundsException.class, () -> {
            emptyList.get(0);
        });
    }

    @Test
    @DisplayName("예외 테스트 - AssertJ 스타일")
    void exceptionTest_assertJStyle() {
        // given
        List<String> emptyList = List.of();

        // when & then: AssertJ 스타일 (더 상세한 검증 가능)
        assertThatThrownBy(() -> emptyList.get(0))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    @Disabled("이 테스트는 건너뜁니다 - 데모용")
    @DisplayName("비활성화된 테스트")
    void disabledTest() {
        // 이 테스트는 실행되지 않음
        fail("이 코드는 실행되면 안 됨");
    }
}
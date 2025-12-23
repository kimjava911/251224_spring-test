package kr.java.springtest.step01;

import kr.java.springtest.util.PointCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * TDD 실습: 순수 Java 테스트
 *
 * Spring 없이 JUnit5 + AssertJ만 사용
 * 테스트 → 구현 → 리팩토링 사이클 체험
 */

// 1
class PointCalculatorTest {

    // 테스트 대상 객체
    private PointCalculator calculator;

    // 각 테스트 실행 전에 새로운 객체 생성
    @BeforeEach
    void setUp() {
        calculator = new PointCalculator();
    }

    // =========================================
    // 포인트 적립 계산 테스트
    // =========================================

    @Test
    @DisplayName("BRONZE 등급은 1% 적립된다")
    void earnPoint_bronze() {
        // given: 결제 금액 10,000원, BRONZE 등급
        int paymentAmount = 10_000;
        String grade = "BRONZE";

        // when: 적립 포인트 계산
        int earnPoint = calculator.calculateEarnPoint(paymentAmount, grade);

        // then: 1% = 100 포인트
        // import static org.assertj.core.api.Assertions.*;
        assertThat(earnPoint).isEqualTo(100);
    }

    @Test
    @DisplayName("SILVER 등급은 3% 적립된다")
    void earnPoint_silver() {
        // given
        int paymentAmount = 10_000;
        String grade = "SILVER";

        // when
        int earnPoint = calculator.calculateEarnPoint(paymentAmount, grade);

        // then: 3% = 300 포인트
        assertThat(earnPoint).isEqualTo(300);
    }

    @Test
    @DisplayName("GOLD 등급은 5% 적립된다")
    void earnPoint_gold() {
        // given
        int paymentAmount = 10_000;
        String grade = "GOLD";

        // when
        int earnPoint = calculator.calculateEarnPoint(paymentAmount, grade);

        // then: 5% = 500 포인트
        assertThat(earnPoint).isEqualTo(500);
    }

    @Test
    @DisplayName("결제 금액이 음수이면 예외가 발생한다")
    void earnPoint_negativeAmount_throwsException() {
        // given: 음수 금액
        int paymentAmount = -1000;
        String grade = "BRONZE";

        // when & then: 예외 발생 확인
        assertThatThrownBy(() -> calculator.calculateEarnPoint(paymentAmount, grade))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("0 이상");
    }

    @Test
    @DisplayName("알 수 없는 등급이면 예외가 발생한다")
    void earnPoint_unknownGrade_throwsException() {
        // given
        int paymentAmount = 10_000;
        String grade = "DIAMOND";  // 존재하지 않는 등급

        // when & then
        assertThatThrownBy(() -> calculator.calculateEarnPoint(paymentAmount, grade))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("알 수 없는 등급");
    }

    // =========================================
    // 등급 결정 테스트
    // =========================================

    @Test
    @DisplayName("포인트가 10,000 미만이면 BRONZE")
    void determineGrade_bronze() {
        // given
        int totalPoint = 9_999;

        // when
        String grade = calculator.determineGrade(totalPoint);

        // then
        assertThat(grade).isEqualTo("BRONZE");
    }

    @Test
    @DisplayName("포인트가 10,000 이상 100,000 미만이면 SILVER")
    void determineGrade_silver() {
        // given
        int totalPoint = 50_000;

        // when
        String grade = calculator.determineGrade(totalPoint);

        // then
        assertThat(grade).isEqualTo("SILVER");
    }

    @Test
    @DisplayName("포인트가 100,000 이상이면 GOLD")
    void determineGrade_gold() {
        // given
        int totalPoint = 100_000;

        // when
        String grade = calculator.determineGrade(totalPoint);

        // then
        assertThat(grade).isEqualTo("GOLD");
    }

    // =========================================
    // 경계값 테스트 (Edge Case)
    // =========================================

    @Test
    @DisplayName("결제 금액이 0원이면 적립 포인트도 0")
    void earnPoint_zeroAmount() {
        // given
        int paymentAmount = 0;

        // when
        int earnPoint = calculator.calculateEarnPoint(paymentAmount, "GOLD");

        // then
        assertThat(earnPoint).isZero();
    }

    @Test
    @DisplayName("등급 경계값: 정확히 10,000 포인트면 SILVER")
    void determineGrade_exactlySilverThreshold() {
        // given: 정확히 경계값
        int totalPoint = 10_000;

        // when
        String grade = calculator.determineGrade(totalPoint);

        // then: 경계값 포함이므로 SILVER
        assertThat(grade).isEqualTo("SILVER");
    }

    @Test
    @DisplayName("등급은 대소문자 구분 없이 동작한다")
    void earnPoint_caseInsensitive() {
        // given: 소문자 등급
        int paymentAmount = 10_000;

        // when & then: 소문자도 정상 동작
        assertThat(calculator.calculateEarnPoint(paymentAmount, "bronze")).isEqualTo(100);
        assertThat(calculator.calculateEarnPoint(paymentAmount, "Bronze")).isEqualTo(100);
        assertThat(calculator.calculateEarnPoint(paymentAmount, "BRONZE")).isEqualTo(100);
    }
}
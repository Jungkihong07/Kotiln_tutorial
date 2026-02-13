package com.example.demo.interpo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class ValMutabilityJavaTest {

    @Test
    @DisplayName("Java final — Kotlin val과 동일하게 참조만 불변")
    public void finalObjectInternalMutation() {
        // given
        final MutableUser user = new MutableUser("홍길동", 10, "peter");

        // var 프로퍼티는 setter로 변경 가능
        user.setAge(25);
        assertThat(user.getAge()).isEqualTo(25);
        user.setName("정기홍");
        assertThat(user.getName()).isEqualTo("정기홍");

        // val 프로퍼티(nickname)는 setter가 생성되지 않음
        // user.setNickname("test");  // 컴파일 에러! setter 없음

        // final 참조 재할당 불가
        // user = new MutableUser("민수", 30, "other");  // 컴파일 에러!
    }
}

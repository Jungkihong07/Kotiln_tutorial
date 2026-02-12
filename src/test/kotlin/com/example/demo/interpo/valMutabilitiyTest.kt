package com.example.demo.interpo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.assertThrows
import kotlin.test.Test

class valMutabilitiyTest {
    @Test
    @DisplayName("val이라 선언된 객체여도 내부 객체가 var 이라면 변경 가능")
    fun test1() {
        // given
        val user = MutableUser("홍길동", 10, "peter")

        // var 이라고 선언된 내부 객체는 변경이 가능함.
        user.age = 25
        assertThat(user.age).isEqualTo(25)
        user.name = "정기홍"
        assertThat(user.name).isEqualTo("정기홍")
    }

    @Test
    @DisplayName("val이라 선언된 객체이며 내부 객체가 val이라면 변경 불가능")
    fun test2() {
        val user = MutableUser("홍길동", 10, "peter")
        // 해당 과정은 컴파일 단계에서 오류가 남.
//        user.nickname="정기홍"
    }
}
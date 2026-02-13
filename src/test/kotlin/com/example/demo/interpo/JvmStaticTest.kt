package com.example.demo.interpo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class JvmStaticTest {

    @Test
    @DisplayName("companion object 메서드 — Kotlin에서는 동일하게 호출")
    fun companionObjectMethodCall() {
        // given
        // @JvmStatic 유무와 관계없이 동일한 문법
        val id1 = IdGenerator.withoutAnnotation()
        val id2 = IdGenerator.withAnnotation()

        // then
        assertThat(id1).isNotNull()
        assertThat(id2).isNotNull()
        assertThat(id1).isNotEqualTo(id2)
    }
}

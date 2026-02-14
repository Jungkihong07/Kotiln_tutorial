package com.example.demo.interpo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class JvmFieldTest {

    @Test
    @DisplayName("companion object 프로퍼티 — Kotlin에서는 동일하게 접근")
    fun companionObjectFieldAccess() {
        // @JvmField, const 유무와 관계없이 동일한 문법
        assertThat(AppConstants.WITHOUT_ANNOTATION).isEqualTo("without")
        assertThat(AppConstants.WITH_ANNOTATION).isEqualTo("with")
        assertThat(AppConstants.COMPILE_TIME_CONST).isEqualTo("const")
    }
}

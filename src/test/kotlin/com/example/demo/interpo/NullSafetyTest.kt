package com.example.demo.interpo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.assertThrows
import kotlin.test.Test

class NullSafetyTest {

    @Test
    @DisplayName("NullSafetyException 확인하기 - Exception 유발")
    fun NullSafetyTest() {
        // given
        val user = JavaUser(null)
        assertThrows<NullPointerException> {
            user.name.length
        }
    }

    @Test
    @DisplayName("NullSafetyException 확인하기 - exception 유발 방지")
    fun NullSafetyTest2() {
        // given
        val user = JavaUser(null)
        //when
        val name: String? = user?.name
        val length = name?.length ?: "noting"
        //then
        assertThat(length).isEqualTo("noting")

    }


}
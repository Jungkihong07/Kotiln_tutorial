package com.example.demo.interpo

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

class DataClassTest {

    @Test
    @DisplayName("kotlin에서 data class 활용")
    fun test1() {
        // given
        val product = Product(1L, "키보드", 50000)

        // toString 자동 생성
        assertThat(product.toString()).isEqualTo("Product(id=1, name=키보드, price=50000)")

        // equals 자동 생성
        assertThat(product).isEqualTo(Product(1L, "키보드", 50000))

        // copy — 원하는 필드만 변경, 나머지 유지
        val copyItem = product.copy(price = 25000)
        assertThat(copyItem.price).isEqualTo(25000)
        assertThat(copyItem.id).isEqualTo(product.id)

    }
}
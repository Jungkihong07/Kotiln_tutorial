package com.example.demo.interpo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class JavaDataClassTest {

    @Test
    @DisplayName("Java에서 data class 활용")
    public void test1() {
        // given
        Product product = new Product(1L, "키보드", 50000);

        // getter는 정상 동작
        assertThat(product.getName()).isEqualTo("키보드");

        // copy() — 모든 파라미터를 다 넘겨야 함 (default parameter 미지원)
        Product copyItem = product.copy(1L, "마우스", 30000);
        assertThat(copyItem.getName()).isEqualTo("마우스");

    }
}

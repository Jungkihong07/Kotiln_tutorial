package com.example.demo.interpo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

public class DataClassTest {
    @Test
    @DisplayName("Java에서 data class 활용")
    public void Test1(){
        // given
        Product product = new Product(1L, "키보드", 50000);

        // when
        String productName = product.getName();

        // then
        Asert

    }
}

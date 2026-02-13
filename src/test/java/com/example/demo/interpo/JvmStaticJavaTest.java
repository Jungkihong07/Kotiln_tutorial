package com.example.demo.interpo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class JvmStaticJavaTest {

    @Test
    @DisplayName("@JvmStatic 없음 — Companion을 거쳐야 함")
    public void withoutJvmStatic() {
        // Companion 인스턴스를 통해 호출해야 함
        String id = IdGenerator.Companion.withoutAnnotation();
        assertThat(id).isNotNull();
    }

    @Test
    @DisplayName("@JvmStatic 있음 — 일반 정적 메서드처럼 직접 호출")
    public void withJvmStatic() {
        // @JvmStatic 덕분에 직접 호출 가능
        String id = IdGenerator.withAnnotation();
        assertThat(id).isNotNull();
    }
}

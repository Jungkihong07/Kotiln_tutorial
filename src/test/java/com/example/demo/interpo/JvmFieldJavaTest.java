package com.example.demo.interpo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class JvmFieldJavaTest {

    @Test
    @DisplayName("val (어노테이션 없음) — Companion getter로 접근")
    public void withoutJvmField() {
        // getter를 통해 접근해야 함
        assertThat(AppConstants.Companion.getWITHOUT_ANNOTATION()).isEqualTo("without");
    }

    @Test
    @DisplayName("@JvmField — 필드 직접 접근")
    public void withJvmField() {
        // @JvmField 덕분에 정적 필드처럼 접근
        assertThat(AppConstants.WITH_ANNOTATION).isEqualTo("with");
    }

    @Test
    @DisplayName("const val — 컴파일 타임 상수, 필드 직접 접근")
    public void constVal() {
        // const는 자동으로 Java 정적 필드가 됨
        assertThat(AppConstants.COMPILE_TIME_CONST).isEqualTo("const");
    }
}

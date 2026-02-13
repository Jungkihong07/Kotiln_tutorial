package com.example.demo.interpo

class AppConstants {
    companion object {
        val WITHOUT_ANNOTATION = "without"

        @JvmField
        val WITH_ANNOTATION = "with"

        // const는 컴파일 타임 상수 — 자동으로 Java 정적 필드가 됨
        const val COMPILE_TIME_CONST = "const"
    }
}

package com.example.demo.interpo

class IdGenerator {
    companion object {
        fun withoutAnnotation(): String = java.util.UUID.randomUUID().toString()

        @JvmStatic
        fun withAnnotation(): String = java.util.UUID.randomUUID().toString()
    }
}

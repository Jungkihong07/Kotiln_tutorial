package com.example.demo.interpo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;

import static org.junit.jupiter.api.Assertions.assertThrows;

public class ThrowsJavaTest {

    @Test
    @DisplayName("@Throws 없는 함수 — Java에서 unchecked처럼 동작")
    public void readFileWithoutThrows() {
        // @Throws가 없으면 Java 컴파일러는 checked exception을 인식하지 못함
        // IDE가 "Exception is never thrown" 경고를 표시함
        assertThrows(FileNotFoundException.class, () -> {
            FileReaderKt.readFile("없는파일.txt");
        });
    }

    @Test
    @DisplayName("@Throws 있는 함수 — Java에서 checked exception으로 인식")
    public void readFileSafeWithThrows() throws FileNotFoundException {
        // @Throws 덕분에 Java 컴파일러가 checked exception으로 인식
        // try-catch 또는 throws 선언 가능
        assertThrows(FileNotFoundException.class, () -> {
            FileReaderKt.readFileSafe("없는파일.txt");
        });
    }
}

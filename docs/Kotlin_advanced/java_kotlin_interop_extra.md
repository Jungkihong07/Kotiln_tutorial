# Java-Kotlin Interop — 추가 주제

`java_kotlin_interop.md`에서 분리한 주제들. 학습 목표 (val 내부 변경, 빡구 키워드, 예외 처리 차이)와 직접 관련은 적지만 참고할 만한 내용.

---

## @JvmOverloads — 기본 파라미터 호환

Kotlin 기본 파라미터(default parameter)는 Java에서 안 먹힘.
`@JvmOverloads` 붙이면 Java용 오버로드 메서드를 알아서 만들어 줌.

### Kotlin 함수 및 클래스 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/Greeting.kt
@JvmOverloads
fun greet(name: String, greeting: String = "안녕하세요", punctuation: String = "!") : String {
    return "$greeting, $name$punctuation"
}

data class NotificationConfig @JvmOverloads constructor(
    val title: String,
    val message: String = "기본 메시지",
    val priority: Int = 0
)
```

### 실습 3-1: Kotlin 테스트 — 기본 파라미터로 간결한 호출

```kotlin
// src/test/kotlin/com/example/demo/interpo/JvmOverloadsTest.kt
class JvmOverloadsTest {

    @Test
    @DisplayName("기본 파라미터 - 전체 인자 전달")
    fun greetWithAllArgs() {
        assertThat(greet("철수", "하이", "~")).isEqualTo("하이, 철수~")
    }

    @Test
    @DisplayName("기본 파라미터 - 일부 생략")
    fun greetWithDefaultArgs() {
        // Kotlin에서는 기본 파라미터 덕분에 생략 가능
        assertThat(greet("철수")).isEqualTo("안녕하세요, 철수!")
        assertThat(greet("철수", "하이")).isEqualTo("하이, 철수!")
    }

    @Test
    @DisplayName("@JvmOverloads 생성자 - 기본값 동작 확인")
    fun notificationConfigDefaultArgs() {
        // given
        val config = NotificationConfig("알림")
        // then
        assertThat(config.message).isEqualTo("기본 메시지")
        assertThat(config.priority).isEqualTo(0)
    }
}
```

### 실습 3-2: Java 테스트 — @JvmOverloads 덕분에 오버로드 호출 가능

```java
// src/test/java/com/example/demo/interpo/JvmOverloadsJavaTest.java
public class JvmOverloadsJavaTest {

    @Test
    @DisplayName("@JvmOverloads — Java에서 오버로드 메서드 자동 생성 확인")
    public void greetOverloads() {
        // @JvmOverloads 덕분에 Java에서도 인자 생략 가능
        assertThat(GreetingKt.greet("철수")).isEqualTo("안녕하세요, 철수!");
        assertThat(GreetingKt.greet("철수", "하이")).isEqualTo("하이, 철수!");
        assertThat(GreetingKt.greet("철수", "하이", "~")).isEqualTo("하이, 철수~");
        // @JvmOverloads 없었다면 3개 인자 버전만 호출 가능
    }

    @Test
    @DisplayName("@JvmOverloads 생성자 — Java에서 다양한 생성자 사용")
    public void notificationConfigOverloads() {
        // @JvmOverloads 덕분에 여러 생성자가 자동 생성됨
        NotificationConfig config1 = new NotificationConfig("알림");
        NotificationConfig config2 = new NotificationConfig("알림", "내용");
        NotificationConfig config3 = new NotificationConfig("알림", "내용", 1);

        assertThat(config1.getMessage()).isEqualTo("기본 메시지");
        assertThat(config2.getMessage()).isEqualTo("내용");
        assertThat(config3.getPriority()).isEqualTo(1);
    }
}
```

> **차이점**: Kotlin은 `greet("철수")`가 기본 파라미터로 바로 동작. Java는 `@JvmOverloads`가 없으면 `greet("철수", "안녕하세요", "!")` 전체를 넘겨야 컴파일됨.

### 정리

- Spring Controller 매핑 메서드, 엔티티 생성자 같이 Java 프레임워크가 호출하는 코드에 특히 유용함.
- 오버로드는 왼쪽부터 순서대로 생성됨 — 중간 파라미터만 생략하는 것은 불가능.

---

## SAM Conversion 차이 — Kotlin 인터페이스 vs Java 인터페이스

SAM Conversion은 **Java 인터페이스**에만 자동 적용됨.
Kotlin에서 정의한 인터페이스에 SAM Conversion을 적용하려면 `fun interface`로 선언해야 함.

### Java / Kotlin 인터페이스 정의

```java
// src/main/java/com/example/demo/interpo/JavaCallback.java
@FunctionalInterface
public interface JavaCallback {
    void onResult(String result);
}
```

```kotlin
// src/main/kotlin/com/example/demo/interpo/KotlinCallbacks.kt
interface KotlinCallback {
    fun onResult(result: String)
}

fun interface KotlinFunCallback {
    fun onResult(result: String)
}
```

### 실습 6-1: Kotlin 테스트 — SAM Conversion 3가지 비교

```kotlin
// src/test/kotlin/com/example/demo/interpo/SamConversionTest.kt
class SamConversionTest {

    @Test
    @DisplayName("Java 인터페이스 — SAM Conversion으로 람다 전달")
    fun javaInterfaceSamConversion() {
        // given
        var result = ""
        val callback = JavaCallback { result = it }
        // when
        callback.onResult("성공")
        // then
        assertThat(result).isEqualTo("성공")
    }

    @Test
    @DisplayName("Kotlin fun interface — SAM Conversion 가능")
    fun kotlinFunInterfaceSamConversion() {
        // given
        var result = ""
        val callback = KotlinFunCallback { result = it }
        // when
        callback.onResult("성공")
        // then
        assertThat(result).isEqualTo("성공")
    }

    @Test
    @DisplayName("Kotlin interface (fun 없음) — 익명 객체 필요")
    fun kotlinInterfaceRequiresAnonymousObject() {
        // given
        var result = ""
        val callback = object : KotlinCallback {
            override fun onResult(resultValue: String) {
                result = resultValue
            }
        }
        // when
        callback.onResult("성공")
        // then
        assertThat(result).isEqualTo("성공")
    }
}
```

### 실습 6-2: Java 테스트 — Java에서의 SAM Conversion 비교

```java
// src/test/java/com/example/demo/interpo/SamConversionJavaTest.java
public class SamConversionJavaTest {

    @Test
    @DisplayName("Java 인터페이스 — 람다로 전달 (Java에서도 동일)")
    public void javaInterfaceLambda() {
        // given
        var result = new String[]{""};
        JavaCallback callback = r -> result[0] = r;
        // when
        callback.onResult("성공");
        // then
        assertThat(result[0]).isEqualTo("성공");
    }

    @Test
    @DisplayName("Kotlin fun interface — Java에서도 람다로 전달 가능")
    public void kotlinFunInterfaceLambda() {
        // given
        var result = new String[]{""};
        KotlinFunCallback callback = r -> result[0] = r;
        // when
        callback.onResult("성공");
        // then
        assertThat(result[0]).isEqualTo("성공");
    }

    @Test
    @DisplayName("Kotlin interface (fun 없음) — Java에서도 람다 가능 (SAM은 Java 컴파일러가 처리)")
    public void kotlinInterfaceLambdaInJava() {
        // given
        var result = new String[]{""};
        // Java에서는 단일 추상 메서드 인터페이스면 fun 여부와 관계없이 람다 가능
        KotlinCallback callback = r -> result[0] = r;
        // when
        callback.onResult("성공");
        // then
        assertThat(result[0]).isEqualTo("성공");
    }
}
```

> **차이점**: Kotlin에서는 `fun interface`만 SAM Conversion 지원, 일반 `interface`는 익명 객체 필요.
> Java에서는 단일 추상 메서드 인터페이스면 `fun` 여부와 관계없이 모두 람다 사용 가능.

### 정리

- `trailing-lambda-sam.md`에서 다뤘던 SAM Conversion은 Java 인터페이스에 대한 것이었음.
- Kotlin 인터페이스에도 같은 걸 쓰고 싶으면 `fun interface`로 선언.

---

## 확장 함수의 Java 호출

Kotlin 확장 함수는 Java에서 **정적 메서드**로 변환됨.
파일명이 클래스명이 되므로 `@file:JvmName`으로 제어할 수 있음.

### Kotlin 확장 함수 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/StringExtensions.kt
@file:JvmName("StringUtils")

package com.example.demo.interpo

fun String.addExclamation(): String = "$this!"

fun String.toSlug(): String =
    this.lowercase()
        .replace(Regex("[^a-z0-9\\s-]"), "")
        .replace(Regex("\\s+"), "-")
        .trim('-')
```

### 실습 8-1: Kotlin 테스트 — 확장 함수를 메서드처럼 호출

```kotlin
// src/test/kotlin/com/example/demo/interpo/ExtensionFunctionTest.kt
class ExtensionFunctionTest {

    @Test
    @DisplayName("addExclamation 확장 함수")
    fun addExclamationTest() {
        // Kotlin에서는 String의 메서드처럼 자연스럽게 호출
        assertThat("hello".addExclamation()).isEqualTo("hello!")
        assertThat("".addExclamation()).isEqualTo("!")
    }

    @Test
    @DisplayName("toSlug 확장 함수")
    fun toSlugTest() {
        assertThat("Hello World 2025".toSlug()).isEqualTo("hello-world-2025")
        assertThat("Kotlin & Java".toSlug()).isEqualTo("kotlin-java")
    }
}
```

### 실습 8-2: Java 테스트 — 확장 함수를 정적 메서드로 호출

```java
// src/test/java/com/example/demo/interpo/ExtensionFunctionJavaTest.java
public class ExtensionFunctionJavaTest {

    @Test
    @DisplayName("확장 함수 — Java에서는 정적 메서드로 호출, receiver가 첫 번째 인자")
    public void extensionFunctionAsStaticMethod() {
        // @file:JvmName("StringUtils") 덕분에 StringUtils로 접근
        // 확장 함수의 receiver(String)가 첫 번째 파라미터가 됨
        assertThat(StringUtils.addExclamation("hello")).isEqualTo("hello!");
        assertThat(StringUtils.toSlug("Hello World 2025")).isEqualTo("hello-world-2025");
    }

    // @file:JvmName이 없었다면:
    // StringExtensionsKt.addExclamation("hello")
}
```

> **차이점**: Kotlin에서는 `"hello".addExclamation()`으로 마치 String 메서드처럼 호출.
> Java에서는 `StringUtils.addExclamation("hello")`로 정적 메서드 + receiver를 첫 번째 인자로 전달.

### 정리

- 확장 함수의 receiver는 Java에서 첫 번째 파라미터가 됨.
- `@file:JvmName`을 쓰면 `파일명Kt` 대신 원하는 클래스명을 지정할 수 있음.

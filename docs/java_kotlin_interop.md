# Java와 Kotlin 함께 쓸 때 주의할 점

Spring Boot 프로젝트에서 Java와 Kotlin을 혼용할 때 자주 마주치는 문제들을 정리함.
각 항목마다 실습 코드를 직접 작성해보면서 차이를 확인할 수 있도록 구성함.

---

## 1. Null Safety — 플랫폼 타입 문제

Kotlin은 null 안전성을 보장하지만, Java 코드에서 넘어오는 값은 **플랫폼 타입(`Type!`)**으로 취급됨.
컴파일러가 null 여부를 알 수 없어서 런타임에 NPE가 발생할 수 있음.

### Java 코드

```java
// src/main/java/com/example/demo/interop/JavaUser.java
public class JavaUser {
    private String name;

    public JavaUser(String name) {
        this.name = name;
    }

    public String getName() {
        return name; // null일 수 있음
    }
}
```

### 실습 1-1: 플랫폼 타입의 위험성 확인 (테스트 코드)

```kotlin
// src/test/kotlin/com/example/demo/interpo/NullSafetyTest.kt
package com.example.demo.interpo

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.assertThrows
import kotlin.test.Test

class NullSafetyTest {

    @Test
    @DisplayName("NullSafety")
    fun NullSafetyTest() {
        // given
        val user = JavaUser(null)
        assertThrows<NullPointerException> {
            user.name.length
        }
    }
}
```

> `assertThrows<NullPointerException>`으로 플랫폼 타입이 실제로 NPE를 발생시키는 것을 검증한다.

### 실습 1-2: 안전하게 처리하기

```kotlin
// nullable 타입으로 받기
val name: String? = user.name
val nameLength = name?.length ?: 0

// 엘비스 연산자로 기본값 지정
val safeName: String = user.name ?: "Unknown"
```

### 핵심 포인트

- Java에서 오는 값은 항상 `nullable`로 간주하는 습관을 들일 것.
- `@Nullable`, `@NotNull` 어노테이션(JSR-305)을 Java 쪽에 붙이면 Kotlin 컴파일러가 인식함.
- 이 프로젝트의 `build.gradle.kts`에 이미 `-Xjsr305=strict` 옵션이 설정되어 있어서, JSR-305 어노테이션이 있으면 컴파일 타임에 잡아줌.

---

## 2. Data Class와 Java 호환성

Kotlin `data class`는 `equals()`, `hashCode()`, `toString()`, `copy()`를 자동 생성하지만,
Java에서 사용할 때 몇 가지 제약이 있음.

### 실습 2-1: Java에서 Kotlin data class 사용

```kotlin
// src/main/kotlin/com/example/demo/interop/KotlinProduct.kt
data class KotlinProduct(
    val id: Long,
    val name: String,
    val price: Int
)
```

```java
// src/main/java/com/example/demo/interop/JavaDataClassTest.java
public class JavaDataClassTest {
    public static void main(String[] args) {
        // 생성은 가능
        KotlinProduct product = new KotlinProduct(1L, "키보드", 50000);

        // getter 사용 가능 (getId, getName, getPrice)
        System.out.println(product.getName());

        // copy()는 Java에서 사용하기 불편함
        // product.copy() — 모든 파라미터를 다 넘겨야 함
        KotlinProduct copied = product.copy(1L, "마우스", 30000);
        System.out.println(copied);

        // component 함수도 사용 가능하지만 의미가 없음
        String name = product.component2(); // 가독성이 떨어짐
    }
}
```

### 핵심 포인트

- `copy()`는 Kotlin의 default parameter를 활용하도록 설계되어 Java에서는 모든 인자를 넘겨야 함.
- Java에서 자주 쓸 클래스라면 Builder 패턴을 고려하거나, `@JvmOverloads`를 활용할 것.

---

## 3. @JvmOverloads — 기본 파라미터 호환

Kotlin의 기본 파라미터(default parameter)는 Java에서 인식되지 않음.
`@JvmOverloads`를 붙이면 Java용 오버로드 메서드가 자동 생성됨.

### 실습 3-1: @JvmOverloads 없이

```kotlin
// src/main/kotlin/com/example/demo/interop/Greeting.kt
fun greet(name: String, greeting: String = "안녕하세요", punctuation: String = "!") : String {
    return "$greeting, $name$punctuation"
}
```

```java
// Java에서 호출 시
// greet("철수")               — 컴파일 에러! 3개 인자를 모두 넘겨야 함
// greet("철수", "안녕하세요", "!") — 이것만 가능
```

### 실습 3-2: @JvmOverloads 적용

```kotlin
@JvmOverloads
fun greet(name: String, greeting: String = "안녕하세요", punctuation: String = "!") : String {
    return "$greeting, $name$punctuation"
}
```

```java
// Java에서 호출 시 — 아래 3가지 모두 가능
// greet("철수")
// greet("철수", "하이")
// greet("철수", "하이", "~")
```

### 실습 3-3: 생성자에 @JvmOverloads 적용

```kotlin
data class NotificationConfig @JvmOverloads constructor(
    val title: String,
    val message: String = "기본 메시지",
    val priority: Int = 0
)
```

```java
// Java에서 다양한 생성자 사용 가능
// new NotificationConfig("알림")
// new NotificationConfig("알림", "내용")
// new NotificationConfig("알림", "내용", 1)
```

### 핵심 포인트

- Spring Controller의 매핑 메서드, 엔티티 생성자 등 Java 프레임워크가 호출하는 코드에 특히 유용함.
- 오버로드는 왼쪽부터 순서대로 생성됨 — 중간 파라미터만 생략하는 것은 불가능.

---

## 4. @JvmStatic — companion object의 정적 메서드 노출

Kotlin의 `companion object`는 Java에서 `Companion` 인스턴스를 통해 접근해야 함.
`@JvmStatic`을 붙이면 Java에서 일반 정적 메서드처럼 호출 가능.

### 실습 4-1: @JvmStatic 비교

```kotlin
// src/main/kotlin/com/example/demo/interop/IdGenerator.kt
class IdGenerator {
    companion object {
        fun withoutAnnotation(): String = java.util.UUID.randomUUID().toString()

        @JvmStatic
        fun withAnnotation(): String = java.util.UUID.randomUUID().toString()
    }
}
```

```java
// Java에서 호출
// IdGenerator.Companion.withoutAnnotation()  — Companion을 거쳐야 함
// IdGenerator.withAnnotation()               — 직접 호출 가능
```

### 핵심 포인트

- 유틸리티 클래스의 정적 메서드에는 `@JvmStatic`을 붙이는 것이 관례.
- `@JvmField`도 있음 — companion object의 프로퍼티를 Java 정적 필드로 노출할 때 사용.

---

## 5. @JvmField — 프로퍼티 직접 접근

Kotlin 프로퍼티는 기본적으로 getter/setter를 통해 접근함.
`@JvmField`를 붙이면 Java에서 필드에 직접 접근 가능.

### 실습 5-1: @JvmField 비교

```kotlin
// src/main/kotlin/com/example/demo/interop/AppConstants.kt
class AppConstants {
    companion object {
        val WITHOUT_ANNOTATION = "without"

        @JvmField
        val WITH_ANNOTATION = "with"

        // const는 컴파일 타임 상수 — 자동으로 Java 정적 필드가 됨
        const val COMPILE_TIME_CONST = "const"
    }
}
```

```java
// Java에서 접근
// AppConstants.Companion.getWITHOUT_ANNOTATION()  — getter를 통해 접근
// AppConstants.WITH_ANNOTATION                     — 필드 직접 접근
// AppConstants.COMPILE_TIME_CONST                  — 필드 직접 접근 (const)
```

### 핵심 포인트

- `const val`은 primitive 타입과 String만 가능하고, 컴파일 타임 상수여야 함.
- `@JvmField`는 런타임 값에도 사용 가능하므로 더 유연함.

---

## 6. SAM Conversion 차이 — Kotlin 인터페이스 vs Java 인터페이스

SAM Conversion은 **Java 인터페이스**에만 자동 적용됨.
Kotlin에서 정의한 인터페이스에 SAM Conversion을 적용하려면 `fun interface`로 선언해야 함.

### 실습 6-1: Java 인터페이스에 대한 SAM Conversion

```java
// src/main/java/com/example/demo/interop/JavaCallback.java
@FunctionalInterface
public interface JavaCallback {
    void onResult(String result);
}
```

```kotlin
// Kotlin에서 람다로 바로 전달 가능
fun executeWithJavaCallback(callback: JavaCallback) {
    callback.onResult("성공")
}

fun main() {
    // SAM Conversion 자동 적용
    executeWithJavaCallback { result -> println(result) }
}
```

### 실습 6-2: Kotlin 인터페이스의 SAM Conversion

```kotlin
// fun 키워드 없이 — SAM Conversion 안 됨
interface KotlinCallback {
    fun onResult(result: String)
}

// fun 키워드 추가 — SAM Conversion 가능
fun interface KotlinFunCallback {
    fun onResult(result: String)
}

fun main() {
    // KotlinCallback — 람다 불가, 익명 객체 필요
    val callback1 = object : KotlinCallback {
        override fun onResult(result: String) = println(result)
    }

    // KotlinFunCallback — 람다 가능
    val callback2 = KotlinFunCallback { result -> println(result) }
}
```

### 핵심 포인트

- `trailing-lambda-sam.md`에서 다뤘던 SAM Conversion은 Java 인터페이스에 대한 것이었음.
- Kotlin 인터페이스에도 같은 편의를 원하면 `fun interface`를 사용할 것.

---

## 7. Checked Exception 처리

Kotlin에는 checked exception이 없지만, Java에서 Kotlin 함수를 호출할 때
`@Throws`가 없으면 try-catch를 할 수 없음.

### 실습 7-1: @Throws 없이

```kotlin
// src/main/kotlin/com/example/demo/interop/FileReader.kt
fun readFile(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) throw java.io.FileNotFoundException("파일 없음: $path")
    return file.readText()
}
```

```java
// Java에서 — try-catch로 FileNotFoundException을 잡으려 하면 컴파일 경고 또는
// IDE가 "Exception is never thrown" 이라고 경고함
```

### 실습 7-2: @Throws 적용

```kotlin
@Throws(java.io.FileNotFoundException::class)
fun readFileSafe(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) throw java.io.FileNotFoundException("파일 없음: $path")
    return file.readText()
}
```

```java
// Java에서 — 정상적으로 try-catch 가능
// try {
//     readFileSafe("없는파일.txt");
// } catch (FileNotFoundException e) {
//     System.out.println(e.getMessage());
// }
```

### 핵심 포인트

- Java에서 호출될 가능성이 있는 Kotlin 함수에 checked exception을 던진다면 반드시 `@Throws`를 붙일 것.
- Spring의 `@ExceptionHandler`와 함께 사용할 때도 동일한 원칙 적용.

---

## 8. 확장 함수의 Java 호출

Kotlin 확장 함수는 Java에서 **정적 메서드**로 변환됨.
파일명이 클래스명이 되므로 `@file:JvmName`으로 제어할 수 있음.

### 실습 8-1: 확장 함수를 Java에서 호출

```kotlin
// src/main/kotlin/com/example/demo/interop/StringExtensions.kt
@file:JvmName("StringUtils")

package com.example.demo.interop

fun String.addExclamation(): String = "$this!"

fun String.toSlug(): String =
    this.lowercase()
        .replace(Regex("[^a-z0-9\\s-]"), "")
        .replace(Regex("\\s+"), "-")
        .trim('-')
```

```java
// Java에서 호출
// @file:JvmName이 없으면: StringExtensionsKt.addExclamation("hello")
// @file:JvmName이 있으면: StringUtils.addExclamation("hello")

// String text = StringUtils.addExclamation("hello");
// String slug = StringUtils.toSlug("Hello World 2025");
```

### 핵심 포인트

- 확장 함수의 receiver는 Java에서 첫 번째 파라미터가 됨.
- `@file:JvmName`을 쓰면 `파일명Kt` 대신 원하는 클래스명을 지정할 수 있음.

---

## 실습 순서 정리

| 순서 | 주제 | 만들 파일 | 핵심 확인 사항 |
|------|------|-----------|----------------|
| 1 | Null Safety | `JavaUser.java` + `NullSafetyTest.kt` (test) | `assertThrows`로 플랫폼 타입 NPE 검증 |
| 2 | Data Class | `KotlinProduct.kt` + `JavaDataClassTest.java` | copy(), componentN() 불편함 확인 |
| 3 | @JvmOverloads | `Greeting.kt` + Java에서 호출 | 어노테이션 유무에 따른 차이 |
| 4 | @JvmStatic | `IdGenerator.kt` + Java에서 호출 | Companion 경유 vs 직접 호출 |
| 5 | @JvmField | `AppConstants.kt` + Java에서 호출 | getter vs 필드 직접 접근 |
| 6 | SAM Conversion | `JavaCallback.java` + Kotlin 호출 | fun interface 차이 확인 |
| 7 | @Throws | `FileReader.kt` + Java에서 호출 | checked exception 처리 차이 |
| 8 | 확장 함수 | `StringExtensions.kt` + Java에서 호출 | @file:JvmName 효과 확인 |

> 실습 파일은 모두 `src/main/kotlin(또는 java)/com/example/demo/interop/` 패키지 아래에 만들면 됨.

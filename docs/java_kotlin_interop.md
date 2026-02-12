# Java와 Kotlin 함께 쓸 때 주의할 점

Spring Boot 프로젝트에서 Java와 Kotlin을 혼용할 때 자주 마주치는 문제들을 정리함.
각 항목마다 실습 코드를 직접 작성해보면서 차이를 확인할 수 있도록 구성함.

---

## 1. Null Safety — 플랫폼 타입 문제

Kotlin은 null 안전성을 보장하지만, Java 코드에서 넘어오는 값은 **플랫폼 타입(`Type!`)**으로 취급됨.
컴파일러가 null 여부를 알 수 없어서 런타임에 NPE가 발생할 수 있음.

### Java 코드

```java
// src/main/java/com/example/demo/interpo/JavaUser.java
public class JavaUser {
    private String name;

    public JavaUser(String name) {
        this.name = name;
    }

    public String getName() {
        return name; // null 일 수 있음.
    }
}
```

### 실습 1-1: Kotlin 테스트 — 플랫폼 타입의 위험성 확인

```kotlin
// src/test/kotlin/com/example/demo/interpo/NullSafetyTest.kt
class NullSafetyTest {

    @Test
    @DisplayName("NullSafetyException 확인하기 - Exception 유발")
    fun NullSafetyTest() {
        // given
        val user = JavaUser(null)
        assertThrows<NullPointerException> {
            user.name.length
        }
    }

    @Test
    @DisplayName("NullSafetyException 확인하기 - exception 유발 방지")
    fun NullSafetyTest2() {
        // given
        val user = JavaUser(null)
        //when
        val name: String? = user?.name
        val length = name?.length ?: "noting"
        //then
        assertThat(length).isEqualTo("noting")
    }
}
```

> **차이점**: Java는 null 체크가 전적으로 개발자 책임. Kotlin은 `?.`, `?:` 연산자와 타입 시스템으로 안전하게 처리 가능하지만, Java에서 넘어온 플랫폼 타입(`String!`)은 이 보호가 무력화됨.

### 핵심 포인트

- Java에서 오는 값은 항상 `nullable`로 간주하는 습관을 들일 것.
- `@Nullable`, `@NotNull` 어노테이션(JSR-305)을 Java 쪽에 붙이면 Kotlin 컴파일러가 인식함.
- 이 프로젝트의 `build.gradle.kts`에 이미 `-Xjsr305=strict` 옵션이 설정되어 있어서, JSR-305 어노테이션이 있으면 컴파일 타임에 잡아줌.

---

## 2. Data Class와 Java 호환성

Kotlin `data class`는 `equals()`, `hashCode()`, `toString()`, `copy()`를 자동 생성하지만,
Java에서 사용할 때 몇 가지 제약이 있음.

### Kotlin data class 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/Product.kt
data class Product(
    val id: Long,
    val name: String,
    val price: Int,
)
```

### 실습 2-1: Kotlin 테스트 — data class 편의 기능

```kotlin
// src/test/kotlin/com/example/demo/interpo/DataClassTest.kt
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
```

### 실습 2-2: Java 테스트 — data class 사용 시 불편한 점

```java
// src/test/java/com/example/demo/interpo/JavaDataClassTest.java
public class JavaDataClassTest {

    @Test
    @DisplayName("Java에서 data class 활용")
    public void Test1() {
        // given
        Product product = new Product(1L, "키보드", 50000);

        // getter는 정상 동작
        assertThat(product.getName()).isEqualTo("키보드");

        // copy() — 모든 파라미터를 다 넘겨야 함 (default parameter 미지원)
        Product copyItem = product.copy(1L, "마우스", 30000);
        assertThat(copyItem.getName()).isEqualTo("마우스");
    }
}
```

> **차이점**: Kotlin에서는 `copy(price = 25000)`으로 원하는 필드만 지정 가능. Java에서는 named argument가 없어 `copy(1L, "마우스", 30000)` 전체를 넘겨야 함.

### 핵심 포인트

- `copy()`는 Kotlin의 default parameter를 활용하도록 설계되어 Java에서는 모든 인자를 넘겨야 함.
- Java에서 자주 쓸 클래스라면 Builder 패턴을 고려하거나, `@JvmOverloads`를 활용할 것.

---

## 3. @JvmOverloads — 기본 파라미터 호환

Kotlin의 기본 파라미터(default parameter)는 Java에서 인식되지 않음.
`@JvmOverloads`를 붙이면 Java용 오버로드 메서드가 자동 생성됨.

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

### 핵심 포인트

- Spring Controller의 매핑 메서드, 엔티티 생성자 등 Java 프레임워크가 호출하는 코드에 특히 유용함.
- 오버로드는 왼쪽부터 순서대로 생성됨 — 중간 파라미터만 생략하는 것은 불가능.

---

## 4. @JvmStatic — companion object의 정적 메서드 노출

Kotlin의 `companion object`는 Java에서 `Companion` 인스턴스를 통해 접근해야 함.
`@JvmStatic`을 붙이면 Java에서 일반 정적 메서드처럼 호출 가능.

### Kotlin 클래스 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/IdGenerator.kt
class IdGenerator {
    companion object {
        fun withoutAnnotation(): String = java.util.UUID.randomUUID().toString()

        @JvmStatic
        fun withAnnotation(): String = java.util.UUID.randomUUID().toString()
    }
}
```

### 실습 4-1: Kotlin 테스트 — 어노테이션 유무와 관계없이 동일

```kotlin
// src/test/kotlin/com/example/demo/interpo/JvmStaticTest.kt
class JvmStaticTest {

    @Test
    @DisplayName("companion object 메서드 — Kotlin에서는 동일하게 호출")
    fun companionObjectMethodCall() {
        // given
        // @JvmStatic 유무와 관계없이 동일한 문법
        val id1 = IdGenerator.withoutAnnotation()
        val id2 = IdGenerator.withAnnotation()

        // then
        assertThat(id1).isNotNull()
        assertThat(id2).isNotNull()
        assertThat(id1).isNotEqualTo(id2)
    }
}
```

### 실습 4-2: Java 테스트 — Companion 경유 vs 직접 호출

```java
// src/test/java/com/example/demo/interpo/JvmStaticJavaTest.java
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
```

> **차이점**: Kotlin에서는 `IdGenerator.withoutAnnotation()` 동일한 문법. Java에서는 `@JvmStatic` 없으면 `IdGenerator.Companion.withoutAnnotation()`으로 호출해야 함.

### 핵심 포인트

- 유틸리티 클래스의 정적 메서드에는 `@JvmStatic`을 붙이는 것이 관례.
- `@JvmField`도 있음 — companion object의 프로퍼티를 Java 정적 필드로 노출할 때 사용.

---

## 5. @JvmField — 프로퍼티 직접 접근

Kotlin 프로퍼티는 기본적으로 getter/setter를 통해 접근함.
`@JvmField`를 붙이면 Java에서 필드에 직접 접근 가능.

### Kotlin 클래스 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/AppConstants.kt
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

### 실습 5-1: Kotlin 테스트 — 어노테이션 유무와 관계없이 동일

```kotlin
// src/test/kotlin/com/example/demo/interpo/JvmFieldTest.kt
class JvmFieldTest {

    @Test
    @DisplayName("companion object 프로퍼티 — Kotlin에서는 동일하게 접근")
    fun companionObjectFieldAccess() {
        // @JvmField, const 유무와 관계없이 동일한 문법
        assertThat(AppConstants.WITHOUT_ANNOTATION).isEqualTo("without")
        assertThat(AppConstants.WITH_ANNOTATION).isEqualTo("with")
        assertThat(AppConstants.COMPILE_TIME_CONST).isEqualTo("const")
    }
}
```

### 실습 5-2: Java 테스트 — getter vs 필드 직접 접근

```java
// src/test/java/com/example/demo/interpo/JvmFieldJavaTest.java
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
```

> **차이점**: Kotlin에서는 `AppConstants.WITHOUT_ANNOTATION` 동일한 문법. Java에서는 `val` → `Companion.getXXX()`, `@JvmField val` / `const val` → 필드 직접 접근.

### 핵심 포인트

- `const val`은 primitive 타입과 String만 가능하고, 컴파일 타임 상수여야 함.
- `@JvmField`는 런타임 값에도 사용 가능하므로 더 유연함.

---

## 6. SAM Conversion 차이 — Kotlin 인터페이스 vs Java 인터페이스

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

### 핵심 포인트

- `trailing-lambda-sam.md`에서 다뤘던 SAM Conversion은 Java 인터페이스에 대한 것이었음.
- Kotlin 인터페이스에도 같은 편의를 원하면 `fun interface`를 사용할 것.

---

## 7. Checked Exception 처리

Kotlin에는 checked exception이 없지만, Java에서 Kotlin 함수를 호출할 때
`@Throws`가 없으면 try-catch를 할 수 없음.

### Kotlin 함수 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/FileReader.kt
fun readFile(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) throw java.io.FileNotFoundException("파일 없음: $path")
    return file.readText()
}

@Throws(java.io.FileNotFoundException::class)
fun readFileSafe(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) throw java.io.FileNotFoundException("파일 없음: $path")
    return file.readText()
}
```

### 실습 7-1: Kotlin 테스트 — @Throws 유무에 따른 동작 (동일)

```kotlin
// src/test/kotlin/com/example/demo/interpo/ThrowsTest.kt
class ThrowsTest {

    @Test
    @DisplayName("@Throws 없는 함수 — Kotlin에서는 정상적으로 예외 잡힘")
    fun readFileThrowsException() {
        // given & when & then
        val exception = assertThrows<java.io.FileNotFoundException> {
            readFile("없는파일.txt")
        }
        assertThat(exception.message).contains("없는파일.txt")
    }

    @Test
    @DisplayName("@Throws 있는 함수 — Kotlin에서는 동일하게 동작")
    fun readFileSafeThrowsException() {
        // given & when & then
        assertThrows<java.io.FileNotFoundException> {
            readFileSafe("없는파일.txt")
        }
    }
}
```

### 실습 7-2: Java 테스트 — @Throws 유무에 따른 checked exception 차이

```java
// src/test/java/com/example/demo/interpo/ThrowsJavaTest.java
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
```

> **차이점**: Kotlin에서는 `@Throws` 유무가 런타임 동작에 영향 없음.
> Java에서는 `@Throws` 없으면 IDE가 "Exception is never thrown" 경고, `@Throws` 있으면 정상적으로 checked exception 처리 가능.

### 핵심 포인트

- Java에서 호출될 가능성이 있는 Kotlin 함수에 checked exception을 던진다면 반드시 `@Throws`를 붙일 것.
- Spring의 `@ExceptionHandler`와 함께 사용할 때도 동일한 원칙 적용.

---

## 8. 확장 함수의 Java 호출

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

### 핵심 포인트

- 확장 함수의 receiver는 Java에서 첫 번째 파라미터가 됨.
- `@file:JvmName`을 쓰면 `파일명Kt` 대신 원하는 클래스명을 지정할 수 있음.

---

## 9. val 객체의 내부 프로퍼티 변경

`val`은 **참조(reference)가 불변**이라는 뜻이지, 객체 내부까지 불변이라는 뜻이 아님.
`val`로 선언한 객체라도 내부에 `var` 프로퍼티가 있으면 변경 가능함.

### Kotlin 클래스 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/MutableUser.kt
data class MutableUser(
    var name: String,
    var age: Int,
    val nickname: String
)
```

### 실습 9-1: Kotlin 테스트 — val 참조의 내부 프로퍼티 변경

```kotlin
// src/test/kotlin/com/example/demo/interpo/valMutabilitiyTest.kt
class valMutabilitiyTest {

    @Test
    @DisplayName("val이라 선언된 객체여도 내부 객체가 var 이라면 변경 가능")
    fun test1() {
        // given
        val user = MutableUser("홍길동", 10, "peter")

        // var 이라고 선언된 내부 객체는 변경이 가능함.
        user.age = 25
        assertThat(user.age).isEqualTo(25)
        user.name = "정기홍"
        assertThat(user.name).isEqualTo("정기홍")
    }

    @Test
    @DisplayName("val이라 선언된 객체이며 내부 객체가 val이라면 변경 불가능")
    fun test2() {
        val user = MutableUser("홍길동", 10, "peter")
        // 해당 과정은 컴파일 단계에서 오류가 남.
//        user.nickname="정기홍"
    }
}
```

### 실습 9-2: Java 테스트 — final 참조와 비교

```java
// src/test/java/com/example/demo/interpo/ValMutabilityJavaTest.java
public class ValMutabilityJavaTest {

    @Test
    @DisplayName("Java final — Kotlin val과 동일하게 참조만 불변")
    public void finalObjectInternalMutation() {
        // given
        final MutableUser user = new MutableUser("홍길동", 10, "peter");

        // var 프로퍼티는 setter로 변경 가능
        user.setAge(25);
        assertThat(user.getAge()).isEqualTo(25);
        user.setName("정기홍");
        assertThat(user.getName()).isEqualTo("정기홍");

        // val 프로퍼티(nickname)는 setter가 생성되지 않음
        // user.setNickname("test");  // 컴파일 에러! setter 없음

        // final 참조 재할당 불가
        // user = new MutableUser("민수", 30, "other");  // 컴파일 에러!
    }
}
```

> **차이점**: Kotlin `val` = Java `final`. 둘 다 참조만 불변이고 내부 변경은 가능.
> Kotlin은 `var`/`val` 프로퍼티로 변경 가능 여부를 클래스 정의 시점에 제어. Java는 getter/setter 유무로 제어.

### 핵심 정리

| 선언 | 참조 재할당 | 내부 프로퍼티 변경 | 비고 |
|------|-------------|-------------------|------|
| `val user = MutableUser(...)` | 불가 | `var` 프로퍼티 → **가능**, `val` 프로퍼티 → 불가 | Java `final`과 동일 |
| `val list = mutableListOf(...)` | 불가 | **가능** (add, remove 등) | `listOf()`로 바꾸면 변경 불가 |
| `var user = MutableUser(...)` | 가능 | 가능 | 모든 것이 변경 가능 |

> **`val` = 참조 불변 (Java의 `final`과 동일)**. 진짜 불변 객체를 만들려면 내부 프로퍼티도 `val`로, 컬렉션도 `List`(read-only)로 선언해야 함.

---

## 실습 순서 정리

| 순서 | 주제 | 소스 파일 | Kotlin 테스트 | Java 테스트 | 핵심 비교 포인트 |
|------|------|-----------|---------------|-------------|------------------|
| 1 | Null Safety | `JavaUser.java` | `NullSafetyTest.kt` | - | `?.` `?:` 로 플랫폼 타입 NPE 방지 |
| 2 | Data Class | `Product.kt` | `DataClassTest.kt` | `JavaDataClassTest.java` | `copy(price=)` vs `copy(전체 인자)` |
| 3 | @JvmOverloads | `Greeting.kt` | `JvmOverloadsTest.kt` | `JvmOverloadsJavaTest.java` | 기본 파라미터 vs 오버로드 메서드 |
| 4 | @JvmStatic | `IdGenerator.kt` | `JvmStaticTest.kt` | `JvmStaticJavaTest.java` | 직접 호출 vs `Companion.method()` |
| 5 | @JvmField | `AppConstants.kt` | `JvmFieldTest.kt` | `JvmFieldJavaTest.java` | 직접 접근 vs `Companion.getXXX()` |
| 6 | SAM Conversion | `JavaCallback.java` + `KotlinCallbacks.kt` | `SamConversionTest.kt` | `SamConversionJavaTest.java` | `fun interface` 필요 vs Java는 항상 람다 가능 |
| 7 | @Throws | `FileReader.kt` | `ThrowsTest.kt` | `ThrowsJavaTest.java` | checked exception 인식 차이 |
| 8 | 확장 함수 | `StringExtensions.kt` | `ExtensionFunctionTest.kt` | `ExtensionFunctionJavaTest.java` | `"str".method()` vs `Utils.method("str")` |
| 9 | val 내부 변경 | `MutableUser.kt` | `valMutabilitiyTest.kt` | `ValMutabilityJavaTest.java` | `val` = 참조 불변, `final`과 동일 |

> - 소스 파일: `src/main/kotlin(또는 java)/com/example/demo/interpo/`
> - Kotlin 테스트: `src/test/kotlin/com/example/demo/interpo/`
> - Java 테스트: `src/test/java/com/example/demo/interpo/`

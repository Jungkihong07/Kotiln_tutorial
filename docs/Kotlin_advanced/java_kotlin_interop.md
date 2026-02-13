# Java와 Kotlin 함께 쓸 때 주의할 점

Spring Boot 프로젝트에서 Java와 Kotlin을 혼용할 때 자주 삽질하는 포인트 정리. 항목마다 실습 코드 있음.

## 목차

- [에러가 나는 키워드](#java와-kotlin을-같이-쓸-때-에러가-나는-키워드)
  - [Platform Type](#platform-type-type--java-kotlin-사이의-null-모호성)
  - [@JvmStatic](#jvmstatic--kotlin-기능을-java-static처럼-쓸-때-사용)
  - [@JvmField](#jvmfield--gettersetter-없이-필드에-직접-접근할-때-사용)
  - [@Throws](#throws--kotlin의-예외를-java가-인식하게-할-때-사용)
- [1. Data Class와 Java 호환성](#1-data-class와-java-호환성)
- [2. val 객체의 내부 프로퍼티 변경](#2-val-객체의-내부-프로퍼티-변경)

---

## Java와 Kotlin을 같이 쓸 때 에러가 나는 키워드

### Platform Type (`Type!`) — Java-Kotlin 사이의 Null 모호성

Kotlin은 null safety가 있지만, Java에서 넘어오는 값은 **플랫폼 타입(`Type!`)**으로 취급됨.
컴파일러가 null인지 아닌지 모르니까 런타임에 NPE 터질 수 있음.

#### Java 코드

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

#### Kotlin 테스트 — 플랫폼 타입의 위험성 확인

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

> **차이점**: Java는 null 체크를 개발자가 알아서 해야 함. Kotlin은 `?.`, `?:` 로 안전하게 처리 가능한데, Java에서 넘어온 플랫폼 타입(`String!`)은 이게 안 먹힘.

#### 정리

- Java에서 오는 값은 그냥 `nullable`이라고 생각하면 편함.
- `@Nullable`, `@NotNull`(JSR-305)을 Java 쪽에 달아두면 Kotlin 컴파일러가 알아먹음.

### @JvmStatic — Kotlin 기능을 Java Static처럼 쓸 때 사용

Kotlin의 `companion object`는 Java에서 `Companion` 인스턴스를 통해 접근해야 함.
`@JvmStatic`을 붙이면 Java에서 일반 정적 메서드처럼 호출할 수 있음.

#### Kotlin 클래스 정의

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

#### Kotlin 테스트 — 어노테이션 유무와 관계없이 동일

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

#### Java 테스트 — Companion 경유 vs 직접 호출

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

#### 정리

- 유틸 클래스 정적 메서드에는 `@JvmStatic` 붙이는 게 관례.
- `@JvmField`도 있음 — companion object의 프로퍼티를 Java 정적 필드로 노출할 때 사용.

### @JvmField — Getter/Setter 없이 필드에 직접 접근할 때 사용

Kotlin 프로퍼티는 기본적으로 getter/setter로 접근함.
`@JvmField`를 붙이면 Java에서 필드에 직접 접근할 수 있음.

#### Kotlin 클래스 정의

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

#### Kotlin 테스트 — 어노테이션 유무와 관계없이 동일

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

#### Java 테스트 — getter vs 필드 직접 접근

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

#### 정리

- `const val`은 primitive + String만 되고, 컴파일 타임 상수여야 함.
- `@JvmField`는 런타임 값에도 쓸 수 있어서 더 유연함.

### @Throws — Kotlin의 예외를 Java가 인식하게 할 때 사용

Kotlin에는 checked exception이 없지만, Java에서 Kotlin 함수를 호출할 때
`@Throws`가 없으면 Java 컴파일러가 checked exception으로 인식 못 함.

#### Kotlin 함수 정의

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

#### Kotlin 테스트 — @Throws 유무에 따른 동작 (동일)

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

#### Java 테스트 — @Throws 유무에 따른 checked exception 차이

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
> Java에서는 `@Throws` 없으면 IDE가 "Exception is never thrown" 경고, `@Throws` 있으면 checked exception으로 잡을 수 있음.

#### 정리

- Java에서 호출할 Kotlin 함수가 checked exception 던지면 `@Throws` 꼭 붙여야 함.
- Spring `@ExceptionHandler`랑 같이 쓸 때도 마찬가지.

---

## 1. Data Class와 Java 호환성

Kotlin `data class`는 `equals()`, `hashCode()`, `toString()`, `copy()`를 자동 생성해 주는데,
Java에서 쓸 때 불편함.

### Kotlin data class 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/Product.kt
data class Product(
    val id: Long,
    val name: String,
    val price: Int,
)
```

### 실습 1-1: Kotlin 테스트 — data class 편의 기능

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

### 실습 1-2: Java 테스트 — data class 사용 시 불편한 점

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

### 정리

- `copy()`가 Kotlin default parameter 기반이라 Java에서는 인자를 전부 넘겨야 함.
- Java에서 자주 쓸 거면 Builder 패턴이나 `@JvmOverloads` 쓸 것.

---

## 2. val 객체의 내부 프로퍼티 변경

`val`은 **참조(reference)만 못 바꾸는 거**지, 객체 내부까지 잠기는 건 아님.
`val`로 선언해도 내부에 `var` 프로퍼티가 있으면 바꿀 수 있음.

### Kotlin 클래스 정의

```kotlin
// src/main/kotlin/com/example/demo/interpo/MutableUser.kt
data class MutableUser(
    var name: String,
    var age: Int,
    val nickname: String
)
```

### 실습 2-1: Kotlin 테스트 — val 참조의 내부 프로퍼티 변경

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

### 실습 2-2: Java 테스트 — final 참조와 비교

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

> **`val` = 참조 불변 (Java의 `final`과 동일)**. 진짜 불변 객체 만들려면 프로퍼티도 전부 `val`, 컬렉션도 `List`(read-only)로 해야 함.


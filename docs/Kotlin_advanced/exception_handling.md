# Spring Boot 예외 처리

Spring Boot + Kotlin 환경에서 예외를 다루는 방법 정리. Java와의 차이점부터 시작해서 실전 패턴까지 다룸.

## 목차

1. [Java vs Kotlin 예외 처리 차이](#1-java-vs-kotlin-예외-처리-차이)
2. [Spring Boot 기본 에러 처리](#2-spring-boot-기본-에러-처리)
3. [@ExceptionHandler — 컨트롤러 단위 예외 처리](#3-exceptionhandler--컨트롤러-단위-예외-처리)
4. [@RestControllerAdvice — 전역 예외 처리](#4-restcontrolleradvice--전역-예외-처리)
5. [커스텀 예외 설계 (sealed class)](#5-커스텀-예외-설계-sealed-class)
6. [ProblemDetail (RFC 9457) — Spring Boot 3+](#6-problemdetail-rfc-9457--spring-boot-3)
7. [실전 패턴 정리](#7-실전-패턴-정리)

---

## 1. Java vs Kotlin 예외 처리 차이

Java/Kotlin 혼용 프로젝트에서 알아야 할 예외 처리 차이점 정리.
기존 [Java-Kotlin Interop 문서](../Kotlin_advanced/java_kotlin_interop.md)의 `@Throws` 항목과 이어지는 내용임.

### Checked Exception 없음

Java는 checked exception을 강제함. `throws` 선언 안 하면 컴파일 에러 남.
Kotlin은 checked exception이 아예 없음. 모든 예외가 unchecked.

#### Java — throws 선언 필수

```java
// Java: FileNotFoundException은 checked exception
public String readFile(String path) throws FileNotFoundException {
    File file = new File(path);
    if (!file.exists()) {
        throw new FileNotFoundException("파일 없음: " + path);
    }
    return Files.readString(file.toPath());
}

// 호출하는 쪽도 try-catch 또는 throws 강제됨
public void caller() {
    try {
        String content = readFile("data.txt");
    } catch (FileNotFoundException e) {
        // 안 잡으면 컴파일 에러
    }
}
```

#### Kotlin — 그냥 호출하면 됨

```kotlin
// Kotlin: checked exception 없음, throws 선언 불필요
fun readFile(path: String): String {
    val file = File(path)
    if (!file.exists()) throw FileNotFoundException("파일 없음: $path")
    return file.readText()
}

// 호출할 때 try-catch 안 써도 됨
fun caller() {
    val content = readFile("data.txt") // 컴파일 에러 안 남
}
```

> **차이점**: Java는 checked exception을 반드시 처리해야 컴파일됨. Kotlin은 예외 처리를 강제하지 않음.
> Java에서 Kotlin 함수를 호출할 때 checked exception을 인식시키려면 `@Throws`를 붙여야 함 — 자세한 내용은 [interop 문서의 @Throws 항목](../Kotlin_advanced/java_kotlin_interop.md) 참고.

### try-catch가 표현식(expression)

Java의 try-catch는 statement라서 값을 반환 못 함. Kotlin은 expression이라서 바로 값 할당 가능.

#### Java — 변수 먼저 선언 후 try 안에서 할당

```java
// Java: try-catch는 statement
String result;
try {
    result = parseJson(input);
} catch (JsonParseException e) {
    result = "default";
}
```

#### Kotlin — try-catch 결과를 바로 할당

```kotlin
// Kotlin: try-catch는 expression — 값을 반환함
val result = try {
    parseJson(input)
} catch (e: JsonParseException) {
    "default"
}
```

> **차이점**: Java는 try-catch 밖에서 변수를 미리 선언해야 함. Kotlin은 `val result = try { ... } catch { ... }` 한 줄로 끝남.

### Nothing 타입

Kotlin에는 `Nothing` 타입이 있음. "이 함수는 절대 정상 반환하지 않는다"는 뜻.
항상 예외를 던지는 유틸 함수에 쓰면 컴파일러가 이후 코드를 unreachable로 처리해줌.

```kotlin
// 항상 예외를 던지는 함수 — 반환 타입이 Nothing
fun fail(message: String): Nothing {
    throw IllegalStateException(message)
}

// Elvis 연산자와 조합 — null이면 바로 예외
val name = user.name ?: fail("이름 필요")
// fail()이 Nothing이니까 name은 String 타입으로 추론됨 (String? 아님)
```

`TODO()` 함수도 내부적으로 `Nothing`을 반환함.

```kotlin
// 아직 구현 안 한 함수에 쓰면 컴파일은 되고, 호출하면 NotImplementedError 터짐
fun calculateDiscount(): Double = TODO("할인 로직 구현 필요")
```

> Java에는 `Nothing`에 대응하는 타입이 없음. Kotlin만의 타입 시스템 기능.

### sealed class로 예외 계층

Kotlin의 `sealed class`로 예외를 정의하면 `when` 분기에서 `else` 없이 모든 케이스를 처리할 수 있음.
새 예외 타입을 추가하면 `when`에서 빠뜨린 곳이 컴파일 에러로 잡힘.

```kotlin
// Kotlin: sealed class 예외 — 컴파일러가 분기 누락을 잡아줌
sealed class AppException(message: String) : RuntimeException(message) {
    class NotFound(resource: String) : AppException("$resource 없음")
    class BadRequest(detail: String) : AppException(detail)
}

// when에서 else 불필요 — 새 타입 추가하면 컴파일 에러로 알려줌
fun handle(e: AppException) = when (e) {
    is AppException.NotFound -> 404
    is AppException.BadRequest -> 400
}
```

```java
// Java: 일반 상속 — 새 서브클래스 추가해도 컴파일러가 안 잡아줌
public abstract class AppException extends RuntimeException {
    // 서브클래스를 누가 어디서든 만들 수 있음
}

// switch에서 빠뜨려도 컴파일 에러 안 남 → 런타임에 터짐
```

> **차이점**: Java는 예외 서브클래스를 아무 데서나 만들 수 있고, 분기 누락을 컴파일러가 못 잡음. Kotlin sealed class는 같은 파일에서만 서브클래스를 정의할 수 있고, `when` 분기에서 누락하면 컴파일 에러 남.

자세한 구현은 아래 [섹션 5. 커스텀 예외 설계](#5-커스텀-예외-설계-sealed-class) 참고.

### 핵심 차이 요약

1. **Checked Exception 없음** — Java는 checked exception을 강제하지만, Kotlin은 전부 unchecked. `@Throws`는 Java에서 호출할 때만 필요함.
2. **try-catch가 expression** — 바로 값 할당 가능. Java는 변수를 미리 선언해야 함.
3. **Nothing 타입** — 절대 리턴 안 하는 함수를 표현. Elvis 조합으로 null 체크 + 예외를 한 줄로 처리 가능. Java에는 없음.
4. **sealed class 예외 계층** — `when` 분기 누락이 컴파일 에러. Java는 런타임에 터져야 앎.

---

## 2. Spring Boot 기본 에러 처리

별도 설정 없으면 `BasicErrorController`가 `/error`를 자동으로 처리함.

```json
{
  "timestamp": "2025-06-01T12:00:00.000+00:00",
  "status": 404,
  "error": "Not Found",
  "message": "",
  "path": "/api/messages/999"
}
```

- `message`는 기본적으로 비어 있음 — `server.error.include-message=always`로 노출 가능
- 에러 포맷 커스텀이 안 되고, 예외 타입별 분기도 불가능해서 운영에서는 안 씀

---

## 3. @ExceptionHandler — 컨트롤러 단위 예외 처리

특정 컨트롤러에 `@ExceptionHandler`를 추가하면 해당 컨트롤러에서 터진 예외를 잡을 수 있음.

```kotlin
// src/main/kotlin/com/example/demo/MessageController.kt
@RestController
class MessageController(private val service: MessageService) {

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException): ResponseEntity<Map<String, String>> =
        ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(mapOf("error" to (e.message ?: "Not Found")))
}
```

- 해당 컨트롤러에서만 동작함
- 컨트롤러마다 복붙해야 되니까 실전에서는 `@RestControllerAdvice`를 씀

---

## 4. @RestControllerAdvice — 전역 예외 처리

`@RestControllerAdvice` + `@ExceptionHandler` 조합으로 모든 컨트롤러의 예외를 한 곳에서 처리. 대부분의 프로젝트에서 쓰는 표준 패턴.

### 기본 형태

```kotlin
// src/main/kotlin/com/example/demo/exception/GlobalExceptionHandler.kt
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("NOT_FOUND", e.message ?: "리소스 없음"))

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(e: IllegalArgumentException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(ErrorResponse("BAD_REQUEST", e.message ?: "잘못된 요청"))

    // 나머지 전부 여기서 잡음
    @ExceptionHandler(Exception::class)
    fun handleGeneral(e: Exception): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("INTERNAL_ERROR", "서버 에러 발생"))
}

data class ErrorResponse(
    val code: String,
    val message: String
)
```

### ResponseEntityExceptionHandler 상속

Spring이 이미 처리하는 표준 예외들(MethodArgumentNotValidException, HttpRequestMethodNotSupportedException 등)을 커스텀하려면 `ResponseEntityExceptionHandler`를 상속하면 됨.

```kotlin
// src/main/kotlin/com/example/demo/exception/GlobalExceptionHandler.kt
@RestControllerAdvice
class GlobalExceptionHandler : ResponseEntityExceptionHandler() {

    // Spring 표준 예외는 부모 클래스가 알아서 처리함
    // 필요한 것만 오버라이드하면 됨

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(ErrorResponse("NOT_FOUND", e.message ?: "리소스 없음"))
}
```

### 범위 제한

특정 패키지의 컨트롤러에만 적용하고 싶으면 `basePackageClasses`로 범위를 좁힐 수 있음.

```kotlin
@RestControllerAdvice(basePackageClasses = [MessageController::class])
class MessageExceptionHandler {
    // MessageController가 속한 패키지의 컨트롤러에만 적용됨
}
```

> 대부분의 프로젝트에서는 `@RestControllerAdvice` 하나로 전역 처리하는 게 표준 패턴임.

---

## 5. 커스텀 예외 설계 (sealed class)

### 기본 커스텀 예외

```kotlin
// src/main/kotlin/com/example/demo/exception/BusinessException.kt
open class BusinessException(
    val code: String,
    override val message: String,
    val status: HttpStatus = HttpStatus.BAD_REQUEST
) : RuntimeException(message)

class MessageNotFoundException(id: String) :
    BusinessException("MESSAGE_NOT_FOUND", "메시지 없음: $id", HttpStatus.NOT_FOUND)

class DuplicateMessageException(id: String) :
    BusinessException("DUPLICATE_MESSAGE", "이미 존재하는 메시지: $id", HttpStatus.CONFLICT)
```

### sealed class를 활용한 예외 계층

Kotlin의 `sealed class`를 쓰면 예외 타입을 제한할 수 있음. `when` 분기에서 `else` 없이 전부 처리 가능해서 새 예외 추가 시 컴파일러가 누락을 잡아줌.

```kotlin
// src/main/kotlin/com/example/demo/exception/AppException.kt
sealed class AppException(
    val code: String,
    override val message: String,
    val status: HttpStatus
) : RuntimeException(message) {

    class NotFound(resource: String, id: String) :
        AppException("NOT_FOUND", "$resource 없음: $id", HttpStatus.NOT_FOUND)

    class BadRequest(detail: String) :
        AppException("BAD_REQUEST", detail, HttpStatus.BAD_REQUEST)

    class Conflict(detail: String) :
        AppException("CONFLICT", detail, HttpStatus.CONFLICT)

    class Unauthorized(detail: String = "인증 필요") :
        AppException("UNAUTHORIZED", detail, HttpStatus.UNAUTHORIZED)
}
```

### sealed class + @ExceptionHandler 조합

```kotlin
// src/main/kotlin/com/example/demo/exception/GlobalExceptionHandler.kt
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(AppException::class)
    fun handleAppException(e: AppException): ResponseEntity<ErrorResponse> {
        // sealed class라서 else 없이 전부 처리 가능
        val logLevel = when (e) {
            is AppException.NotFound -> "INFO"
            is AppException.BadRequest -> "WARN"
            is AppException.Conflict -> "WARN"
            is AppException.Unauthorized -> "WARN"
        }
        // 로깅 등 추가 처리...

        return ResponseEntity.status(e.status)
            .body(ErrorResponse(e.code, e.message))
    }
}
```

> sealed class의 장점: 새 예외 타입을 추가하면 `when` 분기에서 컴파일 에러가 남. 빠뜨릴 수가 없음.

### 에러 응답 DTO

```kotlin
// src/main/kotlin/com/example/demo/exception/ErrorResponse.kt
data class ErrorResponse(
    val code: String,
    val message: String,
    val timestamp: Instant = Instant.now()
)
```

응답 예시:

```json
{
  "code": "NOT_FOUND",
  "message": "메시지 없음: 999",
  "timestamp": "2025-06-01T12:00:00Z"
}
```

---

## 6. ProblemDetail (RFC 9457) — Spring Boot 3+

Spring Boot 3부터 RFC 9457 표준 에러 포맷인 `ProblemDetail`을 지원함. 커스텀 DTO 대신 표준 포맷을 쓸 수 있음.

```kotlin
// src/main/kotlin/com/example/demo/exception/GlobalExceptionHandler.kt
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(NoSuchElementException::class)
    fun handleNotFound(e: NoSuchElementException): ProblemDetail {
        val problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND,
            e.message ?: "리소스 없음"
        )
        problem.title = "리소스를 찾을 수 없음"
        problem.setProperty("errorCode", "NOT_FOUND")
        return problem
    }
}
```

응답은 `Content-Type: application/problem+json`으로 내려옴.

```json
{
  "type": "about:blank",
  "title": "리소스를 찾을 수 없음",
  "status": 404,
  "detail": "메시지 없음: 999",
  "instance": "/api/messages/999",
  "errorCode": "NOT_FOUND"
}
```

| 항목 | 커스텀 ErrorResponse DTO | ProblemDetail (RFC 7807) |
|------|--------------------------|--------------------------|
| 포맷 | 프로젝트마다 다름 | 표준 스펙 |
| Content-Type | `application/json` | `application/problem+json` |
| 확장 | 필드 직접 추가 | `setProperty()`로 확장 |
| 설정 | 없음 | `spring.mvc.problemdetails.enabled=true` |

> 새 프로젝트라면 ProblemDetail 쓰는 게 나음. 기존 프로젝트에서 에러 포맷 바꾸면 클라이언트한테 영향 가니까 주의.

---

## 7. 실전 패턴 정리

### 비즈니스 예외 vs 시스템 예외 분리

```
예외
├── 비즈니스 예외 (BusinessException)
│   ├── 클라이언트가 원인 제공 → 400, 404, 409 등
│   └── 메시지를 클라이언트에 노출해도 됨
│
└── 시스템 예외 (RuntimeException, Error 등)
    ├── 서버 내부 문제 → 500
    └── 메시지를 클라이언트에 노출하면 안 됨
```

```kotlin
@RestControllerAdvice
class GlobalExceptionHandler {

    // 비즈니스 예외 — 클라이언트에 상세 메시지 노출
    @ExceptionHandler(AppException::class)
    fun handleBusiness(e: AppException): ResponseEntity<ErrorResponse> =
        ResponseEntity.status(e.status)
            .body(ErrorResponse(e.code, e.message))

    // 시스템 예외 — 상세 메시지 숨김, 로그만 남김
    @ExceptionHandler(Exception::class)
    fun handleSystem(e: Exception): ResponseEntity<ErrorResponse> {
        log.error("시스템 에러 발생", e)  // 로그에는 상세 내용 남김
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(ErrorResponse("INTERNAL_ERROR", "서버 에러가 발생했습니다"))
    }
}
```

### HTTP 상태 코드 매핑

| 예외 상황 | HTTP 상태 코드 | 설명 |
|-----------|---------------|------|
| 리소스 못 찾음 | 404 Not Found | DB 조회 결과 없음 |
| 입력값 검증 실패 | 400 Bad Request | 필수값 누락, 포맷 안 맞음 |
| 중복 데이터 | 409 Conflict | unique 제약 조건 위반 |
| 인증 안 됨 | 401 Unauthorized | 토큰 없음, 만료됨 |
| 권한 없음 | 403 Forbidden | 인증은 됐는데 권한 부족 |
| 서버 에러 | 500 Internal Server Error | 예상 못한 에러 |

### 예외 메시지 노출 — 개발/운영 환경 분리

```yaml
# application.yml
spring:
  mvc:
    problemdetails:
      enabled: true

# 개발 환경 — application-dev.yml
server:
  error:
    include-message: always
    include-stacktrace: on_param

# 운영 환경 — application-prod.yml
server:
  error:
    include-message: never
    include-stacktrace: never
```

> 운영에서 예외 메시지 그대로 노출하면 내부 구현이 드러남. SQL 에러 메시지 같은 거 내보내면 보안 이슈 생기니까 비즈니스/시스템 예외 분리해서 처리할 것.

---

## 정리

| 방법 | 범위 | 적합한 상황 |
|------|------|-------------|
| 기본 (`BasicErrorController`) | 전역 | 프로토타입, 빠른 개발 |
| `@ExceptionHandler` | 컨트롤러 단위 | 특정 컨트롤러에만 해당하는 예외 |
| `@RestControllerAdvice` | 전역 | 대부분의 프로젝트 (표준 패턴) |
| 커스텀 예외 + sealed class | 전역 | 예외 타입이 많고 체계적 관리 필요 |
| `ProblemDetail` (RFC 7807) | 전역 | 표준 에러 포맷 필요, 새 프로젝트 |

> Kotlin 특성 활용 포인트: checked exception 없으니까 `@Throws` 신경 안 써도 됨 (Java 호출 시에만 필요). try-catch가 expression이라 값 할당이 깔끔함. `Nothing` 타입으로 실패 함수 명시 가능. sealed class로 예외 계층 만들면 `when` 분기에서 누락 방지 가능.

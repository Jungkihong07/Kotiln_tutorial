# Coroutine (코루틴) - 프로젝트 적용 가이드

> 이 문서는 현재 프로젝트(MVC + JDBC)의 실제 코드를 기준으로,
> 코루틴의 각 개념이 **어느 파일에 어떻게 적용되는지** 설명한다.
>
> 전체 실습은 [coroutine_hands_on.md](./coroutine_hands_on.md) 참고.

---

## 1. 코루틴이 뭔데?

한 줄 요약: **함수 실행을 중간에 멈췄다가 나중에 이어서 할 수 있는 경량 실행 단위.**

스레드는 OS가 관리하고, 코루틴은 Kotlin 런타임이 관리한다.
그래서 스레드보다 훨씬 가볍고(메모리, 전환 비용), 수만 개를 동시에 돌릴 수 있다.

| 구분 | 스레드 | 코루틴 |
|------|--------|--------|
| 생성 비용 | 높음 (OS 스레드 할당) | 낮음 (힙 메모리에 상태 저장) |
| 전환 방식 | OS 커널이 선점형으로 전환 | 코루틴이 자발적으로 양보 (협력형) |
| 동시 실행 수 | 수백~수천 개 한계 | 수만~수십만 개 가능 |
| 블로킹 | 스레드 자체가 블로킹됨 | 중단 후 스레드를 반환하여 재사용 |

- [Kotlin 공식 문서 - Coroutines basics](https://kotlinlang.org/docs/coroutines-basics.html)

---

## 2. 우리 프로젝트에서 코루틴이 필요한 이유

현재 `MessageService`는 동기(블로킹) 방식이다.

```
요청 → 스레드 1개 점유 → DB 조회(블로킹) → 응답 → 스레드 반환
```

DB 조회하는 동안 스레드가 아무것도 안 하고 기다린다.
동시 요청이 200개 오면 스레드 200개가 필요하고, 더 오면 대기열에 쌓인다.

코루틴을 쓰면:

```
요청 → 코루틴 시작 → DB 조회(중단, 스레드 반환) → 다른 요청 처리 → DB 응답 → 재개 → 응답
```

스레드를 반환하므로 소수의 스레드로 수천 개의 동시 요청을 처리할 수 있다.

---

## 3. suspend 함수 - 서비스 레이어에 적용

### 개념

`suspend` 키워드는 "이 함수는 중간에 멈출 수 있다"는 선언이다.
코루틴 안에서만 호출할 수 있고, 멈추는 동안 스레드를 반환한다.

### 프로젝트 적용: `MessageService` → suspend 함수로 전환

**현재 코드** (`src/main/kotlin/com/example/demo/MessageService.kt`):

```kotlin
@Service
class MessageService(private val db: MessageRepository) {

    fun findMessages(): List<Message> = db.findAll().toList()

    fun findMessageById(id: String): Message? = db.findByIdOrNull(id)

    fun save(message: Message): Message = db.save(message)
}
```

**코루틴 적용 후** (WebFlux + R2DBC 전환 시):

```kotlin
@Service
class MessageService(private val db: MessageRepository) {
    //                                 ↑ CoroutineCrudRepository로 변경 필요

    suspend fun findMessages(): List<Message> = db.findAll().toList()
    //  ↑ suspend 추가                             ↑ Flow<Message>.toList()

    suspend fun findMessageById(id: String): Message? = db.findById(id)
    //  ↑ suspend 추가

    suspend fun save(message: Message): Message = db.save(message)
    //  ↑ suspend 추가
}
```

**달라진 점 정리**:

| | 변경 전 | 변경 후 |
|---|---|---|
| 함수 선언 | `fun` | `suspend fun` |
| DB 호출 | 블로킹 (스레드 점유) | 중단 (스레드 반환) |
| Repository | `CrudRepository` | `CoroutineCrudRepository` |
| 반환 타입 | 동일 (`Message?`, `List<Message>`) | 동일 |

> **핵심**: `suspend`만 붙이면 함수 시그니처와 내부 로직은 거의 그대로다.
> 호출하는 쪽(컨트롤러)과 Repository만 맞춰주면 된다.

---

## 4. Repository - `CoroutineCrudRepository`로 변경

### 프로젝트 적용: `MessageRepository`

**현재 코드** (`src/main/kotlin/com/example/demo/MessageRepository.kt`):

```kotlin
import org.springframework.data.repository.CrudRepository

interface MessageRepository : CrudRepository<Message, String>
```

**코루틴 적용 후**:

```kotlin
import org.springframework.data.repository.kotlin.CoroutineCrudRepository

interface MessageRepository : CoroutineCrudRepository<Message, String>
```

한 줄만 바꾸면 된다. 이것만으로 모든 메서드가 `suspend` 또는 `Flow`를 반환하게 된다.

| 메서드 | `CrudRepository` | `CoroutineCrudRepository` |
|--------|-------------------|---------------------------|
| `findById(id)` | `Optional<Message>` | `suspend fun findById(id): Message?` |
| `findAll()` | `Iterable<Message>` | `fun findAll(): Flow<Message>` |
| `save(entity)` | `Message` | `suspend fun save(entity): Message` |
| `deleteById(id)` | `void` | `suspend fun deleteById(id)` |

> **`Flow`란?** 코루틴 버전의 스트림이다. `Iterable`이 동기적으로 하나씩 꺼내주듯,
> `Flow`는 비동기적으로 하나씩 흘려보내준다. `.toList()`로 전체를 모을 수도 있다.

> **전제 조건**: `CoroutineCrudRepository`를 쓰려면 DB 드라이버가 R2DBC여야 한다.
> JDBC는 블로킹이라 코루틴 Repository를 지원하지 않음.
> `build.gradle.kts`에서 `data-jdbc` → `data-r2dbc`, `h2` → `r2dbc-h2`로 변경 필요.

---

## 5. 컨트롤러 - suspend 함수 엔드포인트

### 프로젝트 적용: `MessageController`

**현재 코드** (`src/main/kotlin/com/example/demo/MessageController.kt`):

```kotlin
@RestController
@RequestMapping("/")
class MessageController(private val service: MessageService) {

    @GetMapping("list_message")
    fun listMessages() = ResponseEntity.ok(service.findMessages())

    @GetMapping("/{id}")
    fun getMessage(@PathVariable id: String): ResponseEntity<Message> =
        service.findMessageById(id).toResponseEntity()

    @PostMapping("message")
    fun post(@RequestBody message: Message): ResponseEntity<Message> {
        val savedMessage = service.save(message)
        return ResponseEntity.created(URI("/message/${savedMessage.id}")).body(savedMessage)
    }
}
```

**코루틴 적용 후**:

```kotlin
@RestController
@RequestMapping("/")
class MessageController(private val service: MessageService) {

    @GetMapping("list_message")
    suspend fun listMessages() = ResponseEntity.ok(service.findMessages())
    // ↑ suspend 추가. service.findMessages()가 suspend이므로 여기도 suspend여야 함

    @GetMapping("/{id}")
    suspend fun getMessage(@PathVariable id: String): ResponseEntity<Message> =
        service.findMessageById(id).toResponseEntity()
    // ↑ suspend 추가

    @PostMapping("message")
    suspend fun post(@RequestBody message: Message): ResponseEntity<Message> {
        val savedMessage = service.save(message)
        return ResponseEntity.created(URI("/message/${savedMessage.id}")).body(savedMessage)
    }
    // ↑ suspend 추가. 내부 로직은 그대로
}
```

**달라진 점**: `fun` → `suspend fun`. 끝.

> **왜 이것만으로 동작하나?**
> Spring WebFlux는 컨트롤러에서 `suspend fun`을 발견하면 자동으로 코루틴을 시작한다.
> 내부적으로 `suspend fun` → `Mono`로 변환하여 Netty 이벤트 루프에서 비동기 실행한다.
> 개발자는 `Mono`/`Flux`를 직접 쓸 필요 없이 일반 코드처럼 작성하면 된다.
>
> 단, 이 자동 변환은 **WebFlux** 환경에서만 동작한다.
> 현재 프로젝트의 **MVC(webmvc)** 에서는 `suspend fun`을 컨트롤러에 쓸 수 없다.
> → `build.gradle.kts`에서 `webmvc` → `webflux`로 변경 필요.

---

## 6. 코루틴 빌더 - 서비스에서 병렬 처리할 때 사용

### 이건 언제 쓰나?

위의 `MessageService`처럼 DB 하나만 호출하는 경우엔 `suspend fun`만으로 충분하다.
하지만 **여러 작업을 동시에 실행**해야 할 때 코루틴 빌더가 필요하다.

예: 주문 접수 시 재고 확인 + 결제 처리 + 알림 발송을 동시에 해야 하는 경우.

### `async` + `await` - 결과가 필요한 병렬 작업

**사용 위치**: 서비스 레이어에서 여러 suspend 함수를 동시에 호출할 때

```kotlin
// src/main/kotlin/com/example/demo/OrderService.kt

@Service
class OrderService(
    private val inventoryService: InventoryService,
    private val paymentService: PaymentService,
    private val notificationService: NotificationService
) {
    suspend fun createOrder(order: Order): Order {
        // coroutineScope: 자식 코루틴들의 스코프를 만든다
        // → 하나라도 실패하면 나머지 자동 취소
        coroutineScope {
            // async: 결과를 반환하는 코루틴을 시작한다
            // → 세 작업이 동시에 실행됨
            val inventory = async { inventoryService.checkAndDeduct("상품A", 1) }
            val payment   = async { paymentService.process(50000L) }
            val notify    = async { notificationService.send(1L, "주문 접수") }

            // await: 결과를 기다린다
            inventory.await()  // 재고 결과
            payment.await()    // 결제 결과
            notify.await()     // 알림 결과
        }
        // 여기까지 오면 세 작업 모두 성공
        return order.copy(status = "CONFIRMED")
    }
}
```

**시간 비교**:

```
순차 실행: 재고(1초) → 결제(1초) → 알림(1초) = 총 3초
병렬 실행: max(재고, 결제, 알림) = 약 1초
```

### `launch` - 결과가 필요 없는 작업 (fire-and-forget)

```kotlin
// 예: 주문 완료 후 로그를 비동기로 기록
coroutineScope {
    launch { auditLogService.log("주문 ${order.id} 완료") }  // 결과 안 기다림
    launch { metricsService.record("order.created") }          // 결과 안 기다림
}
```

### `runBlocking` - MVC에서 코루틴 진입점

WebFlux를 쓰면 필요 없지만, **현재 MVC 환경에서 코루틴을 쓰고 싶다면** 이것을 사용한다.

```kotlin
// MVC 컨트롤러에서 코루틴 호출 (WebFlux 전환 전 임시 방법)
@PostMapping("message")
fun post(@RequestBody message: Message): ResponseEntity<Message> {
    val savedMessage = runBlocking {
    //                  ↑ 코루틴 세계 진입 (스레드 블로킹)
        service.save(message)
    }
    return ResponseEntity.created(URI("/message/${savedMessage.id}")).body(savedMessage)
}
```

> **주의**: `runBlocking`은 스레드를 블로킹하므로 MVC의 스레드 풀을 점유한다.
> 코루틴의 논블로킹 이점이 사라지므로, 프로덕션에서는 WebFlux로 전환하는 것을 권장.
> 테스트 코드에서는 자유롭게 사용 가능.

---

## 7. 전체 변경 지도

현재 프로젝트에 코루틴을 적용하려면 아래 파일들을 변경해야 한다.

```
프로젝트 루트/
├── build.gradle.kts                          ← ① 의존성 변경
├── src/main/resources/
│   ├── application.properties                ← ② DB 설정 변경
│   └── schema.sql                            ← (변경 없음)
└── src/main/kotlin/com/example/demo/
    ├── DemoApplication.kt                    ← (변경 없음)
    ├── Message.kt                            ← (변경 없음)
    ├── MessageRepository.kt                  ← ③ CoroutineCrudRepository
    ├── MessageService.kt                     ← ④ suspend fun
    └── MessageController.kt                  ← ⑤ suspend fun
```

### 변경 순서와 이유

| 순서 | 파일 | 변경 내용 | 이유 |
|------|------|-----------|------|
| ① | `build.gradle.kts` | webmvc→webflux, data-jdbc→data-r2dbc, coroutine 추가 | 코루틴 인프라 준비 |
| ② | `application.properties` | datasource→r2dbc 설정 | R2DBC 드라이버 연결 |
| ③ | `MessageRepository.kt` | `CrudRepository` → `CoroutineCrudRepository` | DB 호출을 suspend로 |
| ④ | `MessageService.kt` | `fun` → `suspend fun` | Repository가 suspend이므로 |
| ⑤ | `MessageController.kt` | `fun` → `suspend fun` | Service가 suspend이므로 |

> **핵심 흐름**: 의존성 변경 → Repository 변경 → 나머지는 컴파일러가 알려줌.
> Repository를 `CoroutineCrudRepository`로 바꾸면 `findAll()`, `save()` 등이 `suspend`가 된다.
> 그러면 이걸 호출하는 Service에서 컴파일 에러가 나고, `suspend`를 붙이면 된다.
> Service가 `suspend`가 되면 Controller에서도 컴파일 에러가 나고, 마찬가지로 붙이면 된다.
> **에러를 따라가면 자연스럽게 전체가 코루틴으로 전환된다.**

---

## 8. 주의사항

### suspend 함수 안에서 블로킹 호출 금지

```kotlin
// ❌ 이렇게 하면 안 됨
suspend fun readFile(): String {
    return File("data.txt").readText()  // 블로킹 I/O → 스레드 점유
}

// ✅ 블로킹 작업은 Dispatchers.IO로 감싸기
suspend fun readFile(): String = withContext(Dispatchers.IO) {
    File("data.txt").readText()  // IO 전용 스레드 풀에서 실행
}
```

### GlobalScope 사용 금지

```kotlin
// ❌ 코루틴 누수 위험
GlobalScope.launch { doSomething() }

// ✅ 항상 스코프 안에서 시작
coroutineScope {
    launch { doSomething() }
}
```

### 예외 처리

```kotlin
// async에서 예외 발생 시 → await()에서 터짐
coroutineScope {
    val result = async { riskyOperation() }
    try {
        result.await()
    } catch (e: Exception) {
        // 여기서 처리
    }
}

// coroutineScope에서 자식 하나가 실패 → 나머지 자동 취소
// 이걸 막으려면 supervisorScope 사용
supervisorScope {
    val a = async { mightFail() }   // 실패해도
    val b = async { alwaysWork() }  // 이건 계속 실행됨
}
```

---

## 9. 요약 치트시트

```
"DB 호출을 논블로킹으로 바꾸고 싶다"
  → Repository를 CoroutineCrudRepository로 변경
  → 파일: MessageRepository.kt

"서비스 함수에서 suspend Repository를 호출해야 한다"
  → 서비스 함수에 suspend 붙이기
  → 파일: MessageService.kt

"컨트롤러에서 suspend 서비스를 호출해야 한다"
  → 컨트롤러 함수에 suspend 붙이기 (WebFlux 필요)
  → 파일: MessageController.kt

"여러 작업을 동시에 실행하고 싶다"
  → coroutineScope { async { } + await() }
  → 파일: OrderService.kt (새로 만드는 서비스)

"MVC에서 코루틴을 임시로 쓰고 싶다"
  → runBlocking { } 으로 감싸기 (비권장, 테스트용)

"블로킹 API를 suspend에서 써야 한다"
  → withContext(Dispatchers.IO) { } 로 감싸기
```

### 공식 문서

- [Kotlin Coroutines 가이드](https://kotlinlang.org/docs/coroutines-guide.html)
- [Spring WebFlux - Kotlin Coroutines](https://docs.spring.io/spring-framework/reference/languages/kotlin/coroutines.html)
- [Spring Data R2DBC - Kotlin Support](https://docs.spring.io/spring-data/r2dbc/reference/kotlin.html)
- [kotlinx.coroutines GitHub](https://github.com/Kotlin/kotlinx.coroutines)

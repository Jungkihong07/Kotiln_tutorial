# ResponseEntity와 HTTP 응답 처리
- Spring에서 HTTP 응답을 보다 세밀하게 제어하기 위해 `ResponseEntity`를 사용함.
- 일반적인 반환 타입(`String`, `List` 등)은 200 OK만 반환하지만, `ResponseEntity`는 상태 코드, 헤더, 본문을 모두 커스터마이징할 수 있음.

## 1. ResponseEntity란?
- `ResponseEntity`는 HTTP 응답의 상태 코드, 헤더, 본문을 포함한 완전한 HTTP 응답을 나타내는 래퍼 클래스임.
- 클라이언트에게 더 명확한 HTTP 응답을 제공할 수 있음.

## 2. 주요 사용 사례
- **200 OK**: `ResponseEntity.ok(body)`
  - 요청이 성공적으로 처리되었을 때 본문과 함께 반환함.
- **201 Created**: `ResponseEntity.created(location).body(body)`
  - 새로운 리소스가 생성되었을 때 사용하며, Location 헤더에 생성된 리소스의 URI를 포함함.
- **404 Not Found**: `ResponseEntity.notFound().build()`
  - 요청한 리소스를 찾을 수 없을 때 반환함.

## 3. Kotlin의 Null Safety와의 결합
> Kotlin의 nullable 타입(`Message?`)과 엘비스 연산자(`?:`)를 활용하여 null 여부에 따라 다른 응답을 반환할 수 있음.
>
> `let` 스코프 함수를 사용하면 null이 아닐 때만 특정 로직을 수행하고, null일 경우 대체 값을 반환할 수 있음.

## 4. 샘플 코드
[ResponseEntity 사용 예시 - MessageController](../src/main/kotlin/com/example/demo/MessageController.kt:38-51)
```kotlin
@PostMapping("message")
fun post(@RequestBody message: Message) : ResponseEntity<Message>{
    val savedMessage = service.save(message)
    // 201 Created 응답과 함께 Location 헤더에 생성된 리소스 경로 설정
    return ResponseEntity.created(URI("/message/${savedMessage.id}")).body(savedMessage)
}

@GetMapping("/{id}")
fun getMessage(@PathVariable id: String): ResponseEntity<Message> =
    service.findMessageById(id).toResponseEntity()

// Null Safety를 활용한 응답 처리
private fun Message?.toResponseEntity() : ResponseEntity<Message> =
    // message가 null이 아니면 200 OK, null이면 404 Not Found 반환
    this?.let { ResponseEntity.ok(it) } ?: ResponseEntity.notFound().build()
```

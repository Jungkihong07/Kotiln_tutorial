# CrudRepository save() 함수
- Spring Data의 `save()` 메서드는 **id의 존재 여부**에 따라 insert와 update를 자동으로 구분함.
- 새 객체를 삽입할 때는 id가 null이어야 하며, id가 있으면 기존 데이터를 업데이트하는 것으로 간주함.

## 1. save() 동작 원리
- `save()`는 다음과 같은 로직으로 동작함:
  - **id가 null인 경우**: 새로운 데이터를 INSERT
  - **id가 null이 아닌 경우**: 기존 데이터를 UPDATE
- INSERT 작업 후, 데이터베이스에서 생성된 id가 객체에 자동으로 할당됨.

## 2. id 속성은 왜 var로 선언해야 하는가?
> INSERT 작업 후 데이터베이스에서 생성된 id 값이 객체의 id 속성에 다시 할당되어야 하기 때문에, id는 **가변(mutable)** 속성이어야 함.
>
> 하지만 일반적으로 **불변성(immutability)**을 유지하기 위해 `val`로 선언하고, id를 nullable(`String?`)로 설정한 후 초기값을 null로 두는 방식을 선호함.

## 3. Message 클래스의 id 선언 방식
- `@Id val id: String? = null`로 선언하여 불변성을 유지하면서도 null 허용
- 삽입 시에는 id가 null이고, 삽입 후 새로운 객체가 생성된 id를 포함하여 반환됨
- Kotlin의 `copy()` 메서드를 활용하면 불변 객체를 유지하면서도 id를 추가할 수 있음

## 4. 샘플 코드
[Message 클래스 선언](../src/main/kotlin/com/example/demo/Message.kt:19)
```kotlin
@Table("messages")
data class Message(val text: String, @Id val id: String? = null)
```

[MessageService save() 메서드](../src/main/kotlin/com/example/demo/MessageService.kt:20-26)
```kotlin
fun save(message: Message): Message {
    // CrudRepository의 save()는 id가 null이면 INSERT, 있으면 UPDATE
    val id = message.id ?: randomUUID().toString() // id가 없으면 새로 생성
    db.update(
        "insert into messages (id, text) values (?, ?)",
        id, message.text
    )
    return message.copy(id = id) // 생성된 id가 포함된 새 객체 반환
}
```

## 5. 주의사항
- id가 null이 아닌 상태로 `save()`를 호출하면 **UPDATE**로 동작함
- 따라서 새로운 데이터를 삽입할 때는 반드시 id를 null로 설정해야 함
- 불변성을 유지하려면 `copy()` 메서드를 활용하여 새로운 객체를 반환하는 방식을 사용함

# Trailing Lambda and SAM Conversion

## SAM Conversion (Single Abstract Method)

- SAM 인터페이스는 하나의 추상 메서드만 가진 인터페이스를 의미함.
- Kotlin에서는 SAM 인터페이스를 람다 표현식으로 간결하게 구현할 수 있음.
- 컴파일러가 람다를 해당 인터페이스로 자동 변환해주는 기능을 SAM Conversion이라고 함.

### 동작 원리

1. **인터페이스 명시 방식**
   - 원래는 인터페이스 이름을 명시하고 람다를 전달함.
   ```kotlin
   db.query("...", RowMapper { ... })
   ```

2. **SAM Conversion 적용**
   - 함수 파라미터 타입으로 어떤 인터페이스가 필요한지 컴파일러가 알고 있으므로, 인터페이스 이름을 생략 가능함.
   ```kotlin
   db.query("...", { ... })
   ```

## Trailing Lambda (후행 람다)

- Kotlin의 관례: 함수의 마지막 파라미터가 함수 타입이면, 해당 람다 표현식을 괄호 밖으로 빼낼 수 있음.
- 이를 통해 코드의 가독성을 크게 향상시킬 수 있음.

### 변환 과정

1. **일반 함수 호출**
   ```kotlin
   db.query("SELECT * FROM messages", { rs, rowNum ->
       Message(rs.getString("id"), rs.getString("text"))
   })
   ```

2. **Trailing Lambda 적용**
   ```kotlin
   db.query("SELECT * FROM messages") { rs, rowNum ->
       Message(rs.getString("id"), rs.getString("text"))
   }
   ```

### 사용 예시: JdbcTemplate의 query 함수

- `findMessages()` 함수는 `JdbcTemplate` 클래스의 `query()` 함수를 호출함.
- `query()` 함수는 두 개의 인수를 받음:
  1. SQL 쿼리 (String)
  2. 한 행당 하나의 객체를 매핑하는 콜백 (RowMapper)

```kotlin
// RowMapper는 SAM 인터페이스
fun findMessages(): List<Message> {
    return db.query("SELECT * FROM messages") { rs, rowNum ->
        Message(rs.getString("id"), rs.getString("text"))
    }
}
```

## 주요 특징

1. **코드 간결성**
   - SAM Conversion과 Trailing Lambda를 함께 사용하면 코드가 매우 간결해짐.
   - 불필요한 보일러플레이트 코드를 제거할 수 있음.

2. **가독성 향상**
   - 람다가 괄호 밖에 있으면 마치 언어의 내장 구문처럼 보여 자연스러움.
   - 특히 DSL(Domain Specific Language) 작성 시 유용함.

3. **Java 상호운용성**
   - Java의 함수형 인터페이스(FunctionalInterface)에도 동일하게 적용됨.
   - Spring Framework처럼 Java 기반 라이브러리를 사용할 때 큰 장점이 됨.

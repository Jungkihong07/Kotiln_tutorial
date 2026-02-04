# Spring Boot + Kotlin Demo

[Kotlin 공식 튜토리얼](https://kotlinlang.org/docs/jvm-get-started-spring-boot.html) 기반 학습 프로젝트

## 기술 스택

- Kotlin 2.2.21
- Spring Boot 4.0.2
- Spring Data JDBC
- H2 Database

## 프로젝트 구조

```
src/main/kotlin/com/example/demo/
├── DemoApplication.kt    # 애플리케이션 진입점
├── Message.kt            # Data Class (엔티티)
├── MessageController.kt  # REST Controller
├── MessageService.kt     # 서비스 레이어
└── MessageRepository.kt  # CrudRepository 인터페이스
```

## API 엔드포인트

| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/list_message` | 모든 메시지 조회 |
| GET | `/{id}` | ID로 메시지 조회 |
| POST | `/message` | 새 메시지 저장 |

## 실행 방법

```bash
./gradlew bootRun
```

## 테스트 (requests.http)

```http
### 메시지 저장
POST http://localhost:8080/message
Content-Type: application/json

{"text": "Hello!"}

### 전체 조회
GET http://localhost:8080/list_message
```

## 핵심 학습 내용

- **Data Class**: `data class Message(val text: String, @Id val id: String? = null)`
- **CrudRepository**: Spring Data JDBC의 CRUD 추상화
- **ResponseEntity**: HTTP 응답 커스터마이징
- **Nullable 처리**: `?.let { } ?:` 패턴으로 null 안전 처리

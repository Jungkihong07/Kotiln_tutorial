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

| 주제 | 핵심 요약 | 문서 |
|------|----------|------|
| **Data Class** | `equals`, `hashCode`, `toString`, `copy` 등을 컴파일러가 자동 생성. 한 줄로 DTO 완성 | [docs/data_class.md](docs/data_class.md) |
| **CrudRepository save()** | id가 null이면 INSERT, 있으면 UPDATE. 불변성 유지를 위해 `val id: String? = null`로 선언 | [docs/crud_repository_save.md](docs/crud_repository_save.md) |
| **ResponseEntity** | HTTP 상태 코드(200, 201, 404)와 헤더를 세밀하게 제어. Kotlin의 `?.let { } ?:` 패턴으로 null 안전 응답 처리 | [docs/response_entity.md](docs/response_entity.md) |
| **Trailing Lambda & SAM** | 마지막 파라미터가 함수 타입이면 괄호 밖으로 람다를 빼낼 수 있음. SAM 인터페이스는 람다로 자동 변환 | [docs/trailing-lambda-sam.md](docs/trailing-lambda-sam.md) |
| **vararg** | `vararg` 키워드로 가변 인자 함수 정의. 배열을 넘길 때는 스프레드 연산자(`*`) 사용 | [docs/vararg.md](docs/vararg.md) |

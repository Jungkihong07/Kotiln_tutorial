# Data Class
- 일반적인 클래스(Java의 DTO 등)을 만들 때, 우리는 객체의 값을 비교(`equals`), 해시 기반 컬렉션에 넣거나 (`hashCode`), 내용을 예쁘게 출력하기 위해(`toString`) 수십 줄의 코드를 직접 작성해야 했음.
- 그러나 이 코드에서는 `data class`에서 컴파일러가 자동으로 생성해줌.

## 1. 자동 생성 핵심 기능
- `equals()`
  - 객체의 참조 주소가 아닌, 내부 프로퍼티 값들이 모두 같은지 비교함. 
- `hashCode()`
  - `equals()`의 결과가 true라면 동일한 해시값을 반환하도록 설계되어, `HashMap` 등에서 안전하게 사용됨.
- `toString()`
  - `User(name=Jay, age=25)` 처럼 읽기 쉬운 형태로 자동 변환됨.
- `copy()`
  - 객체의 불변성을 유지하면서 특정 프로퍼티만 바꿔서 새 객체를 만들 때 매우 유용함.
- `commentN()`
  - 구조 분해 할당을 가능하게 함.

## 2. JVM 구조와 메모리 관점
> JVM에서 일반 객체 비교(`==`)는 메모리 주소값을 비교하지만, `data class`의 `equals`는 각 필드를 순회하며 값을 비교하도록 바이트코드가 생성됨.
> 
> 또한 `copy()`메서드는 얉은 복사 방식으로 구현되어 새로운 객체를 힙(Heap) 영역에 생성됨.
>

## 3. 선언 조건 (PDF 핵심 제약)
- 기본 생성자에는 최소 하나 이상의 파라미터가 있어야 함.
- 모든 생성자 파라미터는 `val` 또는 `var`로 명시되어야 함.
- `abstract`, `open`, `sealed`, `inner` 클래스일 수도 있음.

## 4. 샘플 코드 
[data class 코드 - dto 예시](../src/main/kotlin/com/example/demo/Message.kt)
```kotlin
// Kotlin: 단 한 줄로 끝남
data class User(val name: String, val age: Int)

fun main() {
val user1 = User("Jay", 25)
val user2 = user1.copy(age = 26) // age만 바꿔서 복사

    println(user1) // User(name=Jay, age=25) 자동 출력
    println(user1 == user2) // false (값 비교)
}
```
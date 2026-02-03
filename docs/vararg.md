# vararg

- Kotlin 에서 함수를 정의할 때, 호출하는 쪽에서 인자의 개수를 정하지 않고 자유롭게 넣게 하고 싶을 때가 있음.
- 이때 사용하는 키워드가 `vararg`

1. 기본 동작 원리
   1. 파라미터 앞에 vararg 수식어를 붙이면, 해당 파라미터는 함수 내부에서 배열 (Array)로 취급됨.
      - 예를 들어 `vararg strings: String`이라고 선언하면, 함수 안에서 `strings`의 타입은 Array<String>이 됨.
2. 메모리와 JVM 수준의 이해 
   1. JVM 환경에서 `vararg`는 실제 배열 객체를 생성하여 전달함. 따라서 함수 내부에서 for 루프를 통해 이 인자들을 하나씩 꺼내올 수 있음.
        - 성능 팁 : 가변 인자를 사용하면 호출시마다 새로운 배열 객체가 생성되므로, 성능이 극도로 중요한 루프 안에서는 주의가 필요함.
        - 그러나 일반적인 비즈니스 로직에서는 코드의 유연성을 획기적으로 높여줌.
3. 스프레드 연산자 `Spread Operator *`
    - 이미 배열로 가지고 있는 데이터를 `vararg` 파라미터에 통째로 넘기고 싶을 때는 어떻게 해야 할까?
    - 그냥 넣으면 타입 불일치 발생함.
    - 이때 배열 이름 앞에 별표 (*)를 붙여주는데, 이를 스프레드 연산자라고 함.
4. 제약 사항
    - 한 함수 정의 내에서 `vararg` 파리미터는 보통 하나만 가질 수 있음.

## 코드 예시
[코드 예시](../src/main/kotlin/com/example/demo/test/varargTest.kt)
```kotlin
fun sum(vararg ints: Int): Int {
    var accumulator = 0
    for (i in ints){
        accumulator += i
    }
    return accumulator
}
```


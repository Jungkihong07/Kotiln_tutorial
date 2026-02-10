# Coroutine (코루틴)

- 코루틴은 Kotlin에서 제공하는 **경량 스레드(lightweight thread)** 개념으로, 비동기 프로그래밍을 간결하고 안전하게 작성할 수 있도록 도와줌.
- OS 스레드를 직접 생성하지 않고, 하나의 스레드 위에서 여러 코루틴이 협력적으로 실행됨.
- [Kotlin 공식 문서 - Coroutines basics](https://kotlinlang.org/docs/coroutines-basics.html)

## 1. 코루틴이란?

- 코루틴은 **일시 중단(suspend)** 이 가능한 실행 단위임.
- 스레드와 달리 코루틴은 OS 자원을 직접 점유하지 않아 수천~수만 개를 동시에 실행할 수 있음.

> **스레드 vs 코루틴**
>
> | 구분 | 스레드 | 코루틴 |
> |------|--------|--------|
> | 생성 비용 | 높음 (OS 스레드 할당) | 낮음 (힙 메모리에 상태 저장) |
> | 전환 방식 | OS 커널이 선점형으로 전환 | 코루틴이 자발적으로 양보 (협력형) |
> | 동시 실행 수 | 수백~수천 개 한계 | 수만~수십만 개 가능 |
> | 블로킹 | 스레드 자체가 블로킹됨 | 중단 후 스레드를 반환하여 재사용 |

## 2. 핵심 빌더

코루틴을 생성하는 세 가지 주요 빌더가 있음.

### runBlocking
- 현재 스레드를 **블로킹**하며 코루틴을 실행함.
- 주로 `main()` 함수나 테스트 코드에서 코루틴 세계와 일반 코드를 연결할 때 사용함.

```kotlin
import kotlinx.coroutines.*

fun main() = runBlocking {
    println("Hello from coroutine!") // 코루틴 내부
}
```

### launch
- 결과를 반환하지 않는 코루틴을 시작함 (fire-and-forget).
- `Job` 객체를 반환하여 코루틴의 생명주기를 관리할 수 있음.

```kotlin
fun main() = runBlocking {
    val job = launch {
        delay(1000L)
        println("World!")
    }
    println("Hello,")
    job.join() // 코루틴이 완료될 때까지 대기
}
// 출력: Hello, World!
```

### async / await
- 결과값을 반환하는 코루틴을 시작함.
- `Deferred<T>` 객체를 반환하며, `await()`로 결과를 받을 수 있음.
- 여러 비동기 작업을 **병렬로 실행**할 때 유용함.

```kotlin
fun main() = runBlocking {
    val deferred1 = async { loadData1() }
    val deferred2 = async { loadData2() }

    val result = deferred1.await() + deferred2.await() // 병렬 실행 후 합산
    println(result)
}
```

- [Kotlin 공식 문서 - Coroutine builder](https://kotlinlang.org/docs/coroutines-basics.html#structured-concurrency)

## 3. suspend 함수

- `suspend` 키워드가 붙은 함수는 코루틴 내부에서만 호출할 수 있으며, 실행 도중 **일시 중단**되었다가 **재개**될 수 있음.
- 중단 시점에 스레드를 반환하므로 다른 코루틴이 해당 스레드를 사용할 수 있음.

```kotlin
suspend fun fetchUserData(): String {
    delay(1000L) // 1초 중단 (스레드를 블로킹하지 않음)
    return "User Data"
}

fun main() = runBlocking {
    val data = fetchUserData()
    println(data)
}
```

> **suspend 함수의 내부 동작**
>
> 컴파일러는 `suspend` 함수를 **Continuation Passing Style(CPS)** 로 변환함.
> 함수의 상태(로컬 변수, 실행 지점)가 `Continuation` 객체에 저장되어, 중단 후에도 이전 상태에서 정확히 재개할 수 있음.

- [Kotlin 공식 문서 - Composing suspending functions](https://kotlinlang.org/docs/composing-suspending-functions.html)

## 4. CoroutineScope과 구조화된 동시성

- **구조화된 동시성(Structured Concurrency)** 은 코루틴의 생명주기를 부모-자식 관계로 관리하는 원칙임.
- 부모 코루틴이 취소되면 모든 자식 코루틴도 자동으로 취소됨.
- 자식 코루틴에서 예외가 발생하면 부모로 전파됨.

```kotlin
fun main() = runBlocking { // 부모 CoroutineScope
    launch { // 자식 코루틴 1
        delay(500L)
        println("Task 1 완료")
    }
    launch { // 자식 코루틴 2
        delay(300L)
        println("Task 2 완료")
    }
    println("모든 자식 코루틴 대기 중...")
} // runBlocking은 모든 자식이 완료될 때까지 대기
// 출력:
// 모든 자식 코루틴 대기 중...
// Task 2 완료
// Task 1 완료
```

> **coroutineScope vs runBlocking**
>
> `runBlocking`은 현재 스레드를 **블로킹**하지만, `coroutineScope`는 현재 코루틴을 **중단**만 함.
> 따라서 `coroutineScope`는 suspend 함수 내에서 안전하게 사용할 수 있음.

- [Kotlin 공식 문서 - Coroutine scope](https://kotlinlang.org/docs/coroutines-basics.html#scope-builder)

## 5. 코드 예시

### 순차 실행 vs 병렬 실행 비교

```kotlin
import kotlinx.coroutines.*
import kotlin.system.measureTimeMillis

suspend fun task1(): Int {
    delay(1000L) // 네트워크 호출 시뮬레이션
    return 10
}

suspend fun task2(): Int {
    delay(1000L) // DB 조회 시뮬레이션
    return 20
}

fun main() = runBlocking {
    // 순차 실행: 약 2초 소요
    val sequentialTime = measureTimeMillis {
        val a = task1()
        val b = task2()
        println("순차 결과: ${a + b}")
    }
    println("순차 실행 시간: ${sequentialTime}ms")

    // 병렬 실행: 약 1초 소요
    val parallelTime = measureTimeMillis {
        val a = async { task1() }
        val b = async { task2() }
        println("병렬 결과: ${a.await() + b.await()}")
    }
    println("병렬 실행 시간: ${parallelTime}ms")
}
```

### 코루틴 취소 예시

```kotlin
fun main() = runBlocking {
    val job = launch {
        repeat(1000) { i ->
            println("작업 중... $i")
            delay(500L)
        }
    }

    delay(1300L)
    println("취소 요청")
    job.cancelAndJoin() // 코루틴 취소 후 완료 대기
    println("취소 완료")
}
// 출력:
// 작업 중... 0
// 작업 중... 1
// 작업 중... 2
// 취소 요청
// 취소 완료
```

- [Kotlin 공식 문서 - Cancellation and timeouts](https://kotlinlang.org/docs/cancellation-and-timeouts.html)

## 6. 주의사항

1. **`runBlocking`은 프로덕션 코드에서 지양**
   - 스레드를 블로킹하므로 서버 환경에서 성능 저하를 유발할 수 있음.
   - Spring WebFlux, Ktor 등의 프레임워크에서는 자체 코루틴 지원을 활용할 것.

2. **`GlobalScope` 사용 금지**
   - `GlobalScope.launch`는 구조화된 동시성을 깨뜨려 코루틴 누수가 발생할 수 있음.
   - 항상 적절한 `CoroutineScope` 내에서 코루틴을 시작할 것.

3. **suspend 함수 내에서 블로킹 호출 금지**
   - `Thread.sleep()`, 블로킹 I/O 등을 suspend 함수에서 직접 호출하면 스레드가 점유됨.
   - 블로킹 작업이 필요하면 `withContext(Dispatchers.IO)`로 감쌀 것.

   ```kotlin
   suspend fun readFile(): String = withContext(Dispatchers.IO) {
       File("data.txt").readText() // 블로킹 I/O를 IO 디스패처에서 실행
   }
   ```

4. **예외 처리에 주의**
   - `launch`에서 발생한 예외는 부모로 전파되어 다른 자식 코루틴도 취소됨.
   - `async`에서 발생한 예외는 `await()` 호출 시 던져짐.
   - `SupervisorJob`이나 `CoroutineExceptionHandler`를 활용하여 예외 전파를 제어할 수 있음.

- [Kotlin 공식 문서 - Exception handling](https://kotlinlang.org/docs/exception-handling.html)

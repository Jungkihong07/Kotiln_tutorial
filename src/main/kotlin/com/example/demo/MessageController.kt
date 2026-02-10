package com.example.demo

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.net.URI

@RestController
@RequestMapping("/")
class MessageController(private val service: MessageService) {


    /* 입력값의 타입을 따로 선언하지 않아도, name을 통해서 직접적으로 타입 추론을 하여 타입을 결정함.*/
    @GetMapping("name")
    suspend fun index(@RequestParam("name") name: String) = "Hello, $name!"

    /*Kotlin 표준 라이브러리는 기본 컬렉션 유형인 집합, 리스트, 맵에 대한 구현을 제공
    * 각 컬렉션 유형은 읽기 전용이거나 변경 가능함.
    * listOf : 읽기 전용
    * mutableListOf() : 쓰기까지 가능.
    * */
    @GetMapping("static_list_message")
    suspend fun staticListMessages() = listOf(
        Message("1", "Hello, Kotlin!"),
        Message("2", "Hello, Spring Boot!"),
        Message("3", "Hello, Spring Framework!")
    )

    @GetMapping("list_message")
    suspend fun listMessages() = ResponseEntity.ok(service.findMessages())

    @GetMapping("/{id}")
    suspend fun getMessage(@PathVariable id: String): ResponseEntity<Message> =
        service.findMessageById(id).toResponseEntity()

    @PostMapping("message")
    suspend fun post(@RequestBody message: Message): ResponseEntity<Message> {
        val savedMessage = service.save(message)
        /* created를 사용하여 201 응답 코드를 만들어내고, 생성된 자원의 컨텍스트 경로를 나타내는 위치를 헤더로 설정함.*/
        return ResponseEntity.created(URI("/message/${savedMessage.id}")).body(savedMessage)
    }

    /*ResponseEntity는 상태 코드, 헤더, 본문을 포함한 HTTP 응답을 나타냅니다.
    * 이 래퍼는 콘텐츠를 더 잘 제어할 수 있는 맞춤형 HTTP 응답을 클라이언트에 보낼 수
    * 있는 일반적인 래퍼입니다.*/
    private fun Message?.toResponseEntity(): ResponseEntity<Message> =
        /* 만약 message 가 null일 경우, response code는 404를 뱉어냄*/
        this?.let { ResponseEntity.ok(it) } ?: ResponseEntity.notFound().build()
}
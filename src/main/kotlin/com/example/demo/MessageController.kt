package com.example.demo

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
class MessageController {

    /* 입력값의 타입을 따로 선언하지 않아도, name을 통해서 직접적으로 타입 추론을 하여 타입을 결정함.*/
    @GetMapping("/")
    fun index(@RequestParam("name") name: String) = "Hello, $name!"
}
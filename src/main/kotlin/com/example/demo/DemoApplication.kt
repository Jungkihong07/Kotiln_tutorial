package com.example.demo

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication


/*
* Kotiln에서는 클래스에 멤버가 포함되어 있지 않다면, 클래스 본문 `{}`을 완전히 생략할 수 있음.
* */
@SpringBootApplication
class DemoApplication


/* 해당 함수는 애플리케이션의 진입점임. 클래스 외부의 최상위 함수로 선언됨.
* main 함수는 스프링의 runapplication 을 호출시켜 spring 프레임워크로 애플리케이션을 시작함.*/
fun main(args: Array<String>) {
    /*
    * runApplication의 선언문을 확인하면, 함수 매개변수가 vararg로 선언되어 있음을 확인할 수 있음.
    * [docs.vararg.md]는 호출하는 쪽에서 인자의 개수를 정하지 않고 자유롭게 넣고 싶을 때 사용
     */
    runApplication<DemoApplication>(*args)
}

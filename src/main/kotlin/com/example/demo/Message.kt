package com.example.demo

import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table

/*Data Classes
* 데이터 클래스의 주요 목적은 데이터를 저장하는 것
* 이러한 클래스는 `data` 키워드로 표시되며, 일부 표준 기능과 유틸리티 함수는
* 종종 클래스 구조에서 기계적으로 유도할 수 있음.
*
* 해당 예시에서 Message 클래스는 데이터 클래스로 선언했는데, 이 클래스의 주요 목적은 데이터를 저장하는 것
*
* 추가로 val로 선언함으로써 getter만 동작하게 구현함. val은 수정이 안됨.
*
* String?을 함으로써 ?은 nullable 을 허용해줌.
* */

@Table("MESSAGES")
data class Message(
    val text: String,
    @Id val id: String? = null
)

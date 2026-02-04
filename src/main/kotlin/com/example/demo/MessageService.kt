package com.example.demo

import org.springframework.jdbc.core.JdbcTemplate
/* 밑에 query 라이브러리를 입력해야 오류가 나지 않음. 그냥 db.query를 할 경우 list 값을 가져오므로 단일로 가져와야 하나, 다음 라이브러리를 활용하면 단일로 간주하여 구현 가능.*/
import org.springframework.jdbc.core.query
import org.springframework.stereotype.Service
import java.util.UUID


@Service
class MessageService(private val db: JdbcTemplate) {

    fun findMessages() : List<Message> = db.query("select * from messages"){
        /*오류가 날 것이라 예상, 왜냐하면 message 필드가 아니라 text 필드이기 때문. */
        response, _ -> Message(response.getString("id"),
        response.getString("text"))
    }

    fun save(message: Message): Message {
        /* `?:` message.id가 null이라면 UUID.randomUUID().toString()을 뱉어냄.*/
        val id = message.id ?: UUID.randomUUID().toString() // generate new id if it is null
        db.update(
            "insert into messages values (?,?)",
            id, message.text
        )
        return message.copy(id = id) // 생성한 id가 포함된 새 객체 반환
    }

    /*db.query 메서드의 세번째 인수는 RowMapper 인스턴스로, 람다로 구현되어 있음. 또한 두 번째 매개변수는 가변 변수로 선언됨.
    * */
    fun findMessageById(id: String): Message? = db.query("select * from messages where id = ?", id) { response, _ ->
        Message(response.getString("id"), response.getString("text"))
    }.singleOrNull()

}
package com.example.demo

import org.springframework.jdbc.core.JdbcTemplate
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

}
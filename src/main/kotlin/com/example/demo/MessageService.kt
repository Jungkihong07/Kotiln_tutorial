package com.example.demo

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service

@Service
class MessageService(private val db: JdbcTemplate) {

    fun findMessages() : List<Message> = db.query("select * from messages"){
        /*오류가 날 것이라 예상, 왜냐하면 message 필드가 아니라 text 필드이기 때문. */
        response, _ -> Message(response.getString("id"),
        response.getString("message"))
    }

    fun save(message: Message): Message {
        db.update(
            "insert into messages values (?,?)",
            message.id, message.text
        )
        return message
    }

}
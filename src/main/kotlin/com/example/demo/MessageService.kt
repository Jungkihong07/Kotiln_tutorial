package com.example.demo

import kotlinx.coroutines.flow.toList
import org.springframework.stereotype.Service


@Service
class MessageService(private val db: MessageRepository) {

    suspend fun findMessages(): List<Message> = db.findAll().toList()


    suspend fun findMessageById(id: String): Message? = db.findById(id)

    /*Crud Repository의 save는 새 객체가 데이터베이스에 ID가 없다는 가정 하에 작동합니다.
    * 따라서 삽입 시 ID는 null이어야 합니다.
    * */
    suspend fun save(message: Message): Message = db.save(message)


}
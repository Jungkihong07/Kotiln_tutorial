package com.example.demo

import com.example.demo.MessageRepository
import kotlinx.coroutines.flow.toList
/*findByIdOrNull() 함수는 Spring Data JDBC의 CrudRepository 인터페이스의 확장 함수입니다.*/
import org.springframework.data.repository.findByIdOrNull
import org.springframework.jdbc.core.JdbcTemplate
/* 밑에 query 라이브러리를 입력해야 오류가 나지 않음. 그냥 db.query를 할 경우 list 값을 가져오므로 단일로 가져와야 하나, 다음 라이브러리를 활용하면 단일로 간주하여 구현 가능.*/
import org.springframework.jdbc.core.query
import org.springframework.stereotype.Service
import java.util.UUID


@Service
class MessageService(private val db: MessageRepository) {

    suspend fun findMessages(): List<Message> = db.findAll().toList()


    suspend fun findMessageById(id: String): Message? = db.findById(id)

    /*Crud Repository의 save는 새 객체가 데이터베이스에 ID가 없다는 가정 하에 작동합니다.
    * 따라서 삽입 시 ID는 null이어야 합니다.
    * */
    suspend fun save(message: Message): Message = db.save(message)


}
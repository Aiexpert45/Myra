package com.myra.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<Conversation>>

    @Query("SELECT id FROM conversations ORDER BY updatedAt DESC LIMIT 1")
    suspend fun latestId(): Long?

    @Insert
    suspend fun insert(c: Conversation): Long

    @Query("UPDATE conversations SET updatedAt = :t WHERE id = :id")
    suspend fun touch(id: Long, t: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :cid ORDER BY createdAt ASC, id ASC")
    fun observe(cid: Long): Flow<List<Message>>

    @Query("SELECT * FROM messages WHERE conversationId = :cid ORDER BY createdAt DESC, id DESC LIMIT :n")
    suspend fun recent(cid: Long, n: Int): List<Message>

    @Insert
    suspend fun insert(m: Message): Long

    @Query("DELETE FROM messages WHERE conversationId = :cid")
    suspend fun clear(cid: Long)
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<MemoryItem>>

    @Query("SELECT * FROM memories ORDER BY createdAt ASC")
    suspend fun getAll(): List<MemoryItem>

    @Insert
    suspend fun insert(m: MemoryItem): Long

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM memories")
    suspend fun deleteAll()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY done ASC, createdAt DESC")
    fun observeAll(): Flow<List<TaskItem>>

    @Insert
    suspend fun insert(t: TaskItem): Long

    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)
}

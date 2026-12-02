package com.myra.ai.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Conversation::class, Message::class, MemoryItem::class, TaskItem::class],
    version = 1,
    exportSchema = false
)
abstract class MyraDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun memoryDao(): MemoryDao
    abstract fun taskDao(): TaskDao

    companion object {
        fun build(ctx: Context): MyraDatabase =
            Room.databaseBuilder(ctx.applicationContext, MyraDatabase::class.java, "myra.db").build()
    }
}

package com.example.myapplication.data.dao

import androidx.room.*
import com.example.myapplication.data.entity.TodoEntity

@Dao
interface TodoDao {

    @Insert
    suspend fun insert(todo: TodoEntity)

    @Update
    suspend fun update(todo: TodoEntity)

    @Delete
    suspend fun delete(todo: TodoEntity)

    @Query("SELECT * FROM todos WHERE todoDate = :date")
    suspend fun getTodosByDate(date: String): List<TodoEntity>
}

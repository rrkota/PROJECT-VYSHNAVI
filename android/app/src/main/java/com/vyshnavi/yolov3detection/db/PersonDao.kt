package com.vyshnavi.yolov3detection.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface PersonDao {
    @Insert
    suspend fun insert(person: Person): Long

    @Query("SELECT * FROM persons ORDER BY name")
    suspend fun getAll(): List<Person>

    @Query("SELECT * FROM persons WHERE embedding IS NOT NULL")
    suspend fun getAllWithEmbeddings(): List<Person>

    @Query("DELETE FROM persons WHERE id = :id")
    suspend fun deleteById(id: Long)
}

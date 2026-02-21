package com.vyshnavi.yolov3detection.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "persons")
data class Person(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Path to face photo in app storage (e.g. filesDir/faces/name.jpg). */
    val photoPath: String? = null,
    /** Face embedding as comma-separated floats (from TFLite face model); null if not computed. */
    val embedding: String? = null
)

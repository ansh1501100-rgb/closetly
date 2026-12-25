package com.closetly.app.core.database

import androidx.room.TypeConverter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
    private val listStringType = Types.newParameterizedType(List::class.java, String::class.java)
    private val listStringAdapter = moshi.adapter<List<String>>(listStringType)

    @TypeConverter
    fun fromStringList(value: List<String>): String = listStringAdapter.toJson(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        listStringAdapter.fromJson(value) ?: emptyList()
}

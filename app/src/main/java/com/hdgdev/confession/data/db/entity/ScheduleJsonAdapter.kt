package com.hdgdev.confession.data.db.entity

import com.hdgdev.confession.domain.model.Schedule
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object ScheduleJsonAdapter {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val listScheduleAdapter: JsonAdapter<List<Schedule>> =
        moshi.adapter(Types.newParameterizedType(List::class.java, Schedule::class.java))

    fun serialize(schedules: List<Schedule>): String {
        return listScheduleAdapter.toJson(schedules)
    }

    fun deserialize(json: String): List<Schedule> {
        return listScheduleAdapter.fromJson(json) ?: emptyList()
    }
}
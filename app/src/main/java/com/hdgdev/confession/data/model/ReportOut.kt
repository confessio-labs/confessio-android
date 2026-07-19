package com.hdgdev.confession.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ReportOut(
    val created_at: String,
    val feedback_type: FeedbackTypeEnum,
    val comment: String? = null,
    val sub_reports: List<ReportOut> = emptyList()
)

enum class FeedbackTypeEnum {
    good, outdated, error, comment
}
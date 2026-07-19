package com.hdgdev.confession.data.model

import com.squareup.moshi.Json

enum class SourceTypeEnum {
    @Json(name = "parsing")
    PARSING,

    @Json(name = "oclocher")
    OCLOCHER
}
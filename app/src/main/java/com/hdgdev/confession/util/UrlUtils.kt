package com.hdgdev.confession.util

import java.util.UUID

object UrlUtils {
    private val CHURCH_UUID_REGEX = Regex("/church(?:es)?/([a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12})", RegexOption.IGNORE_CASE)
    private val DIOCESE_UUID_REGEX = Regex("/diocese[s]?/([a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12})", RegexOption.IGNORE_CASE)

    fun extractChurchUuidFromUrl(url: String): UUID? {
        val match = CHURCH_UUID_REGEX.find(url)
        return match?.groupValues?.getOrNull(1)?.let { UUID.fromString(it) }
    }

    fun extractDioceseUuidFromUrl(url: String): UUID? {
        val match = DIOCESE_UUID_REGEX.find(url)
        return match?.groupValues?.getOrNull(1)?.let { UUID.fromString(it) }
    }
}

package com.lucianbc.receiptscan.domain.export

import java.net.URI

object ExportUrlValidator {
    fun isValidDownloadUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return try {
            val uri = URI(url.trim())
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (e: Exception) {
            false
        }
    }
}

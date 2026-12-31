package com.lucianbc.receiptscan.domain.drafts

class DraftValidationException(
    val missingFields: Set<Field>
) : IllegalStateException("Draft validation failed: missing ${missingFields.joinToString()}") {
    enum class Field {
        MERCHANT_NAME,
        TOTAL
    }
}

object DraftValidator {
    fun validate(draft: Draft) {
        val missing = mutableSetOf<DraftValidationException.Field>()
        if (draft.merchantName.isNullOrBlank()) {
            missing.add(DraftValidationException.Field.MERCHANT_NAME)
        }
        val total = draft.total
        if (total == null || !total.isFinite()) {
            missing.add(DraftValidationException.Field.TOTAL)
        }
        if (missing.isNotEmpty()) {
            throw DraftValidationException(missing)
        }
    }
}

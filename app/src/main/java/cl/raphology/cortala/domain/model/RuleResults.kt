package cl.raphology.cortala.domain.model

sealed interface AddRuleResult {
    data object Added : AddRuleResult
    data object Duplicate : AddRuleResult
    data object Invalid : AddRuleResult
}

data class BulkImportResult(
    val insertedCount: Int,
    val duplicateCount: Int,
    val invalidCount: Int
)

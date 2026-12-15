package cl.raphology.cortala.data.mapper

import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule

fun BlockedRuleEntity.toDomain(): BlockedRule {
    return BlockedRule(
        id = id,
        prefixOrNumber = prefixOrNumber,
        label = label,
        isEnabled = isEnabled
    )
}

fun BlockedRule.toEntity(): BlockedRuleEntity {
    return BlockedRuleEntity(
        id = id,
        prefixOrNumber = prefixOrNumber,
        label = label,
        isEnabled = isEnabled
    )
}

fun BlockedCallLogEntity.toDomain(): BlockedCallLog {
    return BlockedCallLog(
        id = id,
        phoneNumber = phoneNumber,
        timestamp = timestamp,
        reason = reason
    )
}

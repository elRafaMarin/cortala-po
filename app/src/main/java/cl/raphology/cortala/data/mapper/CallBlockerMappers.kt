package cl.raphology.cortala.data.mapper

import cl.raphology.cortala.data.local.entity.AllowedNumberEntity
import cl.raphology.cortala.data.local.entity.BlockedCallLogEntity
import cl.raphology.cortala.data.local.entity.BlockedRuleEntity
import cl.raphology.cortala.domain.model.AllowedNumber
import cl.raphology.cortala.domain.model.BlockedCallLog
import cl.raphology.cortala.domain.model.BlockedRule

fun BlockedRuleEntity.toDomain(): BlockedRule = BlockedRule(
    id = id,
    prefixOrNumber = prefixOrNumber,
    label = label,
    isEnabled = isEnabled
)

fun BlockedRule.toEntity(): BlockedRuleEntity = BlockedRuleEntity(
    id = id,
    prefixOrNumber = prefixOrNumber,
    label = label,
    isEnabled = isEnabled
)

fun BlockedCallLogEntity.toDomain(): BlockedCallLog = BlockedCallLog(
    id = id,
    phoneNumber = phoneNumber,
    timestamp = timestamp,
    reason = reason
)

fun AllowedNumberEntity.toDomain(): AllowedNumber = AllowedNumber(
    id = id,
    phoneNumber = phoneNumber,
    label = label,
    createdAt = createdAt
)

fun AllowedNumber.toEntity(): AllowedNumberEntity = AllowedNumberEntity(
    id = id,
    phoneNumber = phoneNumber,
    label = label,
    createdAt = createdAt
)

package cl.raphology.cortala.domain.model

/**
 * Estado agregado de los requisitos operativos del servicio de filtrado de llamadas.
 */
data class ServiceRequirementsStatus(
    val isRoleAvailable: Boolean,
    val isCallScreeningRoleHeld: Boolean,
    val hasReadContacts: Boolean,
    val hasReadPhoneState: Boolean,
    val hasReadCallLog: Boolean
) {
    val missingPermissionKeys: List<String>
        get() = buildList {
            if (!hasReadContacts) add(PERMISSION_READ_CONTACTS)
            if (!hasReadPhoneState) add(PERMISSION_READ_PHONE_STATE)
            if (!hasReadCallLog) add(PERMISSION_READ_CALL_LOG)
        }

    val pendingCount: Int
        get() = missingPermissionKeys.size + if (!isCallScreeningRoleHeld) 1 else 0

    val isFullyOperational: Boolean
        get() = isCallScreeningRoleHeld && missingPermissionKeys.isEmpty()

    companion object {
        const val PERMISSION_READ_CONTACTS = "android.permission.READ_CONTACTS"
        const val PERMISSION_READ_PHONE_STATE = "android.permission.READ_PHONE_STATE"
        const val PERMISSION_READ_CALL_LOG = "android.permission.READ_CALL_LOG"
    }
}

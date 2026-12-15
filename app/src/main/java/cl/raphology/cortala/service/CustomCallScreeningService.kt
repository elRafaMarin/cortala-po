package cl.raphology.cortala.service

import android.Manifest
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import cl.raphology.cortala.CortalaPoApplication
import cl.raphology.cortala.domain.ContactLookup
import cl.raphology.cortala.domain.ContactLookupResult
import cl.raphology.cortala.domain.ScreeningDecision
import cl.raphology.cortala.util.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Servicio del sistema encargado de interceptar y filtrar llamadas entrantes antes de que suenen.
 */
class CustomCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        // Solo filtramos llamadas entrantes; las salientes deben cursarse sin interferencias.
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, allowResponse())
            return
        }

        val appContainer = (application as CortalaPoApplication).container
        val evaluateIncomingCallUseCase = appContainer.evaluateIncomingCallUseCase

        val rawHandleNumber = callDetails.handle?.schemeSpecificPart
        val effectiveNumber = if (
            callDetails.handlePresentation != TelecomManager.PRESENTATION_ALLOWED &&
            (rawHandleNumber.isNullOrBlank() || rawHandleNumber.none { it.isDigit() })
        ) {
            null
        } else {
            rawHandleNumber
        }

        serviceScope.launch {
            val decision = try {
                withTimeoutOrNull(SCREENING_TIMEOUT_MS) {
                    evaluateIncomingCallUseCase.evaluate(
                        rawIncomingNumber = effectiveNumber,
                        contactLookup = ContactLookup { phoneNumber ->
                            checkContactExists(phoneNumber)
                        }
                    )
                } ?: ScreeningDecision.Allow
            } catch (_: Exception) {
                ScreeningDecision.Allow
            }

            when (decision) {
                is ScreeningDecision.Block -> {
                    val response = CallResponse.Builder()
                        .setDisallowCall(true)
                        .setRejectCall(true)
                        .setSkipCallLog(false)
                        .setSkipNotification(true)
                        .build()
                    respondToCall(callDetails, response)

                    // Persistimos en el scope de aplicación para evitar cancelación si Telecom
                    // desvincula el servicio inmediatamente después de respondToCall().
                    val now = System.currentTimeMillis()
                    appContainer.applicationScope.launch {
                        evaluateIncomingCallUseCase.recordBlockedCall(
                            phoneNumber = decision.loggedPhoneNumber,
                            reason = decision.reason,
                            timestamp = now
                        )
                    }
                }

                ScreeningDecision.Allow -> {
                    respondToCall(callDetails, allowResponse())
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun allowResponse(): CallResponse {
        return CallResponse.Builder()
            .setDisallowCall(false)
            .build()
    }

    private fun checkContactExists(phoneNumber: String): ContactLookupResult {
        if (!PermissionHelper.isGranted(this, Manifest.permission.READ_CONTACTS)) {
            return ContactLookupResult.PERMISSION_MISSING_OR_ERROR
        }

        return try {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phoneNumber)
            )
            contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup._ID),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    ContactLookupResult.FOUND
                } else {
                    ContactLookupResult.NOT_FOUND
                }
            } ?: ContactLookupResult.NOT_FOUND
        } catch (_: SecurityException) {
            ContactLookupResult.PERMISSION_MISSING_OR_ERROR
        } catch (_: Exception) {
            ContactLookupResult.PERMISSION_MISSING_OR_ERROR
        }
    }

    companion object {
        private const val SCREENING_TIMEOUT_MS = 3_500L
    }
}

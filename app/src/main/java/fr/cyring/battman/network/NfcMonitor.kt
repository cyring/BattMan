package fr.cyring.battman.network

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import android.nfc.NfcManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.core.content.ContextCompat
import fr.cyring.battman.R
import fr.cyring.battman.ui.IG
import fr.cyring.battman.ui.appendInlineIcon

class NfcMonitor(private val context: Context) {
    private val nfcManager = context.getSystemService(Context.NFC_SERVICE) as? NfcManager

    private val nfcAdapter: NfcAdapter?
        get() = try {
            nfcManager?.defaultAdapter
        } catch (_: SecurityException) {
            null
        }

    var isNfcEnabled by mutableStateOf(false)
        private set

    private fun updateNfcState() {
        isNfcEnabled = try {
            nfcAdapter?.isEnabled == true
        } catch (_: SecurityException) {
            false
        }
    }

    private val nfcReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == NfcAdapter.ACTION_ADAPTER_STATE_CHANGED) {
                updateNfcState()
            }
        }
    }

    private var isRegistered: Boolean = false

    fun startListening() {
        updateNfcState()
        if (isRegistered == false) {
            val filter = IntentFilter(NfcAdapter.ACTION_ADAPTER_STATE_CHANGED)
            ContextCompat.registerReceiver(
                context,
                nfcReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isRegistered = true
        }
    }

    fun stopListening() {
        if (isRegistered == true) {
            try {
                context.unregisterReceiver(nfcReceiver)
                isRegistered = false
            } catch (_: Exception) {
                isRegistered = false
            }
            updateNfcState()
        }
    }

    fun buildNfcStatus(context: Context): AnnotatedString {
        val nfc = if (isNfcEnabled) {
            buildAnnotatedString {
                appendInlineIcon(IG.NFC, context.getString(R.string._nfc_))
                append(' ')
                append(context.getString(R.string.activated))
            }
        } else {
            AnnotatedString(context.getString(R.string.deactivated))
        }
        return nfc
    }
}
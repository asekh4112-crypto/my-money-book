package com.moneybook

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val body = parts.joinToString("") { it.messageBody ?: "" }
        val time = parts.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
        Parser.parse(body, time)?.let { Store.add(context, it) }
    }
}

object Parser {
    private val amountRe = Regex("""(?:rs\.?|inr|₹)\s*([0-9][0-9,]*(?:\.[0-9]+)?)""", RegexOption.IGNORE_CASE)
    private val creditRe = Regex("""\b(credited|received|deposited)\b""", RegexOption.IGNORE_CASE)
    private val debitRe = Regex("""\b(debited|spent|paid|sent|withdrawn)\b""", RegexOption.IGNORE_CASE)
    private val otpRe = Regex("""\botp\b""", RegexOption.IGNORE_CASE)

    fun parse(body: String, time: Long): Txn? {
        if (otpRe.containsMatchIn(body)) return null
        val amount = amountRe.find(body)?.groupValues?.get(1)
            ?.replace(",", "")?.toDoubleOrNull() ?: return null
        val credit = creditRe.containsMatchIn(body)
        val debit = debitRe.containsMatchIn(body)
        if (credit == debit) return null
        return Txn("$time|${body.hashCode()}", credit, amount, body.take(60), time)
    }
}

package com.example.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.models.BankSmsEntity
import com.example.data.models.BankSmsStatus

object BankSmsParser {

    const val TARGET_SENDER = "+98700717"
    const val TARGET_ACCOUNT = "83004"

    /**
     * Checks if sender matches Bank Melli 700717
     */
    fun isBankMelliSender(sender: String?): Boolean {
        if (sender.isNullOrBlank()) return false
        val cleanSender = sender.replace("+", "").replace(" ", "").trim()
        return cleanSender.endsWith("700717") || cleanSender == "700717" || cleanSender.contains("700717")
    }

    /**
     * Checks if the message body belongs to target account 83004
     */
    fun matchesTargetAccount(body: String, targetAccount: String = TARGET_ACCOUNT): Boolean {
        val cleanBody = body.replace(" ", "").replace(":", "")
        return body.contains(targetAccount) || cleanBody.contains("حساب$targetAccount")
    }

    /**
     * Parses a single SMS body into BankSmsEntity if it matches target account
     */
    fun parseMelliSms(
        smsId: String,
        sender: String,
        body: String,
        timestamp: Long,
        targetAccount: String = TARGET_ACCOUNT
    ): BankSmsEntity? {
        if (!matchesTargetAccount(body, targetAccount)) {
            return null
        }

        try {
            // Determine transaction direction (+ or -)
            val isDeposit = body.contains("+") ||
                    body.contains("واریز") ||
                    body.contains("انتقال:") && !body.contains("-")

            // Determine transaction type
            val typeTitle = when {
                body.contains("واریز") -> "واریز به حساب"
                body.contains("انتقال") -> if (isDeposit) "انتقال (واریز)" else "انتقال (برداشت)"
                body.contains("پایا") -> if (isDeposit) "واریز پایا" else "انتقال پایا"
                body.contains("ساتنا") -> if (isDeposit) "واریز ساتنا" else "انتقال ساتنا"
                body.contains("خرید") -> "خرید کارتی"
                body.contains("برداشت") -> "برداشت از حساب"
                isDeposit -> "واریز"
                else -> "برداشت"
            }

            // Extract Amount
            // e.g., "انتقال:9,921,520+" or "واریز:5,000,000+" or "مبلغ: 1,000,000+"
            var amountRial = 0L
            val amountRegex = Regex("""(?:انتقال|واریز|برداشت|خرید|پایا|ساتنا|مبلغ)[\s:]*([0-9,]+)(?:[\+\-])?""")
            val amountMatch = amountRegex.find(body)

            if (amountMatch != null) {
                val digitsOnly = amountMatch.groupValues[1].replace(",", "").trim()
                amountRial = digitsOnly.toLongOrNull() ?: 0L
            } else {
                // Fallback: look for any number followed or preceded by + or -
                val fallbackRegex = Regex("""([0-9,]{4,})[\s]*[\+\-]""")
                val fbMatch = fallbackRegex.find(body)
                if (fbMatch != null) {
                    val digitsOnly = fbMatch.groupValues[1].replace(",", "").trim()
                    amountRial = digitsOnly.toLongOrNull() ?: 0L
                }
            }

            // Extract Balance (مانده)
            var balanceRial = 0L
            val balanceRegex = Regex("""مانده[\s:]*([0-9,]+)""")
            val balanceMatch = balanceRegex.find(body)
            if (balanceMatch != null) {
                val digitsOnly = balanceMatch.groupValues[1].replace(",", "").trim()
                balanceRial = digitsOnly.toLongOrNull() ?: 0L
            }

            // Extract Date / Time (e.g. "0601-17:39" or "1402/06/01 17:39")
            var dateStr = ""
            val dateRegex = Regex("""([0-9]{2,4}[-\/][0-9]{2}(?:[-\/][0-9]{2})?[\s-][0-9]{2}:[0-9]{2})""")
            val dateMatch = dateRegex.find(body)
            if (dateMatch != null) {
                dateStr = dateMatch.groupValues[1].trim()
            } else {
                // Format timestamp
                dateStr = PersianUtils.formatPersianDate(timestamp)
            }

            val amountToman = amountRial / 10L
            val balanceToman = balanceRial / 10L

            return BankSmsEntity(
                smsId = smsId,
                sender = sender,
                accountNumber = targetAccount,
                amountRial = amountRial,
                amountToman = amountToman,
                isDeposit = isDeposit,
                transactionTypeTitle = typeTitle,
                balanceRial = balanceRial,
                balanceToman = balanceToman,
                dateStr = dateStr,
                timestamp = timestamp,
                rawBody = body.trim(),
                status = BankSmsStatus.PENDING
            )
        } catch (e: Exception) {
            Log.e("BankSmsParser", "Error parsing SMS: ${e.message}", e)
            return null
        }
    }

    /**
     * Reads and parses all SMS from telephony inbox matching sender and account
     */
    fun readBankSmsFromInbox(
        context: Context,
        targetAccount: String = TARGET_ACCOUNT,
        limit: Int = 150
    ): List<BankSmsEntity> {
        val result = mutableListOf<BankSmsEntity>()
        val uri = Uri.parse("content://sms/inbox")

        try {
            val projection = arrayOf("_id", "address", "body", "date")
            val cursor = context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "date DESC"
            )

            cursor?.use {
                val idIdx = it.getColumnIndex("_id")
                val addressIdx = it.getColumnIndex("address")
                val bodyIdx = it.getColumnIndex("body")
                val dateIdx = it.getColumnIndex("date")

                var count = 0
                while (it.moveToNext() && count < limit) {
                    val id = if (idIdx != -1) it.getString(idIdx) else ""
                    val address = if (addressIdx != -1) it.getString(addressIdx) ?: "" else ""
                    val body = if (bodyIdx != -1) it.getString(bodyIdx) ?: "" else ""
                    val date = if (dateIdx != -1) it.getLong(dateIdx) else System.currentTimeMillis()

                    if (isBankMelliSender(address) && matchesTargetAccount(body, targetAccount)) {
                        val parsed = parseMelliSms(
                            smsId = id,
                            sender = address,
                            body = body,
                            timestamp = date,
                            targetAccount = targetAccount
                        )
                        if (parsed != null) {
                            result.add(parsed)
                            count++
                        }
                    }
                }
            }
        } catch (e: SecurityException) {
            Log.w("BankSmsParser", "SMS permission not granted yet: ${e.message}")
        } catch (e: Exception) {
            Log.e("BankSmsParser", "Error reading SMS inbox: ${e.message}", e)
        }

        return result
    }
}

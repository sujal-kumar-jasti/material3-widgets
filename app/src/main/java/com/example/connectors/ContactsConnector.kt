package com.example.connectors

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability

data class QuickContact(
    val id: String,
    val name: String,
    val phone: String,
    val initials: String,
    val photoUri: String? = null,
    val isStarred: Boolean = false,
)

class ContactsConnector(private val context: Context) : Connector {
    override val id = "contacts"
    override val name = "Contacts & Quick Message"
    override val supportedBindings = setOf("contacts.favorites")

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun readFavoriteContacts(maxCount: Int = 4): List<QuickContact> =
        readContacts(query = "", maxCount = maxCount)

    fun readAllContacts(query: String = "", maxCount: Int = 80): List<QuickContact> =
        readContacts(query = query, maxCount = maxCount)

    fun readContactById(contactId: String): QuickContact? {
        if (!hasPermission() || contactId.isBlank()) return null
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null,
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)).orEmpty().trim()
                val phone = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)).orEmpty().trim()
                val starred = cursor.getInt(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.STARRED)) == 1
                val photo = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI))
                if (name.isBlank() || phone.isBlank()) null
                else QuickContact(
                    id = contactId,
                    name = name,
                    phone = phone,
                    initials = computeInitials(name),
                    photoUri = photo,
                    isStarred = starred,
                )
            }
        }.getOrNull()
    }

    private fun readContacts(query: String, maxCount: Int): List<QuickContact> {
        if (!hasPermission()) return emptyList()
        val results = mutableListOf<QuickContact>()
        val seenKeys = mutableSetOf<String>()
        val q = query.trim().lowercase()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, ${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC",
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val starIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                while (cursor.moveToNext() && results.size < maxCount) {
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                    val phone = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                    if (name.isBlank() || phone.isBlank()) continue
                    if (q.isNotEmpty() && !name.lowercase().contains(q) && !phone.contains(q)) continue
                    val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else name
                    if (!seenKeys.add("${id}_${name.lowercase()}")) continue
                    val starred = if (starIdx >= 0) cursor.getInt(starIdx) == 1 else false
                    val photo = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                    results.add(
                        QuickContact(
                            id = id,
                            name = name,
                            phone = phone,
                            initials = computeInitials(name),
                            photoUri = photo,
                            isStarred = starred,
                        )
                    )
                }
            }
        }
        return results
    }

    private fun computeInitials(name: String): String {
        val parts = name.split(" ").filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase()
            else -> name.take(2).uppercase()
        }
    }

    fun dialIntent(phone: String): Intent =
        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun smsIntent(phone: String): Intent =
        Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phone)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override suspend fun checkAvailability(): ConnectorStatus {
        val granted = hasPermission()
        return ConnectorStatus(
            id = id,
            name = name,
            description = "Favorite people group + single-contact pin picker with safe Call and SMS shortcuts.",
            availability = if (granted) DataAvailability.READY else DataAvailability.NEEDS_PERMISSION,
            permissionSummary = "READ_CONTACTS (no READ_SMS or READ_CALL_LOG)",
            whatLeavesDevice = "Nothing leaves your phone",
            lastUpdatedMs = System.currentTimeMillis(),
            statusDetail = if (granted) "Connected — pick any contact or show favorites" else "Grant Contacts access to populate People widgets",
            playPolicyNote = "Play-compliant: uses READ_CONTACTS + safe ACTION_DIAL / ACTION_SENDTO intents.",
        )
    }

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        if (!hasPermission()) {
            return listOf(
                BindingValue(
                    bind = "contacts.favorites",
                    displayValue = "Locked",
                    secondaryText = "Grant Contacts access",
                    availability = DataAvailability.NEEDS_PERMISSION,
                    updatedAtMs = now,
                    isMaskedSensitive = true,
                )
            )
        }
        val people = readFavoriteContacts(4)
        return listOf(
            BindingValue(
                bind = "contacts.favorites",
                displayValue = if (people.isEmpty()) "No contacts" else "${people.size} pinned",
                numericValue = people.size.toDouble(),
                secondaryText = "Tap to Call or Message",
                listItems = people.map { "${it.name}|${it.phone}|${it.initials}" },
                availability = DataAvailability.READY,
                updatedAtMs = now,
                isMaskedSensitive = true,
            )
        )
    }
}

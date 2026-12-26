package com.example.licensing

import android.content.Context
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class PortalAppItem(
    val key: String,
    val name: String,
    val title: String,
    val icon: String,
    val description: String,
    val developerEmail: String,
    val featured: Boolean = false
)

data class ManagedLicense(
    val docId: String,
    val appKey: String,
    val deviceCode: String,
    val deviceModel: String,
    val ownerName: String,
    val ownerUid: String,
    val developerEmail: String,
    val status: String,
    val startDate: String,
    val endDate: String,
    val usedCount: Int,
    val maxCount: Int,
    val activationKey: String
)

object DeveloperPortalRepository {
    const val COLLECTION_PORTAL_APPS = "portalApps"
    const val COLLECTION_LICENSES = "licenses"
    private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    private val KEY_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    val DEFAULT_APPS: List<PortalAppItem> = listOf(
        PortalAppItem(
            key = "adminplus",
            name = "الاداري الشامل",
            title = "مطور برنامج الاداري الشامل",
            icon = "▤",
            description = "اللوحة المباشرة المرتبطة بتطبيق الإداري الشامل للقات وتراخيص عملائه.",
            developerEmail = LicenseRepository.DEFAULT_DEVELOPER_EMAIL,
            featured = true
        ),
        PortalAppItem(
            key = "adminpro",
            name = "الاداري برو",
            title = "مطور برنامج الاداري برو",
            icon = "▣",
            description = "إدارة أجهزة برنامج الاداري برو والاشتراكات وحدود الاستخدام.",
            developerEmail = LicenseRepository.DEFAULT_DEVELOPER_EMAIL
        ),
        PortalAppItem(
            key = "yafai",
            name = "اليافعي سوفت",
            title = "مطور برنامج اليافعي سوفت",
            icon = "◈",
            description = "إدارة أجهزة اليافعي سوفت وتفعيلها وإيقافها ومتابعة فتراتها.",
            developerEmail = LicenseRepository.DEFAULT_DEVELOPER_EMAIL
        )
    )

    fun isMasterAdmin(user: FirebaseUser?): Boolean {
        val email = user?.email?.trim()?.lowercase(Locale.US).orEmpty()
        return user != null && user.isEmailVerified && email == LicenseRepository.DEFAULT_DEVELOPER_EMAIL
    }

    fun isValidId(id: String): Boolean = id.length in 1..128 && ID_REGEX.matches(id)

    fun isValidEmail(email: String): Boolean = email.length in 5..120 && EMAIL_REGEX.matches(email)

    fun plusDaysIso(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun generateActivationKey(): String {
        val sb = StringBuilder("RYH-")
        repeat(8) { idx ->
            sb.append(KEY_CHARS[secureRandom.nextInt(KEY_CHARS.length)])
            if (idx == 3) sb.append('-')
        }
        return sb.toString()
    }

    suspend fun loadPortalApps(context: Context): Result<List<PortalAppItem>> = withContext(Dispatchers.IO) {
        try {
            val user = LicenseRepository.currentUser()
                ?: return@withContext Result.success(DEFAULT_APPS)
            if (!user.isEmailVerified) {
                return@withContext Result.failure(IllegalStateException("البريد الإلكتروني لحساب Google غير موثّق."))
            }
            val email = user.email?.trim()?.lowercase(Locale.US).orEmpty()
            val db = LicenseRepository.firestore(context)
            val snap = if (isMasterAdmin(user)) {
                db.collection(COLLECTION_PORTAL_APPS).get().await()
            } else {
                db.collection(COLLECTION_PORTAL_APPS)
                    .whereEqualTo("developerEmail", email)
                    .get()
                    .await()
            }

            val merged = linkedMapOf<String, PortalAppItem>()
            if (isMasterAdmin(user)) {
                DEFAULT_APPS.forEach { merged[it.key] = it }
            }
            snap.documents.forEach { doc ->
                val name = doc.getString("name").orEmpty().ifBlank { doc.id }
                merged[doc.id] = PortalAppItem(
                    key = doc.id,
                    name = name,
                    title = doc.getString("title").orEmpty().ifBlank { "مطور برنامج $name" },
                    icon = doc.getString("icon").orEmpty().ifBlank { "▣" },
                    description = doc.getString("description").orEmpty(),
                    developerEmail = doc.getString("developerEmail").orEmpty()
                        .lowercase(Locale.US)
                        .ifBlank { LicenseRepository.DEFAULT_DEVELOPER_EMAIL },
                    featured = doc.id == "adminplus"
                )
            }
            Result.success(merged.values.toList())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LicenseRepository.handleFirestoreError("loadPortalApps", COLLECTION_PORTAL_APPS, e)
            Result.failure(e)
        }
    }

    suspend fun createPortalApp(
        context: Context,
        rawKey: String,
        name: String,
        developerEmail: String,
        description: String
    ): Result<PortalAppItem> = withContext(Dispatchers.IO) {
        try {
            val user = LicenseRepository.currentUser()
                ?: throw IllegalStateException("سجّل الدخول بحساب المطور الرئيسي أولاً.")
            if (!isMasterAdmin(user)) {
                throw IllegalStateException("إضافة البرامج الجديدة متاحة للمطور الرئيسي فقط.")
            }
            val cleanName = name.trim().take(100)
            val cleanEmail = developerEmail.trim().lowercase(Locale.US)
            val cleanKey = rawKey.trim().lowercase(Locale.US).ifBlank {
                "custom_${java.lang.Long.toString(System.currentTimeMillis(), 36)}"
            }
            val cleanDesc = description.trim().take(300)
                .ifBlank { "لوحة مستقلة لإدارة أجهزة برنامج $cleanName وتراخيص عملائه." }

            if (cleanName.isBlank()) throw IllegalArgumentException("أدخل اسم البرنامج.")
            if (!isValidEmail(cleanEmail)) throw IllegalArgumentException("أدخل بريداً إلكترونياً صحيحاً.")
            if (!isValidId(cleanKey)) throw IllegalArgumentException("معرّف البرنامج يجب أن يحتوي على أحرف إنجليزية وأرقام فقط.")

            val payload = mapOf(
                "name" to cleanName,
                "title" to "مطور برنامج $cleanName",
                "icon" to "▣",
                "description" to cleanDesc,
                "developerEmail" to cleanEmail,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            LicenseRepository.firestore(context)
                .collection(COLLECTION_PORTAL_APPS)
                .document(cleanKey)
                .set(payload)
                .await()

            Result.success(
                PortalAppItem(
                    key = cleanKey,
                    name = cleanName,
                    title = "مطور برنامج $cleanName",
                    icon = "▣",
                    description = cleanDesc,
                    developerEmail = cleanEmail
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LicenseRepository.handleFirestoreError("createPortalApp", COLLECTION_PORTAL_APPS, e)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toManagedLicense(fallbackAppKey: String): ManagedLicense =
        ManagedLicense(
            docId = id,
            appKey = getString("appKey").orEmpty().ifBlank { fallbackAppKey },
            deviceCode = getString("deviceCode").orEmpty(),
            deviceModel = getString("deviceModel").orEmpty(),
            ownerName = getString("ownerName").orEmpty(),
            ownerUid = getString("ownerUid").orEmpty(),
            developerEmail = getString("developerEmail").orEmpty()
                .lowercase(Locale.US)
                .ifBlank { LicenseRepository.DEFAULT_DEVELOPER_EMAIL },
            status = getString("status").orEmpty().ifBlank { "trial" },
            startDate = getString("startDate").orEmpty(),
            endDate = getString("endDate").orEmpty(),
            usedCount = (getLong("usedCount") ?: 0L).toInt().coerceAtLeast(0),
            maxCount = (getLong("maxCount") ?: 0L).toInt().coerceAtLeast(0),
            activationKey = getString("activationKey").orEmpty()
        )

    fun observeLicensesForApp(
        context: Context,
        appKey: String,
        onError: (String) -> Unit
    ): Flow<List<ManagedLicense>> {
        val user = LicenseRepository.currentUser() ?: return emptyFlow()
        if (!user.isEmailVerified) {
            onError("البريد الإلكتروني لحساب Google غير موثّق.")
            return emptyFlow()
        }
        val email = user.email?.trim()?.lowercase(Locale.US).orEmpty()
        val col = LicenseRepository.firestore(context).collection(COLLECTION_LICENSES)
        val query = if (isMasterAdmin(user)) {
            col.whereEqualTo("appKey", appKey)
        } else {
            col.whereEqualTo("appKey", appKey).whereEqualTo("developerEmail", email)
        }

        return query.snapshots()
            .map { snap ->
                snap.documents
                    .map { it.toManagedLicense(appKey) }
                    .sortedByDescending { it.startDate }
            }
            .catch { e ->
                if (e is CancellationException) throw e
                LicenseRepository.handleFirestoreError("observeAdminLicenses", COLLECTION_LICENSES, e)
                val msg = when ((e as? FirebaseFirestoreException)?.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                        "هذا الحساب غير مصرح له بإدارة تراخيص هذا البرنامج."
                    else -> "تعذر تحميل قائمة الأجهزة: ${e.message?.take(80).orEmpty()}"
                }
                onError(msg)
            }
    }

    suspend fun saveLicense(
        context: Context,
        existing: ManagedLicense?,
        appItem: PortalAppItem,
        rawDeviceCode: String,
        deviceModel: String,
        ownerName: String,
        status: String,
        startDate: String,
        endDate: String,
        usedCount: Int,
        maxCount: Int,
        activationKey: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val cleanCode = rawDeviceCode.trim().lowercase(Locale.US)
            val cleanModel = deviceModel.trim().take(120)
            val cleanOwner = ownerName.trim().take(120)
            val cleanKey = activationKey.trim().take(80)
            val cleanUsed = usedCount.coerceIn(0, 100_000_000)
            val cleanMax = maxCount.coerceIn(0, 100_000_000)

            if (!isValidId(cleanCode)) {
                throw IllegalArgumentException("أدخل كود جهاز صالحاً (أحرف إنجليزية وأرقام فقط).")
            }
            if (cleanModel.isBlank()) {
                throw IllegalArgumentException("أدخل اسم الجهاز أو الطراز.")
            }

            val db = LicenseRepository.firestore(context)
            if (existing != null) {
                val updates = mapOf(
                    "deviceModel" to cleanModel,
                    "ownerName" to cleanOwner,
                    "status" to status,
                    "startDate" to startDate.trim(),
                    "endDate" to endDate.trim(),
                    "usedCount" to cleanUsed,
                    "maxCount" to cleanMax,
                    "activationKey" to cleanKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection(COLLECTION_LICENSES).document(existing.docId).update(updates).await()
            } else {
                val docId = "${appItem.key}_$cleanCode"
                val payload = mapOf(
                    "appKey" to appItem.key,
                    "deviceCode" to cleanCode,
                    "deviceModel" to cleanModel,
                    "ownerName" to cleanOwner,
                    "ownerUid" to "",
                    "developerEmail" to appItem.developerEmail.lowercase(Locale.US),
                    "status" to status,
                    "startDate" to startDate.trim(),
                    "endDate" to endDate.trim(),
                    "usedCount" to cleanUsed,
                    "maxCount" to cleanMax,
                    "activationKey" to cleanKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection(COLLECTION_LICENSES).document(docId).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LicenseRepository.handleFirestoreError("saveLicense", COLLECTION_LICENSES, e)
            Result.failure(e)
        }
    }

    suspend fun updateLicenseStatus(context: Context, docId: String, status: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                LicenseRepository.firestore(context)
                    .collection(COLLECTION_LICENSES)
                    .document(docId)
                    .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LicenseRepository.handleFirestoreError("updateStatus", "$COLLECTION_LICENSES/$docId", e)
                Result.failure(e)
            }
        }

    suspend fun unlinkLicenseDevice(context: Context, docId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                LicenseRepository.firestore(context)
                    .collection(COLLECTION_LICENSES)
                    .document(docId)
                    .update(mapOf("ownerUid" to "", "updatedAt" to FieldValue.serverTimestamp()))
                    .await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LicenseRepository.handleFirestoreError("unlinkDevice", "$COLLECTION_LICENSES/$docId", e)
                Result.failure(e)
            }
        }

    suspend fun deleteLicense(context: Context, docId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                LicenseRepository.firestore(context)
                    .collection(COLLECTION_LICENSES)
                    .document(docId)
                    .delete()
                    .await()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LicenseRepository.handleFirestoreError("deleteLicense", "$COLLECTION_LICENSES/$docId", e)
                Result.failure(e)
            }
        }
}

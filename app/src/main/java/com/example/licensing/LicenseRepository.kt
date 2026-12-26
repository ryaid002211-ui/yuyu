package com.example.licensing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.annotation.Keep
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.data.StoreRepository
import com.example.data.nowLabel
import com.example.data.todayIso
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

@Keep
@IgnoreExtraProperties
data class LicenseRecord(
    val appKey: String = LicenseRepository.APP_KEY,
    val deviceCode: String = "",
    val deviceModel: String = "",
    val ownerName: String = "",
    val ownerUid: String = "",
    val developerEmail: String = LicenseRepository.DEFAULT_DEVELOPER_EMAIL,
    val status: String = "trial",
    val startDate: String = "",
    val endDate: String = "",
    val usedCount: Int = 0,
    val maxCount: Int = LicenseRepository.DEFAULT_TRIAL_MAX_COUNT,
    val activationKey: String = ""
) {
    fun isExpired(today: String = todayIso()): Boolean {
        if (endDate.isBlank()) return false
        return endDate < today
    }

    fun effectiveStatus(today: String = todayIso()): String {
        val clean = status.trim().lowercase(Locale.US)
        return when (clean) {
            "blocked" -> "blocked"
            "stopped" -> "stopped"
            "active" -> if (isExpired(today)) "expired" else "active"
            else -> if (isExpired(today)) "expired" else "trial"
        }
    }

    fun isUnlimited(): Boolean = maxCount <= 0
}

sealed class GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome()
    data object Cancelled : GoogleSignInOutcome()
    data class Error(val message: String) : GoogleSignInOutcome()
}

private const val TAG_AUTH = "LicenseAuth"
private const val TAG_DB = "LicenseDb"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object LicenseRepository {
    const val APP_KEY = "adminplus"
    const val DEFAULT_DEVELOPER_EMAIL = "ryaid002211@gmail.com"
    const val DEFAULT_TRIAL_MAX_COUNT = 250
    const val COLLECTION_LICENSES = "licenses"

    private const val TRIAL_DAYS = 30
    private val DEVICE_CODE_REGEX = Regex("^[a-f0-9]{16}$")

    fun firestore(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))

    fun auth(): FirebaseAuth = FirebaseAuth.getInstance()

    fun currentUser(): FirebaseUser? = runCatching { auth().currentUser }.getOrNull()

    fun requireUserId(): String =
        currentUser()?.uid ?: throw IllegalStateException("سجّل الدخول بحساب Google أولاً للتحقق السحابي.")

    fun licenseDocumentId(deviceCode: String): String = "${APP_KEY}_${deviceCode.trim().lowercase(Locale.US)}"

    fun deviceModelName(): String {
        val manu = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = when {
            model.startsWith(manu, ignoreCase = true) -> model
            manu.isNotBlank() && model.isNotBlank() -> "$manu $model"
            else -> model.ifBlank { manu.ifBlank { "Android Device" } }
        }
        return combined.take(120).ifBlank { "Android Device" }
    }

    /**
     * Generates a stable 16-character lowercase hex device code (e.g. e052d215556408cc)
     * from ANDROID_ID using SHA-256, falling back to a persisted ID when unavailable.
     */
    fun resolveDeviceCode(context: Context, savedDeviceId: String = ""): String {
        val cleanSaved = savedDeviceId.trim().lowercase(Locale.US)
        if (DEVICE_CODE_REGEX.matches(cleanSaved)) {
            return cleanSaved
        }
        val rawAndroidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty().trim()

        val source = when {
            rawAndroidId.isNotBlank() && rawAndroidId != "9774d56d682e549c" -> "$APP_KEY:$rawAndroidId"
            savedDeviceId.isNotBlank() -> "$APP_KEY:$savedDeviceId"
            else -> "$APP_KEY:${UUID.randomUUID()}"
        }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(source.toByteArray(Charsets.UTF_8))
        val code = digest.take(8).joinToString("") { "%02x".format(it) }
        if (savedDeviceId != code) {
            StoreRepository.update { st ->
                st.settings.deviceId = code
            }
        }
        return code
    }

    fun formatDateDisplay(isoDate: String): String {
        val clean = isoDate.trim()
        if (!Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(clean)) return clean.ifBlank { "—" }
        val parts = clean.split("-")
        return "${parts[2]}-${parts[1]}-${parts[0]}"
    }

    fun currentOperationsCount(): Int {
        val st = StoreRepository.store.value
        val total = st.sales.size + st.purchases.size + st.expenseInvoices.size + st.operatingExpenses.size
        return total.coerceIn(0, 100_000_000)
    }

    private fun plusDaysIso(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun DocumentSnapshot.toLicenseRecord(): LicenseRecord? {
        if (!exists()) return null
        val appKeyVal = getString("appKey").orEmpty().ifBlank { APP_KEY }
        val devCodeVal = getString("deviceCode").orEmpty()
        val devModelVal = getString("deviceModel").orEmpty()
        val ownerNameVal = getString("ownerName").orEmpty()
        val ownerUidVal = getString("ownerUid").orEmpty()
        val devEmailVal = getString("developerEmail").orEmpty().ifBlank { DEFAULT_DEVELOPER_EMAIL }
        val statusVal = getString("status").orEmpty().ifBlank { "trial" }
        val startVal = getString("startDate").orEmpty()
        val endVal = getString("endDate").orEmpty()
        val usedVal = (getLong("usedCount") ?: 0L).toInt().coerceAtLeast(0)
        val maxVal = (getLong("maxCount") ?: DEFAULT_TRIAL_MAX_COUNT.toLong()).toInt().coerceAtLeast(0)
        val keyVal = getString("activationKey").orEmpty()
        return LicenseRecord(
            appKey = appKeyVal,
            deviceCode = devCodeVal,
            deviceModel = devModelVal,
            ownerName = ownerNameVal,
            ownerUid = ownerUidVal,
            developerEmail = devEmailVal,
            status = statusVal,
            startDate = startVal,
            endDate = endVal,
            usedCount = usedVal,
            maxCount = maxVal,
            activationKey = keyVal
        )
    }

    fun applyRecordToLocalSettings(record: LicenseRecord, manualKey: String = "") {
        val effective = record.effectiveStatus()
        val isActive = effective == "active"
        StoreRepository.update { st ->
            st.settings.deviceId = record.deviceCode.ifBlank { st.settings.deviceId }
            st.settings.activated = isActive
            st.settings.licenseStatus = effective
            st.settings.licenseStartDate = record.startDate
            st.settings.licenseEndDate = record.endDate
            st.settings.licenseMaxCount = record.maxCount
            st.settings.licenseOwnerName = record.ownerName
            st.settings.licenseLastCheckedAt = nowLabel()
            if (manualKey.isNotBlank()) {
                st.settings.activationCode = manualKey.trim()
            } else if (record.activationKey.isNotBlank() && isActive) {
                st.settings.activationCode = record.activationKey
            }
        }
    }

    fun handleFirestoreError(operation: String, path: String, error: Throwable) {
        val code = (error as? FirebaseFirestoreException)?.code?.name ?: error.javaClass.simpleName
        Log.w(TAG_DB, "op=$operation path=$path code=$code msg=${error.message}")
    }

    /**
     * Interactive Google Sign-In using Credential Manager GetSignInWithGoogleOption.
     * Unwraps ContextWrapper to find the hosting Activity.
     */
    suspend fun signInWithGoogle(context: Context): GoogleSignInOutcome {
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Error("تعذر فتح نافذة تسجيل الدخول من هذه الشاشة.")
        val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull().orEmpty()
        if (serverClientId.isBlank()) {
            return GoogleSignInOutcome.Error("إعدادات تسجيل الدخول بحساب Google غير مكتملة.")
        }
        val manager = CredentialManager.create(context)
        val googleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        return try {
            val result = manager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = auth().signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return GoogleSignInOutcome.Error("لم يتم استلام بيانات حساب Google.")
                GoogleSignInOutcome.Success(user)
            } else {
                GoogleSignInOutcome.Error("نوع بيانات الاعتماد المستلم غير مدعوم.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG_AUTH, "User cancelled Google Sign-In")
            GoogleSignInOutcome.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            Log.w(TAG_AUTH, "No Google credential available: ${e.message}")
            GoogleSignInOutcome.Error("لا يوجد حساب Google متاح على هذا الجهاز.")
        } catch (e: GetCredentialException) {
            Log.w(TAG_AUTH, "Credential error: ${e.type} ${e.message}")
            GoogleSignInOutcome.Error("تعذر تسجيل الدخول عبر Google. تأكد من الاتصال بالإنترنت وحاول مجدداً.")
        } catch (e: Exception) {
            Log.w(TAG_AUTH, "Sign-in failed: ${e.message}")
            GoogleSignInOutcome.Error("تعذر إتمام تسجيل الدخول عبر Google: ${e.message?.take(80).orEmpty()}")
        }
    }

    /**
     * Silent returning-user check using GetGoogleIdOption (one option per request).
     */
    suspend fun trySilentGoogleSignIn(context: Context): FirebaseUser? {
        currentUser()?.let { return it }
        val activity = context.findActivity() ?: return null
        val serverClientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull().orEmpty()
        if (serverClientId.isBlank()) return null

        val manager = CredentialManager.create(context)
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(true)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val result = manager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
                auth().signInWithCredential(firebaseCred).await().user
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching { auth().signOut() }
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
        }
    }

    /**
     * Real-time observer for this device's license record while signed in.
     */
    fun observeLicense(context: Context, deviceCode: String): Flow<LicenseRecord> {
        val uid = currentUser()?.uid ?: return emptyFlow()
        val docId = licenseDocumentId(deviceCode)
        val docRef = firestore(context).collection(COLLECTION_LICENSES).document(docId)
        return docRef.snapshots()
            .mapNotNull { snapshot ->
                val record = snapshot.toLicenseRecord() ?: return@mapNotNull null
                if (record.ownerUid.isBlank() || record.ownerUid == uid) {
                    applyRecordToLocalSettings(record)
                    record
                } else null
            }
            .catch { e ->
                if (e is CancellationException) throw e
                handleFirestoreError("observe", "$COLLECTION_LICENSES/$docId", e)
            }
    }

    /**
     * Verifies this device's license against Firestore, auto-registers a trial if missing,
     * claims an unclaimed pre-registered license created in لوحه التحكم.html, and optionally
     * validates a manual activation key entered by the user.
     */
    suspend fun verifyOrRegisterLicense(
        context: Context,
        deviceCode: String,
        manualKey: String = "",
        usedCount: Int = currentOperationsCount()
    ): Result<LicenseRecord> = withContext(Dispatchers.IO) {
        try {
            val uid = requireUserId()
            val cleanCode = deviceCode.trim().lowercase(Locale.US)
            val docId = licenseDocumentId(cleanCode)
            val docPath = "$COLLECTION_LICENSES/$docId"
            val docRef = firestore(context).collection(COLLECTION_LICENSES).document(docId)
            val model = deviceModelName()
            val cleanManual = manualKey.trim()

            val snap = docRef.get().await()
            val record: LicenseRecord = if (!snap.exists()) {
                val start = todayIso()
                val end = plusDaysIso(TRIAL_DAYS)
                val ownerLabel = StoreRepository.store.value.settings.owner
                    .ifBlank { currentUser()?.displayName.orEmpty() }
                    .take(120)
                val newPayload = mapOf(
                    "appKey" to APP_KEY,
                    "deviceCode" to cleanCode,
                    "deviceModel" to model,
                    "ownerName" to ownerLabel,
                    "ownerUid" to uid,
                    "developerEmail" to DEFAULT_DEVELOPER_EMAIL,
                    "status" to "trial",
                    "startDate" to start,
                    "endDate" to end,
                    "usedCount" to 0,
                    "maxCount" to DEFAULT_TRIAL_MAX_COUNT,
                    "activationKey" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(newPayload).await()
                if (cleanManual.isNotBlank()) {
                    val trialRec = LicenseRecord(
                        appKey = APP_KEY,
                        deviceCode = cleanCode,
                        deviceModel = model,
                        ownerName = ownerLabel,
                        ownerUid = uid,
                        developerEmail = DEFAULT_DEVELOPER_EMAIL,
                        status = "trial",
                        startDate = start,
                        endDate = end,
                        usedCount = 0,
                        maxCount = DEFAULT_TRIAL_MAX_COUNT,
                        activationKey = ""
                    )
                    applyRecordToLocalSettings(trialRec)
                    return@withContext Result.failure(
                        IllegalArgumentException("تم تسجيل الجهاز في الوضع التجريبي. لم يتم ربط رمز التفعيل اليدوي بهذا الجهاز بعد في لوحة التحكم.")
                    )
                }
                LicenseRecord(
                    appKey = APP_KEY,
                    deviceCode = cleanCode,
                    deviceModel = model,
                    ownerName = ownerLabel,
                    ownerUid = uid,
                    developerEmail = DEFAULT_DEVELOPER_EMAIL,
                    status = "trial",
                    startDate = start,
                    endDate = end,
                    usedCount = 0,
                    maxCount = DEFAULT_TRIAL_MAX_COUNT,
                    activationKey = ""
                )
            } else {
                val existing = snap.toLicenseRecord()
                    ?: throw IllegalStateException("تعذر قراءة بيانات الترخيص من السحابة.")

                when {
                    existing.ownerUid.isBlank() -> {
                        docRef.update(
                            mapOf(
                                "ownerUid" to uid,
                                "deviceModel" to model,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                        existing.copy(ownerUid = uid, deviceModel = model)
                    }
                    existing.ownerUid == uid -> {
                        val safeUsed = maxOf(existing.usedCount, usedCount).coerceIn(0, 100_000_000)
                        if (safeUsed != existing.usedCount || existing.deviceModel != model) {
                            runCatching {
                                docRef.update(
                                    mapOf(
                                        "deviceModel" to model,
                                        "usedCount" to safeUsed,
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                ).await()
                            }.onFailure { err ->
                                handleFirestoreError("updateUsage", docPath, err)
                            }
                        }
                        existing.copy(deviceModel = model, usedCount = safeUsed)
                    }
                    else -> {
                        throw IllegalStateException("هذا الكود مرتبط بحساب Google آخر. لنقل التفعيل لجهاز أو حساب جديد يرجى التواصل مع المطور.")
                    }
                }
            }

            // Validate manual key when provided
            if (cleanManual.isNotBlank()) {
                val storedKey = record.activationKey.trim()
                if (storedKey.isBlank() || !storedKey.equals(cleanManual, ignoreCase = true)) {
                    applyRecordToLocalSettings(record)
                    return@withContext Result.failure(
                        IllegalArgumentException("رمز التفعيل اليدوي غير مطابق للمسجل في لوحة التحكم لهذا الجهاز.")
                    )
                }
            }

            applyRecordToLocalSettings(record, cleanManual)
            Result.success(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError("verifyOrRegister", "$COLLECTION_LICENSES/${licenseDocumentId(deviceCode)}", e)
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "رفضت الخادم الوصول لهذا الترخيص. تأكد من تسجيل الدخول بالحساب المرتبط بالجهاز أو تواصل مع المطور."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "تعذر الاتصال بخادم التفعيل حالياً. تحقق من الإنترنت وحاول مجدداً."
                else -> "تعذر التحقق السحابي: ${e.message?.take(80).orEmpty()}"
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: Exception) {
            handleFirestoreError("verifyOrRegister", "$COLLECTION_LICENSES/${licenseDocumentId(deviceCode)}", e)
            Result.failure(e)
        }
    }
}

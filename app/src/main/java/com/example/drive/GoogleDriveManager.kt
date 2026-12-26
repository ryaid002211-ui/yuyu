package com.example.drive

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.BackupEntry
import com.example.data.StoreRepository
import com.example.data.nowLabel
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.AccountPicker
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class DriveBackupFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val createdTime: String,
    val kind: String, // "data" or "images"
    val deviceId: String
)

sealed class DriveAuthOutcome {
    data class Authorized(val accessToken: String) : DriveAuthOutcome()
    data class NeedsConsent(val pendingIntent: PendingIntent) : DriveAuthOutcome()
    data class Error(val message: String) : DriveAuthOutcome()
}

object GoogleDriveManager {
    const val DEFAULT_FOLDER_NAME = "RYH"
    const val DEFAULT_BACKUP_PREFIX = "RYH"

    const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
    const val SCOPE_USER_EMAIL = "https://www.googleapis.com/auth/userinfo.email"
    const val SCOPE_USER_PROFILE = "https://www.googleapis.com/auth/userinfo.profile"

    private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    private const val DRIVE_API = "https://www.googleapis.com/drive/v3"
    private const val DRIVE_UPLOAD_API = "https://www.googleapis.com/upload/drive/v3"
    private const val USERINFO_API = "https://www.googleapis.com/oauth2/v2/userinfo"
    private const val FOLDER_MIME = "application/vnd.google-apps.folder"
    private const val SIX_MONTHS_MS = 180L * 24L * 60L * 60L * 1000L

    // In-memory only: OAuth access tokens are never written to disk or logged.
    @Volatile
    private var cachedAccessToken: String? = null

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun buildAuthRequest(accountEmail: String? = null): AuthorizationRequest =
        AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope(SCOPE_DRIVE_FILE),
                    Scope(SCOPE_USER_EMAIL),
                    Scope(SCOPE_USER_PROFILE)
                )
            )
            .apply {
                val clean = accountEmail?.trim().orEmpty()
                if (clean.isNotBlank()) {
                    setAccount(Account(clean, GOOGLE_ACCOUNT_TYPE))
                }
            }
            .build()

    fun createChooseAccountIntent(selectedEmail: String? = null): Intent {
        val builder = AccountPicker.AccountChooserOptions.Builder()
            .setAllowableAccountsTypes(listOf(GOOGLE_ACCOUNT_TYPE))
        val clean = selectedEmail?.trim().orEmpty()
        if (clean.isNotBlank()) {
            builder.setSelectedAccount(Account(clean, GOOGLE_ACCOUNT_TYPE))
        }
        return AccountPicker.newChooseAccountIntent(builder.build())
    }

    fun currentAccessToken(): String? = cachedAccessToken

    fun setAccessToken(token: String?) {
        cachedAccessToken = token?.takeIf { it.isNotBlank() }
    }

    fun clearSession() {
        cachedAccessToken = null
    }

    /**
     * Clears both the in-memory token and Play Services cached OAuth token.
     */
    suspend fun clearCachedToken(context: Context) {
        val tokenToClear = cachedAccessToken
        cachedAccessToken = null
        if (!tokenToClear.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    GoogleAuthUtil.clearToken(context, tokenToClear)
                }
            }
        }
    }

    /**
     * Requests a Google OAuth2 access token via Play Services AuthorizationClient.
     * Returns NeedsConsent when the user must approve scopes or choose an account.
     */
    suspend fun requestAuthorization(
        context: Context,
        accountEmail: String? = null
    ): DriveAuthOutcome {
        return try {
            val result = suspendCancellableCoroutine<AuthorizationResult> { cont ->
                Identity.getAuthorizationClient(context)
                    .authorize(buildAuthRequest(accountEmail))
                    .addOnSuccessListener { authResult ->
                        if (cont.isActive) cont.resume(authResult)
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) cont.resumeWithException(e)
                    }
            }
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                if (pendingIntent != null) {
                    DriveAuthOutcome.NeedsConsent(pendingIntent)
                } else {
                    DriveAuthOutcome.Error("تعذر فتح نافذة تسجيل الدخول لحساب Google.")
                }
            } else {
                val token = result.accessToken
                if (!token.isNullOrBlank()) {
                    setAccessToken(token)
                    DriveAuthOutcome.Authorized(token)
                } else {
                    DriveAuthOutcome.Error("لم يتم استلام صلاحية الوصول من Google.")
                }
            }
        } catch (e: Exception) {
            DriveAuthOutcome.Error(friendlyAuthError(e))
        }
    }

    /**
     * Silently tries to obtain an access token without showing UI (for WorkManager).
     */
    suspend fun requestSilentToken(context: Context, accountEmail: String? = null): String? {
        cachedAccessToken?.takeIf { it.isNotBlank() }?.let { return it }
        return try {
            val result = suspendCancellableCoroutine<AuthorizationResult> { cont ->
                Identity.getAuthorizationClient(context)
                    .authorize(buildAuthRequest(accountEmail))
                    .addOnSuccessListener { authResult ->
                        if (cont.isActive) cont.resume(authResult)
                    }
                    .addOnFailureListener { e ->
                        if (cont.isActive) cont.resumeWithException(e)
                    }
            }
            if (!result.hasResolution()) {
                result.accessToken?.takeIf { it.isNotBlank() }?.also { setAccessToken(it) }
            } else null
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Extracts the OAuth2 access token from the ActivityResult returned by AuthorizationClient.
     */
    fun extractTokenFromResult(context: Context, data: Intent?): Result<String> {
        return runCatching {
            val authResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                error("تم إلغاء الربط أو لم يتم منح الصلاحية.")
            }
            setAccessToken(token)
            token
        }
    }

    private fun friendlyAuthError(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            msg.contains("10:", ignoreCase = true) || msg.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                "يرجى التأكد من تسجيل حزمة التطبيق (com.riyadh1000.smartadmin) وبصمة SHA-1 وتفعيل Google Drive API في Google Cloud Console."
            msg.contains("network", ignoreCase = true) ->
                "تعذر الاتصال بالشبكة، تحقق من الإنترنت."
            msg.contains("12501", ignoreCase = true) || msg.contains("cancel", ignoreCase = true) ->
                "تم إلغاء عملية ربط الحساب."
            else -> "تعذر ربط حساب Google: ${msg.ifBlank { "خطأ غير معروف" }}"
        }
    }

    private fun escapeDriveQueryLiteral(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    private fun sanitizeFileComponent(raw: String, fallback: String): String {
        val clean = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-\\u0600-\\u06FF]"), "_")
        return clean.ifBlank { fallback }.take(40)
    }

    private fun timestampForFilename(): String =
        SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())

    private fun parseIsoToMillis(iso: String): Long? {
        if (iso.isBlank()) return null
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in formats) {
            runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                sdf.parse(iso)?.time?.let { return it }
            }
        }
        return null
    }

    suspend fun fetchUserEmail(token: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(USERINFO_API)
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    clearSession()
                    error("انتهت صلاحية الجلسة، أعد ربط حساب Google.")
                }
                if (!resp.isSuccessful) {
                    error("تعذر قراءة بيانات الحساب (${resp.code}).")
                }
                JSONObject(body).optString("email").ifBlank {
                    error("لم يتم العثور على بريد إلكتروني للحساب.")
                }
            }
        }
    }

    suspend fun findOrCreateFolder(token: String, folderName: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = folderName.trim().ifBlank { DEFAULT_FOLDER_NAME }
            val escaped = escapeDriveQueryLiteral(cleanName)
            val query = "mimeType='$FOLDER_MIME' and name='$escaped' and trashed=false"
            val encodedQ = URLEncoder.encode(query, "UTF-8")
            val listUrl = "$DRIVE_API/files?q=$encodedQ&spaces=drive&orderBy=createdTime+asc&fields=files(id,name)&pageSize=5"

            val findReq = Request.Builder()
                .url(listUrl)
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            httpClient.newCall(findReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    clearSession()
                    error("انتهت صلاحية الجلسة، أعد ربط حساب Google.")
                }
                if (resp.code == 403) {
                    error("صلاحية Google Drive غير مفعلة لهذا الحساب أو المشروع (403).")
                }
                if (!resp.isSuccessful) {
                    error("تعذر البحث عن مجلد النسخ (${resp.code}).")
                }
                val files = JSONObject(body).optJSONArray("files")
                if (files != null && files.length() > 0) {
                    return@runCatching files.getJSONObject(0).getString("id")
                }
            }

            // Create the folder in Google Drive root
            val meta = JSONObject().apply {
                put("name", cleanName)
                put("mimeType", FOLDER_MIME)
            }
            val createReq = Request.Builder()
                .url("$DRIVE_API/files?fields=id")
                .header("Authorization", "Bearer $token")
                .post(meta.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(createReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("تعذر إنشاء مجلد النسخ الاحتياطي (${resp.code}).")
                }
                JSONObject(body).getString("id")
            }
        }
    }

    suspend fun uploadDataBackup(
        token: String,
        folderName: String,
        prefix: String,
        deviceId: String
    ): Result<DriveBackupFile> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findOrCreateFolder(token, folderName).getOrThrow()
            val safePrefix = sanitizeFileComponent(prefix, DEFAULT_BACKUP_PREFIX)
            val fileName = "$safePrefix-Backup_${timestampForFilename()}.back"
            val payload = StoreRepository.exportJson()
            val uploaded = uploadMultipartFile(
                token = token,
                folderId = folderId,
                fileName = fileName,
                content = payload,
                kind = "data",
                deviceId = deviceId
            ).getOrThrow()

            StoreRepository.update { st ->
                val stamp = nowLabel()
                st.settings.gdriveLastSuccessAt = stamp
                st.settings.gdriveLastAttemptStatus = "نجحت"
                st.settings.gdriveLastRemoteBackupId = uploaded.id
                st.settings.gdriveLastRemoteBackupName = uploaded.name
                st.backupHistory.add(0, BackupEntry(stamp, uploaded.sizeBytes, "Google Drive: ${uploaded.name}"))
            }
            uploaded
        }.onFailure {
            StoreRepository.update { st ->
                st.settings.gdriveLastAttemptStatus = "فشلت: ${it.message?.take(60).orEmpty()}"
            }
        }
    }

    suspend fun uploadImagesBackup(
        token: String,
        folderName: String,
        prefix: String,
        deviceId: String
    ): Result<DriveBackupFile> = withContext(Dispatchers.IO) {
        runCatching {
            val d = StoreRepository.store.value.settings.docDesign
            val archive = JSONObject().apply {
                put("type", "smartadmin_images_archive")
                put("exportedAt", nowLabel())
                put("logoBase64", d.logoBase64)
                put("signatureBase64", d.signatureBase64)
                put("stampBase64", d.stampBase64)
            }
            val folderId = findOrCreateFolder(token, folderName).getOrThrow()
            val safePrefix = sanitizeFileComponent(prefix, DEFAULT_BACKUP_PREFIX)
            val fileName = "$safePrefix-Images_${timestampForFilename()}.imgback"
            val uploaded = uploadMultipartFile(
                token = token,
                folderId = folderId,
                fileName = fileName,
                content = archive.toString(),
                kind = "images",
                deviceId = deviceId
            ).getOrThrow()

            StoreRepository.update { st ->
                val stamp = nowLabel()
                st.settings.gdriveImagesLastSuccessAt = stamp
                st.backupHistory.add(0, BackupEntry(stamp, uploaded.sizeBytes, "صور وشعارات Drive: ${uploaded.name}"))
            }
            uploaded
        }
    }

    private fun uploadMultipartFile(
        token: String,
        folderId: String,
        fileName: String,
        content: String,
        kind: String,
        deviceId: String
    ): Result<DriveBackupFile> = runCatching {
        val bytes = content.toByteArray(Charsets.UTF_8)
        val metadata = JSONObject().apply {
            put("name", fileName)
            put("parents", org.json.JSONArray().put(folderId))
            put("appProperties", JSONObject().apply {
                put("backupKind", kind)
                put("deviceId", deviceId.ifBlank { "android" }.take(64))
            })
        }
        val body = MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(metadata.toString().toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .addPart(bytes.toRequestBody("application/octet-stream".toMediaType()))
            .build()

        val req = Request.Builder()
            .url("$DRIVE_UPLOAD_API/files?uploadType=multipart&fields=id,name,size,createdTime,appProperties")
            .header("Authorization", "Bearer $token")
            .post(body)
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (resp.code == 401) {
                clearSession()
                error("انتهت صلاحية الجلسة، أعد ربط حساب Google.")
            }
            if (!resp.isSuccessful) {
                error("فشل الرفع إلى Google Drive (${resp.code}).")
            }
            val obj = JSONObject(respBody)
            DriveBackupFile(
                id = obj.getString("id"),
                name = obj.optString("name", fileName),
                sizeBytes = obj.optLong("size", bytes.size.toLong()),
                createdTime = obj.optString("createdTime"),
                kind = kind,
                deviceId = deviceId
            )
        }
    }

    suspend fun listBackups(token: String, folderName: String): Result<List<DriveBackupFile>> = withContext(Dispatchers.IO) {
        runCatching {
            val folderId = findOrCreateFolder(token, folderName).getOrThrow()
            val query = "'${escapeDriveQueryLiteral(folderId)}' in parents and trashed=false and mimeType!='$FOLDER_MIME'"
            val encodedQ = URLEncoder.encode(query, "UTF-8")
            val fields = URLEncoder.encode("files(id,name,size,createdTime,appProperties)", "UTF-8")
            val req = Request.Builder()
                .url("$DRIVE_API/files?q=$encodedQ&spaces=drive&orderBy=createdTime+desc&pageSize=100&fields=$fields")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    clearSession()
                    error("انتهت صلاحية الجلسة، أعد ربط حساب Google.")
                }
                if (resp.code == 403) {
                    error("صلاحية الوصول لمجلد Google Drive غير متاحة (403).")
                }
                if (!resp.isSuccessful) {
                    error("تعذر قراءة قائمة النسخ من Google Drive (${resp.code}).")
                }
                val arr = JSONObject(body).optJSONArray("files")
                val out = mutableListOf<DriveBackupFile>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.optString("name")
                        val props = obj.optJSONObject("appProperties")
                        val kind = props?.optString("backupKind")?.ifBlank {
                            if (name.endsWith(".imgback") || name.contains("-Images_")) "images" else "data"
                        } ?: if (name.endsWith(".imgback") || name.contains("-Images_")) "images" else "data"
                        val dev = props?.optString("deviceId").orEmpty()
                        out.add(
                            DriveBackupFile(
                                id = obj.getString("id"),
                                name = name,
                                sizeBytes = obj.optLong("size", 0L),
                                createdTime = obj.optString("createdTime"),
                                kind = kind,
                                deviceId = dev
                            )
                        )
                    }
                }
                val dataFiles = out.filter { it.kind == "data" }
                StoreRepository.update { st ->
                    st.settings.gdriveLastRemoteBackupCount = dataFiles.size
                    val newest = dataFiles.firstOrNull()
                    if (newest != null) {
                        st.settings.gdriveLastRemoteBackupId = newest.id
                        st.settings.gdriveLastRemoteBackupName = newest.name
                    }
                }
                out
            }
        }
    }

    suspend fun downloadBackupContent(token: String, fileId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(fileId, "UTF-8")
            val req = Request.Builder()
                .url("$DRIVE_API/files/$encodedId?alt=media")
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code == 401) {
                    clearSession()
                    error("انتهت صلاحية الجلسة، أعد ربط حساب Google.")
                }
                if (!resp.isSuccessful) {
                    error("تعذر تنزيل النسخة الاحتياطية (${resp.code}).")
                }
                if (raw.isBlank()) error("الملف المحمّل فارغ.")
                raw
            }
        }
    }

    suspend fun restoreFromDriveFile(token: String, file: DriveBackupFile): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = downloadBackupContent(token, file.id).getOrThrow()
            if (file.kind == "images") {
                val obj = JSONObject(raw)
                val logo = obj.optString("logoBase64")
                val sig = obj.optString("signatureBase64")
                val stamp = obj.optString("stampBase64")
                StoreRepository.update { st ->
                    if (logo.isNotBlank()) st.settings.docDesign.logoBase64 = logo
                    if (sig.isNotBlank()) st.settings.docDesign.signatureBase64 = sig
                    if (stamp.isNotBlank()) st.settings.docDesign.stampBase64 = stamp
                    st.backupHistory.add(0, BackupEntry(nowLabel(), file.sizeBytes, "استعادة صور من Drive: ${file.name}"))
                }
            } else {
                // Preserve this device's active Google Drive session, folder/prefix, and sync preferences
                val prev = StoreRepository.store.value.settings
                val keepConnected = prev.gdriveConnected
                val keepEmail = prev.gdriveEmail
                val keepFolder = prev.gdriveFolderName.ifBlank { DEFAULT_FOLDER_NAME }
                val keepPrefix = prev.gdriveBackupPrefix.ifBlank { DEFAULT_BACKUP_PREFIX }
                val keepDeviceId = prev.deviceId
                val keepActivated = prev.activated
                val keepActivationCode = prev.activationCode
                val keepLicenseStatus = prev.licenseStatus
                val keepLicenseStart = prev.licenseStartDate
                val keepLicenseEnd = prev.licenseEndDate
                val keepLicenseMax = prev.licenseMaxCount
                val keepLicenseCheckedAt = prev.licenseLastCheckedAt
                val keepLicenseOwner = prev.licenseOwnerName
                val keepRemoteCount = prev.gdriveLastRemoteBackupCount
                val keepRemoteId = prev.gdriveLastRemoteBackupId
                val keepRemoteName = prev.gdriveLastRemoteBackupName
                val keepDataEnabled = prev.gdriveDataEnabled
                val keepSchedule = prev.gdriveSchedule
                val keepDataHour = prev.gdriveDataTimeHour
                val keepDataMinute = prev.gdriveDataTimeMinute
                val keepImagesEnabled = prev.gdriveImagesEnabled
                val keepImagesSchedule = prev.gdriveImagesSchedule
                val keepImagesHour = prev.gdriveImagesTimeHour
                val keepImagesMinute = prev.gdriveImagesTimeMinute
                val keepWifiOnly = prev.gdriveWifiOnly
                val keepChargingOnly = prev.gdriveImagesChargingOnly
                val keepBackupOnExit = prev.gdriveBackupOnExit
                val keepRepeatExitPrompt = prev.gdriveRepeatExitPrompt

                StoreRepository.importJson(raw).getOrThrow()
                StoreRepository.update { st ->
                    if (keepConnected) st.settings.gdriveConnected = true
                    if (keepEmail.isNotBlank()) st.settings.gdriveEmail = keepEmail
                    st.settings.gdriveFolderName = keepFolder
                    st.settings.gdriveBackupPrefix = keepPrefix
                    st.settings.gdriveRyhMigrationDone = true
                    if (keepDeviceId.isNotBlank()) st.settings.deviceId = keepDeviceId
                    st.settings.activated = keepActivated
                    st.settings.activationCode = keepActivationCode
                    st.settings.licenseStatus = keepLicenseStatus
                    st.settings.licenseStartDate = keepLicenseStart
                    st.settings.licenseEndDate = keepLicenseEnd
                    st.settings.licenseMaxCount = keepLicenseMax
                    st.settings.licenseLastCheckedAt = keepLicenseCheckedAt
                    st.settings.licenseOwnerName = keepLicenseOwner
                    st.settings.gdriveLastRemoteBackupCount = keepRemoteCount
                    st.settings.gdriveLastRemoteBackupId = keepRemoteId
                    st.settings.gdriveLastRemoteBackupName = keepRemoteName
                    st.settings.gdriveDataEnabled = keepDataEnabled
                    st.settings.gdriveSchedule = keepSchedule
                    st.settings.gdriveDataTimeHour = keepDataHour
                    st.settings.gdriveDataTimeMinute = keepDataMinute
                    st.settings.gdriveImagesEnabled = keepImagesEnabled
                    st.settings.gdriveImagesSchedule = keepImagesSchedule
                    st.settings.gdriveImagesTimeHour = keepImagesHour
                    st.settings.gdriveImagesTimeMinute = keepImagesMinute
                    st.settings.gdriveWifiOnly = keepWifiOnly
                    st.settings.gdriveImagesChargingOnly = keepChargingOnly
                    st.settings.gdriveBackupOnExit = keepBackupOnExit
                    st.settings.gdriveRepeatExitPrompt = keepRepeatExitPrompt
                    st.settings.gdriveLastAttemptStatus = "نجحت الاستعادة"
                    st.backupHistory.add(0, BackupEntry(nowLabel(), file.sizeBytes, "استعادة من Drive: ${file.name}"))
                }
            }
        }
    }

    suspend fun trashBackupsOlderThanSixMonths(token: String, folderName: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val all = listBackups(token, folderName).getOrThrow()
            val cutoff = System.currentTimeMillis() - SIX_MONTHS_MS
            val latestDataId = all.firstOrNull { it.kind == "data" }?.id
            val latestImagesId = all.firstOrNull { it.kind == "images" }?.id

            var trashedCount = 0
            all.forEach { file ->
                if (file.id == latestDataId || file.id == latestImagesId) return@forEach
                val createdMs = parseIsoToMillis(file.createdTime) ?: return@forEach
                if (createdMs < cutoff) {
                    val encodedId = URLEncoder.encode(file.id, "UTF-8")
                    val req = Request.Builder()
                        .url("$DRIVE_API/files/$encodedId")
                        .header("Authorization", "Bearer $token")
                        .patch("""{"trashed":true}""".toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) trashedCount++
                    }
                }
            }
            // Refresh metadata count after cleanup
            listBackups(token, folderName)
            trashedCount
        }
    }
}

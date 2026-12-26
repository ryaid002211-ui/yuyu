package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StoreRepository
import com.example.data.todayIso
import com.example.licensing.DeveloperPortalRepository
import com.example.licensing.GoogleSignInOutcome
import com.example.licensing.LicenseRepository
import com.example.licensing.ManagedLicense
import com.example.licensing.PortalAppItem
import com.example.ui.AndroidActions
import com.example.ui.theme.themeHeaderBrush
import kotlinx.coroutines.launch

private val STATUS_LABELS = mapOf(
    "active" to "مفعّل",
    "stopped" to "موقوف",
    "blocked" to "محظور",
    "trial" to "تجريبي"
)

private fun statusBadgeColors(status: String): Pair<Color, Color> = when (status) {
    "active" -> Color(0xFFE1F4E9) to Color(0xFF16744B)
    "stopped" -> Color(0xFFEDF0F4) to Color(0xFF5E6875)
    "blocked" -> Color(0xFFFFEBEB) to Color(0xFFB13C3C)
    else -> Color(0xFFFFF2DB) to Color(0xFF95600F)
}

@Composable
fun DeveloperPortalScreen(
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(LicenseRepository.currentUser()) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var portalApps by remember { mutableStateOf<List<PortalAppItem>>(emptyList()) }
    var selectedApp by remember { mutableStateOf<PortalAppItem?>(null) }

    var licenses by remember { mutableStateOf<List<ManagedLicense>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    var showLicenseForm by remember { mutableStateOf(false) }
    var editingLicense by remember { mutableStateOf<ManagedLicense?>(null) }
    var detailLicense by remember { mutableStateOf<ManagedLicense?>(null) }
    var showAddProgram by remember { mutableStateOf(false) }

    BackHandler {
        when {
            selectedApp != null -> selectedApp = null
            else -> onClose()
        }
    }

    // Load apps after sign-in
    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            isBusy = true
            errorMsg = ""
            val res = DeveloperPortalRepository.loadPortalApps(context)
            res.onSuccess { list ->
                portalApps = list
                if (list.isEmpty()) {
                    errorMsg = "هذا الحساب (${currentUser?.email.orEmpty()}) غير مصرح له بإدارة أي برنامج."
                }
            }.onFailure { err ->
                errorMsg = err.message ?: "تعذر تحميل البرامج المصرّح بها."
            }
            isBusy = false
        } else {
            portalApps = emptyList()
            selectedApp = null
            licenses = emptyList()
        }
    }

    // Real-time license observer for the selected app
    LaunchedEffect(currentUser?.uid, selectedApp?.key) {
        val app = selectedApp
        if (currentUser != null && app != null) {
            errorMsg = ""
            DeveloperPortalRepository.observeLicensesForApp(
                context = context,
                appKey = app.key,
                onError = { msg -> errorMsg = msg }
            ).collect { list ->
                licenses = list
                detailLicense = detailLicense?.let { cur -> list.find { it.docId == cur.docId } }
            }
        } else {
            licenses = emptyList()
        }
    }

    val filteredLicenses = remember(licenses, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        licenses.filter { d ->
            val matchText = q.isBlank() ||
                d.deviceCode.lowercase().contains(q) ||
                d.deviceModel.lowercase().contains(q) ||
                d.ownerName.lowercase().contains(q) ||
                d.activationKey.lowercase().contains(q)
            val matchStatus = statusFilter == "all" || d.status == statusFilter
            matchText && matchStatus
        }
    }

    val isAdmin = DeveloperPortalRepository.isMasterAdmin(currentUser)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(themeHeaderBrush())
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = {
                    if (selectedApp != null) selectedApp = null else onClose()
                },
                modifier = Modifier
                    .testTag("dev_portal_back_button")
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.16f))
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedApp?.let { "لوحة ${it.name}" } ?: "لوحة تحكم المطور",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 17.sp
                )
                Text(
                    text = currentUser?.email ?: "إدارة التراخيص والأجهزة سحابياً",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (currentUser != null) {
                IconButton(
                    onClick = {
                        scope.launch {
                            LicenseRepository.signOut(context)
                            currentUser = null
                            errorMsg = ""
                        }
                    },
                    modifier = Modifier
                        .testTag("dev_portal_logout_button")
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Icon(Icons.Default.Logout, contentDescription = "تسجيل الخروج", tint = Color.White)
                }
            }
        }

        when {
            currentUser == null -> {
                // Google Sign-In Gate
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Text(
                                text = "بوابة المطورين المدمجة",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "سجّل الدخول بحساب Google المعتمد للتحكم المباشر في الأجهزة وتفعيل التراخيص بدون الحاجة لفتح ملف HTML في المتصفح.",
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (errorMsg.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFFEBEB),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorMsg,
                                        color = Color(0xFFB3261E),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        errorMsg = ""
                                        try {
                                            when (val res = LicenseRepository.signInWithGoogle(context)) {
                                                is GoogleSignInOutcome.Success -> currentUser = res.user
                                                is GoogleSignInOutcome.Cancelled -> errorMsg = "تم إلغاء تسجيل الدخول."
                                                is GoogleSignInOutcome.Error -> errorMsg = res.message
                                            }
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("dev_portal_google_signin_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text("تسجيل دخول المطور عبر Google", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            selectedApp == null -> {
                // Programs picker
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isBusy) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    if (errorMsg.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFFEBEB),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg,
                                    color = Color(0xFFB3261E),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    items(portalApps, key = { it.key }) { app ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedApp = app }
                                .testTag("dev_portal_app_${app.key}"),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (app.featured) 2.dp else 1.dp,
                                if (app.featured) Color(0xFF168A49) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shadowElevation = 2.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (app.featured) Color(0xFFE4F7EE)
                                                else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(app.icon, fontSize = 22.sp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Text(
                                            app.description.ifBlank { "إدارة تراخيص ${app.name}" },
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Button(
                                    onClick = { selectedApp = app },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("الدخول إلى أجهزة ${app.name}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (isAdmin) {
                        item {
                            OutlinedButton(
                                onClick = { showAddProgram = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("dev_portal_add_program_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة برنامج مطور جديد", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            else -> {
                // Selected app licenses dashboard
                val activeApp = selectedApp!!
                val totalCount = licenses.size
                val activeCount = licenses.count { it.status == "active" }
                val stoppedCount = licenses.count { it.status == "stopped" || it.status == "blocked" }
                val trialCount = licenses.count { it.status == "trial" }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (errorMsg.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFEBEB),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg,
                                    color = Color(0xFFB3261E),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    // Stats row
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PortalStatCard("الكل", totalCount, Color(0xFF1E3A8A), Modifier.weight(1f))
                            PortalStatCard("مفعّل", activeCount, Color(0xFF168258), Modifier.weight(1f))
                            PortalStatCard("موقوف", stoppedCount, Color(0xFFB13C3C), Modifier.weight(1f))
                            PortalStatCard("تجريبي", trialCount, Color(0xFFAD5C13), Modifier.weight(1f))
                        }
                    }

                    // Search + Filter + Add
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                label = { Text("بحث بالكود أو العميل أو الجهاز...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "all" to "الكل",
                                    "active" to "مفعّل",
                                    "trial" to "تجريبي",
                                    "stopped" to "موقوف",
                                    "blocked" to "محظور"
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = statusFilter == key,
                                        onClick = { statusFilter = key },
                                        label = { Text(label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    editingLicense = null
                                    showLicenseForm = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("dev_portal_add_device_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("إضافة / تفعيل جهاز جديد", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (filteredLicenses.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لا توجد أجهزة مطابقة حالياً.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredLicenses, key = { it.docId }) { item ->
                            val (pillBg, pillFg) = statusBadgeColors(item.status)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { detailLicense = item },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.deviceModel.ifBlank { "جهاز Android" },
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = item.deviceCode,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(shape = RoundedCornerShape(16.dp), color = pillBg) {
                                            Text(
                                                text = STATUS_LABELS[item.status] ?: item.status,
                                                color = pillFg,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "العميل: ${item.ownerName.ifBlank { "—" }}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "حتى: ${LicenseRepository.formatDateDisplay(item.endDate)}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "العمليات: ${item.usedCount} / ${if (item.maxCount <= 0) "مفتوح" else item.maxCount}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = if (item.ownerUid.isBlank()) "بانتظار الربط" else "مرتبط بجهاز",
                                            fontSize = 11.sp,
                                            color = if (item.ownerUid.isBlank()) Color(0xFFB45309) else Color(0xFF16744B),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Detail Dialog
                detailLicense?.let { item ->
                    AlertDialog(
                        onDismissRequest = { detailLicense = null },
                        title = { Text("إدارة ترخيص الجهاز", fontWeight = FontWeight.Bold) },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("الكود: ${item.deviceCode}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                Text("الجهاز: ${item.deviceModel}")
                                Text("العميل: ${item.ownerName.ifBlank { "—" }}")
                                Text("الحالة: ${STATUS_LABELS[item.status] ?: item.status}")
                                Text("الفترة: ${LicenseRepository.formatDateDisplay(item.startDate)} إلى ${LicenseRepository.formatDateDisplay(item.endDate)}")
                                Text("العمليات: ${item.usedCount} / ${if (item.maxCount <= 0) "مفتوح" else item.maxCount}")
                                if (item.activationKey.isNotBlank()) {
                                    Text("رمز التفعيل اليدوي: ${item.activationKey}", fontFamily = FontFamily.Monospace)
                                }
                                HorizontalDivider()
                                Text("تغيير الحالة الفوري:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                DeveloperPortalRepository.updateLicenseStatus(context, item.docId, "active")
                                                    .onSuccess { StoreRepository.showToast("تم التفعيل بنجاح ✓") }
                                                    .onFailure { StoreRepository.showToast(it.message ?: "تعذر التحديث") }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF168258)),
                                        contentPadding = PaddingValues(4.dp)
                                    ) { Text("تفعيل", fontSize = 12.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                DeveloperPortalRepository.updateLicenseStatus(context, item.docId, "stopped")
                                                    .onSuccess { StoreRepository.showToast("تم الإيقاف") }
                                                    .onFailure { StoreRepository.showToast(it.message ?: "تعذر التحديث") }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(4.dp)
                                    ) { Text("إيقاف", fontSize = 12.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                DeveloperPortalRepository.updateLicenseStatus(context, item.docId, "blocked")
                                                    .onSuccess { StoreRepository.showToast("تم الحظر") }
                                                    .onFailure { StoreRepository.showToast(it.message ?: "تعذر التحديث") }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(4.dp)
                                    ) { Text("حظر", fontSize = 12.sp, color = Color(0xFFB3261E)) }
                                }
                                if (item.ownerUid.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                DeveloperPortalRepository.unlinkLicenseDevice(context, item.docId)
                                                    .onSuccess { StoreRepository.showToast("تم فك الارتباط — جاهز لنقل التفعيل لهاتف جديد") }
                                                    .onFailure { StoreRepository.showToast(it.message ?: "تعذر فك الارتباط") }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("فك الارتباط (نقل لهاتف جديد)")
                                    }
                                }
                                if (item.activationKey.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { AndroidActions.copyText(context, "رمز التفعيل", item.activationKey) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("نسخ رمز التفعيل")
                                    }
                                }
                                Button(
                                    onClick = {
                                        val msg = buildString {
                                            append("تم تفعيل تطبيق ${activeApp.name} بنجاح ✓\n")
                                            append("كود الجهاز: ${item.deviceCode}\n")
                                            if (item.activationKey.isNotBlank()) append("رمز التفعيل اليدوي: ${item.activationKey}\n")
                                            append("الحالة: ${STATUS_LABELS[item.status] ?: item.status}\n")
                                            append("صالح حتى: ${LicenseRepository.formatDateDisplay(item.endDate)}\n")
                                            append("العمليات: ${if (item.maxCount <= 0) "مفتوح" else item.maxCount}")
                                        }
                                        AndroidActions.openWhatsApp(context, "", msg)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                                ) {
                                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("مشاركة التفعيل عبر واتساب")
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            editingLicense = item
                                            detailLicense = null
                                            showLicenseForm = true
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("تعديل")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                DeveloperPortalRepository.deleteLicense(context, item.docId)
                                                    .onSuccess {
                                                        detailLicense = null
                                                        StoreRepository.showToast("تم حذف الجهاز")
                                                    }
                                                    .onFailure { StoreRepository.showToast(it.message ?: "تعذر الحذف") }
                                            }
                                        },
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFB3261E), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("حذف", color = Color(0xFFB3261E))
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { detailLicense = null }) { Text("إغلاق") }
                        }
                    )
                }

                // Add / Edit License Dialog
                if (showLicenseForm) {
                    val edit = editingLicense
                    var code by remember(edit) { mutableStateOf(edit?.deviceCode ?: "") }
                    var model by remember(edit) { mutableStateOf(edit?.deviceModel ?: "") }
                    var owner by remember(edit) { mutableStateOf(edit?.ownerName ?: "") }
                    var status by remember(edit) { mutableStateOf(edit?.status ?: "active") }
                    var startDate by remember(edit) { mutableStateOf(edit?.startDate ?: todayIso()) }
                    var endDate by remember(edit) { mutableStateOf(edit?.endDate ?: DeveloperPortalRepository.plusDaysIso(365)) }
                    var usedStr by remember(edit) { mutableStateOf((edit?.usedCount ?: 0).toString()) }
                    var maxStr by remember(edit) { mutableStateOf((edit?.maxCount ?: 0).toString()) }
                    var key by remember(edit) { mutableStateOf(edit?.activationKey ?: if (edit == null) DeveloperPortalRepository.generateActivationKey() else "") }
                    var saving by remember { mutableStateOf(false) }

                    AlertDialog(
                        onDismissRequest = { if (!saving) showLicenseForm = false },
                        title = { Text(if (edit == null) "إضافة / تفعيل جهاز" else "تعديل بيانات الترخيص") },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = code,
                                    onValueChange = { code = it.trim().lowercase() },
                                    label = { Text("كود الجهاز (16 رمز)") },
                                    enabled = edit == null,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = model,
                                    onValueChange = { model = it },
                                    label = { Text("اسم الجهاز / الطراز") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = owner,
                                    onValueChange = { owner = it },
                                    label = { Text("اسم العميل") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text("حالة الترخيص:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("active" to "مفعّل", "trial" to "تجريبي", "stopped" to "موقوف", "blocked" to "محظور").forEach { (k, lbl) ->
                                        FilterChip(
                                            selected = status == k,
                                            onClick = { status = k },
                                            label = { Text(lbl) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = startDate,
                                    onValueChange = { startDate = it.trim() },
                                    label = { Text("بداية الاشتراك (YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = endDate,
                                    onValueChange = { endDate = it.trim() },
                                    label = { Text("نهاية الاشتراك (YYYY-MM-DD)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = usedStr,
                                        onValueChange = { usedStr = it.filter { c -> c.isDigit() } },
                                        label = { Text("المستخدم") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = maxStr,
                                        onValueChange = { maxStr = it.filter { c -> c.isDigit() } },
                                        label = { Text("الحد (0=مفتوح)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                OutlinedTextField(
                                    value = key,
                                    onValueChange = { key = it.trim() },
                                    label = { Text("رمز التفعيل اليدوي (اختياري)") },
                                    trailingIcon = {
                                        IconButton(onClick = { key = DeveloperPortalRepository.generateActivationKey() }) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = "توليد رمز")
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !saving,
                                onClick = {
                                    scope.launch {
                                        saving = true
                                        val res = DeveloperPortalRepository.saveLicense(
                                            context = context,
                                            existing = edit,
                                            appItem = activeApp,
                                            rawDeviceCode = code,
                                            deviceModel = model,
                                            ownerName = owner,
                                            status = status,
                                            startDate = startDate,
                                            endDate = endDate,
                                            usedCount = usedStr.toIntOrNull() ?: 0,
                                            maxCount = maxStr.toIntOrNull() ?: 0,
                                            activationKey = key
                                        )
                                        saving = false
                                        res.onSuccess {
                                            showLicenseForm = false
                                            StoreRepository.showToast("تم حفظ الترخيص في السحابة ✓")
                                        }.onFailure { err ->
                                            StoreRepository.showToast(err.message ?: "تعذر الحفظ")
                                        }
                                    }
                                }
                            ) { Text("حفظ") }
                        },
                        dismissButton = {
                            TextButton(enabled = !saving, onClick = { showLicenseForm = false }) { Text("إلغاء") }
                        }
                    )
                }
            }
        }
    }

    if (showAddProgram) {
        var name by remember { mutableStateOf("") }
        var key by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var saving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!saving) showAddProgram = false },
            title = { Text("إضافة برنامج مطور جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم البرنامج") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = key, onValueChange = { key = it.trim().lowercase() }, label = { Text("معرّف إنجليزي (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it.trim() }, label = { Text("بريد Google للمطور") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    enabled = !saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            val res = DeveloperPortalRepository.createPortalApp(context, key, name, email, desc)
                            saving = false
                            res.onSuccess {
                                showAddProgram = false
                                DeveloperPortalRepository.loadPortalApps(context).onSuccess { portalApps = it }
                                StoreRepository.showToast("تم إنشاء البرنامج وحفظه ✓")
                            }.onFailure { err ->
                                StoreRepository.showToast(err.message ?: "تعذر إنشاء البرنامج")
                            }
                        }
                    }
                ) { Text("إنشاء") }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showAddProgram = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun PortalStatCard(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(count.toString(), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = accent)
        }
    }
}

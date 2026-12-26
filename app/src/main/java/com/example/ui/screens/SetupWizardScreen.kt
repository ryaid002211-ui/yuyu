package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Account
import com.example.data.Cashbox
import com.example.data.Folder
import com.example.data.ItemGroup
import com.example.data.StoreItem
import com.example.data.StoreRepository
import com.example.data.isMainFolderName
import com.example.data.toEnglishDigits
import com.example.ui.theme.GreenSuccess
import com.example.ui.theme.RedDanger
import com.example.ui.theme.themeHeaderBrush

private enum class SetupStep(
    val number: Int,
    val ordinalLabel: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val icon: ImageVector
) {
    SELLERS(
        number = 1,
        ordinalLabel = "أولاً",
        title = "أنشئ حسابات البياعين",
        shortTitle = "البياعين",
        subtitle = "أضف أسماء البياعين الذين تتعامل معهم لتسجيل الحوالات والتفاصيل اليومية.",
        icon = Icons.Rounded.Groups
    ),
    SUPPLIERS(
        number = 2,
        ordinalLabel = "ثانياً",
        title = "أنشئ حسابات الموردين",
        shortTitle = "الموردين",
        subtitle = "أضف الموردين والرعية لمتابعة الشراء والمدفوعات والأرصدة.",
        icon = Icons.Rounded.LocalShipping
    ),
    RENT_ACCOUNTS(
        number = 3,
        ordinalLabel = "ثالثاً",
        title = "أنشئ حسابات الإجارات جديد",
        shortTitle = "الإجارات",
        subtitle = "أضف حسابات الإجارات الجديدة لتنظيم التوزيع والمصروفات المرتبطة بها.",
        icon = Icons.Rounded.ReceiptLong
    ),
    EXPENSE_OWNERS(
        number = 4,
        ordinalLabel = "رابعاً",
        title = "أنشئ حسابات المخروجات",
        shortTitle = "المخروجات",
        subtitle = "أضف حسابات العمال والمواد والمخروجات اليومية لتسجيلها بسهولة.",
        icon = Icons.Rounded.Payments
    ),
    VISIBLE_QAT_TYPES(
        number = 5,
        ordinalLabel = "خامساً",
        title = "تفعيل الشروات الظاهرة",
        shortTitle = "الشروات",
        subtitle = "فعّل أو أخفِ أنواع الشروات التي تتعامل بها لتظهر في المشتريات والمبيعات والتحويلات والبياعين اليوميين.",
        icon = Icons.Rounded.Eco
    ),
    CASHBOXES(
        number = 6,
        ordinalLabel = "سادساً",
        title = "أنشئ صناديق الصرافين من الصفر",
        shortTitle = "الصرافين",
        subtitle = "أنشئ صناديق صرافين الشمال (يمني قديم) والجنوب (يمني جديد) من الصفر لإدارة التحويلات والأرصدة.",
        icon = Icons.Rounded.AccountBalance
    )
}

@Composable
fun SetupWizardScreen(
    onFinish: () -> Unit,
    toastMsg: String? = null
) {
    val store by StoreRepository.store.collectAsState()
    var stepIndex by remember { mutableIntStateOf(0) }
    val steps = SetupStep.entries
    val currentStep = steps[stepIndex]

    val progress by animateFloatAsState(
        targetValue = (stepIndex + 1).toFloat() / steps.size.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "setup_progress"
    )

    BackHandler {
        if (stepIndex > 0) stepIndex--
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top themed header with step progress and skip action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(themeHeaderBrush())
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = "الخطوة ${currentStep.number} من ${steps.size}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("setup_skip_button"),
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                    ) {
                        Text(
                            text = "تخطي",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "شاشة البداية السريعة",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "جهّز حساباتك الأساسية الآن أو تخطَّ هذه الخطوات وعدّلها لاحقاً في أي وقت.",
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }

                // Linear progress indicator
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )

                // Quick jump step pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.forEachIndexed { idx, s ->
                        val active = idx == stepIndex
                        val done = idx < stepIndex
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { stepIndex = idx }
                                .testTag("setup_step_pill_${s.number}"),
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                active -> Color.White
                                done -> Color.White.copy(alpha = 0.28f)
                                else -> Color.White.copy(alpha = 0.12f)
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) MaterialTheme.colorScheme.primary
                                            else Color.White.copy(alpha = 0.28f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (done) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    } else {
                                        Text(
                                            text = "${s.number}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = s.shortTitle,
                                    color = if (active) MaterialTheme.colorScheme.primary else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Step content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
            ) {
                AnimatedContent(
                    targetState = stepIndex,
                    transitionSpec = {
                        val dir = if (targetState > initialState) -1 else 1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 6 * dir })
                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 6 * dir })
                    },
                    label = "setup_step_content"
                ) { idx ->
                    val step = steps[idx]
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .align(Alignment.CenterHorizontally)
                        ) {
                            when (step) {
                                SetupStep.SELLERS -> AccountSetupStepContent(
                                    step = step,
                                    kind = "customer",
                                    accounts = store.customers,
                                    folders = store.customerFolders,
                                    namePlaceholder = "مثال: محمد علي / بياع صنعاء",
                                    emptyHint = "لم يتم إضافة أي حساب بياع بعد"
                                )
                                SetupStep.SUPPLIERS -> AccountSetupStepContent(
                                    step = step,
                                    kind = "supplier",
                                    accounts = store.suppliers,
                                    folders = store.supplierFolders,
                                    namePlaceholder = "مثال: مورد همدان / رعية",
                                    emptyHint = "لم يتم إضافة أي حساب مورد بعد"
                                )
                                SetupStep.RENT_ACCOUNTS -> AccountSetupStepContent(
                                    step = step,
                                    kind = "rentOwner",
                                    accounts = store.rentOwners,
                                    folders = store.rentOwnerFolders,
                                    namePlaceholder = "مثال: إجارات رداع / شحن",
                                    emptyHint = "لم يتم إضافة أي حساب إجارات بعد"
                                )
                                SetupStep.EXPENSE_OWNERS -> AccountSetupStepContent(
                                    step = step,
                                    kind = "expenseOwner",
                                    accounts = store.expenseOwners,
                                    folders = store.expenseOwnerFolders,
                                    namePlaceholder = "مثال: عمال المحل / خرج مواد",
                                    emptyHint = "لم يتم إضافة أي حساب مخروجات بعد"
                                )
                                SetupStep.VISIBLE_QAT_TYPES -> VisibleQatTypesSetupStepContent(
                                    step = step,
                                    store = store
                                )
                                SetupStep.CASHBOXES -> CashboxesSetupStepContent(
                                    step = step,
                                    cashboxes = store.cashboxes,
                                    usedBoxIds = remember(store.cash) {
                                        store.cash.map { it.boxId }.toSet()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom navigation bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = { stepIndex-- },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("setup_prev_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("السابق", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onFinish,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("setup_bottom_skip_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text("تخطي الإعداد", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        val isLast = stepIndex == steps.lastIndex
                        Button(
                            onClick = {
                                if (isLast) onFinish() else stepIndex++
                            },
                            modifier = Modifier
                                .weight(1.35f)
                                .heightIn(min = 48.dp)
                                .testTag("setup_next_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = if (isLast) "إنهاء وبدء الاستخدام" else "التالي",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                imageVector = if (isLast) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Toast overlay so feedback messages remain visible inside the wizard
        if (!toastMsg.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp, start = 20.dp, end = 20.dp),
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                shadowElevation = 6.dp
            ) {
                Text(
                    text = toastMsg,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun StepIntroCard(
    step: SetupStep,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = step.icon,
                        contentDescription = step.title,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = step.ordinalLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = step.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Text(
                text = step.subtitle,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            content()
        }
    }
}

@Composable
private fun AccountSetupStepContent(
    step: SetupStep,
    kind: String,
    accounts: List<Account>,
    folders: List<Folder>,
    namePlaceholder: String,
    emptyHint: String
) {
    val orderedFolders = remember(folders) {
        folders.filterNot { isMainFolderName(it.name) } + folders.filter { isMainFolderName(it.name) }
    }
    var name by remember(kind) { mutableStateOf("") }
    var phone by remember(kind) { mutableStateOf("") }
    var selectedFolderId by remember(kind) { mutableStateOf("") }
    var folderError by remember(kind) { mutableStateOf(false) }

    val submit: () -> Unit = {
        val cleanName = name.trim()
        when {
            cleanName.isBlank() -> StoreRepository.showToast("أدخل اسم الحساب أولاً")
            selectedFolderId.isBlank() || orderedFolders.none { it.id == selectedFolderId } -> {
                folderError = true
                StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
            }
            accounts.any { it.name.trim().equals(cleanName, ignoreCase = true) } ->
                StoreRepository.showToast("هذا الحساب موجود مسبقاً")
            else -> {
                val createdId = StoreRepository.quickAddAccount(
                    kind = kind,
                    name = cleanName,
                    phone = phone.trim(),
                    folderId = selectedFolderId
                )
                if (createdId == null) {
                    folderError = true
                    StoreRepository.showToast("يجب اختيار المجلد أولاً قبل إضافة الحساب")
                } else {
                    name = ""
                    phone = ""
                    folderError = false
                    StoreRepository.showToast("تمت إضافة الحساب: $cleanName")
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepIntroCard(step) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.toEnglishDigits() },
                label = { Text("اسم الحساب *") },
                placeholder = { Text(namePlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_account_name_input_$kind")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.toEnglishDigits() },
                label = { Text("رقم الهاتف (اختياري)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_account_phone_input_$kind")
            )
            if (orderedFolders.isNotEmpty()) {
                FolderSelectorField(
                    folders = orderedFolders,
                    selectedFolderId = selectedFolderId,
                    onFolderSelected = {
                        selectedFolderId = it
                        folderError = false
                    },
                    isError = folderError,
                    testTag = "setup_account_folder_picker_$kind"
                )
                if (folderError) {
                    Text(
                        text = "يجب اختيار المجلد أولاً قبل إضافة الحساب.",
                        color = RedDanger,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "لا توجد مجلدات متاحة حالياً — أضف مجلداً أولاً لإضافة الحساب.",
                    color = RedDanger,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("setup_add_button_$kind"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة الحساب", fontWeight = FontWeight.ExtraBold)
            }
        }

        AddedItemsCard(
            title = "الحسابات الحالية (${accounts.size})",
            emptyHint = emptyHint,
            emptyIcon = step.icon
        ) {
            accounts.forEach { acc ->
                val canDelete = acc.balance == 0.0 &&
                    acc.transactions.isEmpty() &&
                    acc.dayInvoices.isEmpty() &&
                    acc.transfers.isEmpty()
                val folderName = orderedFolders.find { it.id == acc.folderId }?.name
                val sub = listOfNotNull(
                    folderName?.takeIf { it.isNotBlank() },
                    acc.phone.takeIf { it.isNotBlank() }
                ).joinToString(" • ").takeIf { it.isNotBlank() }
                SetupRowItem(
                    icon = step.icon,
                    title = acc.name,
                    subtitle = sub,
                    onDelete = if (canDelete) {
                        {
                            StoreRepository.deleteAccount(kind, acc.id)
                            StoreRepository.showToast("تم حذف الحساب")
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun QatItemsSetupStepContent(
    step: SetupStep,
    items: List<StoreItem>,
    groups: List<ItemGroup>,
    units: List<String>,
    usedItemIds: Set<Long>
) {
    var name by remember { mutableStateOf("") }
    var selectedUnit by remember(units) { mutableStateOf(units.firstOrNull() ?: "حبة") }
    var expenseUnitsStr by remember { mutableStateOf("1") }

    val submit: () -> Unit = {
        val cleanName = name.trim()
        val parsedUnits = expenseUnitsStr.trim().ifBlank { "1" }.toDoubleOrNull()
        when {
            cleanName.isBlank() -> StoreRepository.showToast("أدخل اسم نوع القات أولاً")
            parsedUnits == null || parsedUnits <= 0.0 ->
                StoreRepository.showToast("أدخل عدداً صحيحاً أكبر من صفر لكل حبة")
            items.any { it.name.trim().equals(cleanName, ignoreCase = true) } ->
                StoreRepository.showToast("هذا الاسم موجود مسبقاً")
            else -> {
                StoreRepository.update { st ->
                    val resolvedUnit = selectedUnit.ifBlank { "حبة" }
                    if (st.itemGroups.isEmpty()) {
                        st.itemGroups.add(
                            ItemGroup(
                                id = System.currentTimeMillis(),
                                name = "أنواع القات",
                                unit = resolvedUnit
                            )
                        )
                    }
                    val cat = st.itemGroups.first().name
                    val firstWh = st.warehouses.firstOrNull()?.id ?: 1L
                    val nextId = maxOf(
                        System.currentTimeMillis(),
                        (st.items.maxOfOrNull { it.id } ?: 0L) + 1L
                    )
                    st.items.add(
                        StoreItem(
                            id = nextId,
                            name = cleanName,
                            barcode = "",
                            category = cat,
                            unit = resolvedUnit,
                            cost = 0.0,
                            margin = 0.0,
                            price = 0.0,
                            min = 5.0,
                            stock = mutableMapOf(firstWh to 0.0),
                            expenseUnitsPerPiece = parsedUnits
                        )
                    )
                }
                name = ""
                expenseUnitsStr = "1"
                StoreRepository.showToast("تمت إضافة نوع القات: $cleanName")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepIntroCard(step) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.toEnglishDigits() },
                label = { Text("اسم نوع القات *") },
                placeholder = { Text("مثال: صبري / برعي / صغير") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_qat_item_name_input")
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "وحدة القياس",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    units.forEach { u ->
                        val active = u == selectedUnit
                        FilterChip(
                            selected = active,
                            onClick = { selectedUnit = u },
                            label = { Text(u, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "تحديد الاحتساب في الخرج",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = expenseUnitsStr,
                        onValueChange = { expenseUnitsStr = it.toEnglishDigits() },
                        label = { Text("العدد لكل حبة") },
                        placeholder = { Text("مثال: 1 أو 2 أو 4") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_qat_item_expense_units_input")
                    )
                    Text(
                        text = "أي كل كم حبات يساوي 1 حبة ويضاف عليها خرج حبة واحدة",
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("setup_add_qat_item_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة نوع القات", fontWeight = FontWeight.ExtraBold)
            }
        }

        AddedItemsCard(
            title = "أسماء القات الحالية (${items.size})",
            emptyHint = "لم يتم إضافة أي نوع قات بعد",
            emptyIcon = step.icon
        ) {
            items.forEach { itm ->
                val canDelete = itm.id !in usedItemIds && StoreRepository.totalQty(itm) == 0.0
                val ratio = itm.expenseUnitsPerPiece.let { if (it > 0.0) it else 1.0 }
                val ratioLabel = "الخرج: كل ${StoreRepository.fmt(ratio)} = 1 حبة"
                val sub = listOfNotNull(
                    "الوحدة: ${itm.unit}",
                    ratioLabel,
                    groups.find { it.name == itm.category }?.name?.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                SetupRowItem(
                    icon = step.icon,
                    title = itm.name,
                    subtitle = sub,
                    onDelete = if (canDelete) {
                        {
                            StoreRepository.update { st ->
                                st.items.removeAll { it.id == itm.id }
                            }
                            StoreRepository.showToast("تم حذف نوع القات")
                        }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun VisibleQatTypesSetupStepContent(
    step: SetupStep,
    store: com.example.data.YafaceStore
) {
    val allTypes = remember(store.itemGroups, store.dailySellerTypes) {
        StoreRepository.allQatTypeNamesForSettings(store)
    }
    val activeCount = allTypes.count { StoreRepository.isQatTypeVisible(store.settings, it) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepIntroCard(step) {
            Text(
                text = "المفعّلة حالياً: $activeCount من ${allTypes.size} — الإخفاء لا يحذف أي بيانات سابقة ويمكنك التعديل دائماً.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    StoreRepository.setAllQatTypesVisible(true)
                    StoreRepository.showToast("تم تفعيل جميع الشروات")
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("setup_qat_enable_all"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("تفعيل الكل", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = {
                    StoreRepository.setAllQatTypesVisible(false)
                    StoreRepository.showToast("تم إخفاء جميع الشروات")
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("setup_qat_disable_all"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("إخفاء الكل", fontWeight = FontWeight.Bold)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allTypes.forEachIndexed { idx, typeName ->
                val isEnabled = StoreRepository.isQatTypeVisible(store.settings, typeName)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            StoreRepository.setQatTypeVisible(typeName, !isEnabled)
                        }
                        .testTag("setup_qat_type_row_$idx"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isEnabled) GreenSuccess.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isEnabled) GreenSuccess.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Eco,
                                    contentDescription = typeName,
                                    tint = if (isEnabled) GreenSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = typeName,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (isEnabled) "مفعّل" else "مخفي",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isEnabled) GreenSuccess else RedDanger
                                )
                            }
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = { checked ->
                                StoreRepository.setQatTypeVisible(typeName, checked)
                            },
                            modifier = Modifier.testTag("setup_toggle_qat_type_$idx")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CashboxesSetupStepContent(
    step: SetupStep,
    cashboxes: List<Cashbox>,
    usedBoxIds: Set<Long>
) {
    val northBoxes = remember(cashboxes) { cashboxes.filter { it.scope == "main" } }
    val southBoxes = remember(cashboxes) { cashboxes.filter { it.scope == "south" } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepIntroCard(step) {
            Text(
                text = "لا توجد صناديق افتراضية؛ أضف صناديقك الخاصة في الشمال والجنوب بالأسماء التي تريدها.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        CashboxScopeCard(
            title = "صناديق صرافين الشمال",
            subtitle = "العملة الأساسية: يمني قديم",
            placeholder = "مثال: الكريمي شمال / النجم",
            scope = "main",
            boxes = northBoxes,
            usedBoxIds = usedBoxIds
        )

        CashboxScopeCard(
            title = "صناديق صرافين الجنوب",
            subtitle = "العملة الأساسية: يمني جديد",
            placeholder = "مثال: الكريمي جنوب / البسيري",
            scope = "south",
            boxes = southBoxes,
            usedBoxIds = usedBoxIds
        )
    }
}

@Composable
private fun CashboxScopeCard(
    title: String,
    subtitle: String,
    placeholder: String,
    scope: String,
    boxes: List<Cashbox>,
    usedBoxIds: Set<Long>
) {
    var boxName by remember(scope) { mutableStateOf("") }

    val submit: () -> Unit = {
        val cleanName = boxName.trim()
        when {
            cleanName.isBlank() -> StoreRepository.showToast("أدخل اسم الصندوق أولاً")
            boxes.any { it.name.trim().equals(cleanName, ignoreCase = true) } ->
                StoreRepository.showToast("هذا الصندوق موجود مسبقاً")
            else -> {
                StoreRepository.quickAddCashbox(cleanName, scope)
                boxName = ""
                StoreRepository.showToast("تمت إضافة الصندوق: $cleanName")
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text(subtitle, fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${boxes.size}",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            OutlinedTextField(
                value = boxName,
                onValueChange = { boxName = it.toEnglishDigits() },
                label = { Text("اسم الصندوق / الصراف") },
                placeholder = { Text(placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_cashbox_input_$scope")
            )

            Button(
                onClick = submit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("setup_add_cashbox_button_$scope"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("إضافة صندوق", fontWeight = FontWeight.ExtraBold)
            }

            if (boxes.isEmpty()) {
                Text(
                    text = if (scope == "south") "لم تتم إضافة أي صندوق في الجنوب بعد" else "لم تتم إضافة أي صندوق في الشمال بعد",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                boxes.forEach { b ->
                    val canDelete = b.opening == 0.0 && b.id !in usedBoxIds
                    SetupRowItem(
                        icon = Icons.Rounded.AccountBalance,
                        title = b.name,
                        subtitle = if (scope == "south") "صرافين الجنوب" else "صرافين الشمال",
                        onDelete = if (canDelete) {
                            {
                                val err = StoreRepository.deleteCashbox(b.id)
                                StoreRepository.showToast(err ?: "تم حذف الصندوق")
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun AddedItemsCard(
    title: String,
    emptyHint: String,
    emptyIcon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            // Peek if content emits nothing by checking inside caller? Let caller handle empty message cleanly:
            content()
            if (title.endsWith("(0)")) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = emptyIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = emptyHint,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = if (onDelete != null) 4.dp else 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف $title",
                        tint = RedDanger,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

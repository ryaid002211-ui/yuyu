package com.example.ui.screens

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.themeHeaderBrush
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal val RemitHeaderBlue = Color(0xFF0A4DA2)
internal val RemitActionBlue = Color(0xFF0B4DB5)
internal val RemitTabActiveBlue = Color(0xFF0939C9)
internal val RemitOrange = Color(0xFFF29200)
internal val RemitBorder = Color(0xFF4F6B8A)
internal val RemitBg = Color(0xFFF6F8FB)
internal val RemitTextDark = Color(0xFF172536)
internal val RemitMuted = Color(0xFF64748B)
internal val RemitGreen = Color(0xFF1E7E34)
internal val RemitRed = Color(0xFFC0392B)

@Composable
internal fun OpScreenTopBar(
    title: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    backTestTag: String = "op_back_button",
    settingsTestTag: String = "op_settings_button"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(themeHeaderBrush())
            .statusBarsPadding()
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag(backTestTag)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "رجوع",
                tint = Color.White
            )
        }
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 17.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag(settingsTestTag)
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "الإعدادات",
                tint = Color.White
            )
        }
    }
}

@Composable
internal fun OpDateBadge(
    dateIso: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "op_date_button"
) {
    val badgeLine1 = remember(dateIso) {
        runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso) ?: Date()
            val dayName = SimpleDateFormat("EEEE", Locale("ar", "YE")).format(sdf)
            val timeNow = SimpleDateFormat("hh:mm a", Locale.US).format(Date())
            "$dayName $timeNow"
        }.getOrElse { dateIso }
    }
    val badgeLine2 = remember(dateIso) { dateIso.replace('-', '/') }

    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(themeHeaderBrush())
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = badgeLine1,
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = badgeLine2,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
internal fun OpScopeTab(
    line1: String,
    line2: String? = null,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (active) RemitTabActiveBlue else Color(0xFFEBF2FC),
        border = BorderStroke(
            width = if (active) 1.6.dp else 1.dp,
            color = if (active) RemitTabActiveBlue else Color(0xFF9EB9E3)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = line1,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (active) Color.White else RemitHeaderBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!line2.isNullOrBlank()) {
                Text(
                    text = line2,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) Color.White.copy(alpha = 0.92f) else RemitMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun OpSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = RemitTextDark,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        textAlign = TextAlign.Start
    )
}

@Composable
internal fun OpBalanceBanner(
    text: String,
    background: Color = RemitOrange,
    contentColor: Color = Color.White,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = background,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            color = contentColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 12.5.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
internal fun OpSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String = "ابحث عن الحساب من هنا",
    testTag: String = "op_account_search"
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.3.dp, RemitOrange),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = placeholder,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = RemitOrange
                )
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RemitTextDark,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(RemitOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 2.dp)
                        .testTag(testTag)
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable { onQueryChange("") }
                    .testTag("${testTag}_clear"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(RemitOrange),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "مسح البحث",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun OpDropdownCard(
    text: String,
    isPlaceholder: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onAddClick: (() -> Unit)? = null,
    addDescription: String = "إضافة",
    dropdownTestTag: String = "op_dropdown",
    addTestTag: String = "op_add_button",
    menuContent: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(1.2.dp, RemitBorder),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onAddClick != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clickable(onClick = onAddClick)
                            .testTag(addTestTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(RemitHeaderBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = addDescription,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(10.dp))
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onExpandedChange(true) }
                        .padding(horizontal = 6.dp)
                        .testTag(dropdownTestTag),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = text,
                        fontSize = 14.5.sp,
                        fontWeight = if (!isPlaceholder) FontWeight.Bold else FontWeight.Medium,
                        color = if (!isPlaceholder) RemitTextDark else RemitMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = RemitMuted
                    )
                }
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            content = menuContent
        )
    }
}

@Composable
internal fun OpIconTextRow(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    onMicClick: (() -> Unit)? = null,
    onCameraClick: (() -> Unit)? = null,
    hasPhoto: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, RemitBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onCameraClick != null) {
                IconButton(
                    onClick = onCameraClick,
                    modifier = Modifier.testTag("${testTag}_photo")
                ) {
                    Icon(
                        Icons.Default.PhotoCamera,
                        contentDescription = "إرفاق صورة",
                        tint = if (hasPhoto) RemitGreen else RemitHeaderBlue
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = RemitMuted,
                        fontSize = 14.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    textStyle = TextStyle(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RemitTextDark,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(RemitHeaderBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }

            if (onMicClick != null) {
                IconButton(onClick = onMicClick) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(RemitHeaderBlue),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = "إدخال صوتي",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}

@Composable
internal fun OpBottomActions(
    onSave: () -> Unit,
    onCancel: () -> Unit,
    saveText: String = "حفظ",
    cancelText: String = "الغاء",
    saveTestTag: String = "op_save_button",
    cancelTestTag: String = "op_cancel_button"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = RemitHeaderBlue),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .widthIn(min = 124.dp)
                .heightIn(min = 48.dp)
                .testTag(saveTestTag)
        ) {
            Text(
                text = saveText,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        OutlinedButton(
            onClick = onCancel,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.4.dp, RemitHeaderBlue),
            modifier = Modifier
                .widthIn(min = 124.dp)
                .heightIn(min = 48.dp)
                .testTag(cancelTestTag)
        ) {
            Text(
                text = cancelText,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RemitHeaderBlue
            )
        }
    }
}

@Composable
internal fun QuickAddCashboxDialog(
    scope: String,
    onCreated: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var newBoxName by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "إضافة صندوق (${if (scope == "south") "جنوب" else "شمال"})",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            OutlinedTextField(
                value = newBoxName,
                onValueChange = { newBoxName = it },
                label = { Text("اسم الصندوق *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = RemitHeaderBlue),
                onClick = {
                    val id = StoreRepository.quickAddCashbox(newBoxName, scope)
                    if (id == null) StoreRepository.showToast("أدخل اسم الصندوق")
                    else {
                        StoreRepository.showToast("تمت إضافة الصندوق")
                        onCreated(id)
                    }
                }
            ) { Text("إضافة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

internal fun openNativeDatePicker(
    context: Context,
    currentIso: String,
    onPicked: (String) -> Unit
) {
    val parts = currentIso.split("-")
    val cal = Calendar.getInstance()
    val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val m = (parts.getOrNull(1)?.toIntOrNull() ?: (cal.get(Calendar.MONTH) + 1)) - 1
    val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
    DatePickerDialog(context, { _, year, month, dayOfMonth ->
        onPicked(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth))
    }, y, m, d).show()
}

@Composable
internal fun rememberVoiceInputLauncher(onResult: (String) -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) onResult(spoken)
        }
    }
    return {
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-YE")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث الآن...")
            }
            launcher.launch(intent)
        }.onFailure {
            StoreRepository.showToast("الإدخال الصوتي غير متوفر على هذا الجهاز")
        }
    }
}

@Composable
internal fun rememberReceiptPhotoPicker(
    context: Context,
    onEncoded: (String) -> Unit
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = encodeUriToCompactDataUrl(context, uri)
            if (encoded != null) {
                onEncoded(encoded)
                StoreRepository.showToast("تم إرفاق الصورة")
            } else {
                StoreRepository.showToast("تعذر قراءة الصورة")
            }
        }
    }
    return {
        launcher.launch(
            androidx.activity.result.PickVisualMediaRequest(
                ActivityResultContracts.PickVisualMedia.ImageOnly
            )
        )
    }
}

internal data class ParsedRemitMessage(
    val amount: String? = null,
    val ref: String? = null,
    val sender: String? = null,
    val receiver: String? = null,
    val company: String? = null
)

internal fun parseRemitMessage(raw: String): ParsedRemitMessage {
    val text = raw.toEnglishDigits()
    val refMatch = Regex("""(?:رقم\s*الحوالة|حوالة\s*رقم|الرقم|رقم)[:\s#-]*([0-9]{4,})""")
        .find(text)?.groupValues?.getOrNull(1)
    val amountMatch = Regex("""(?:المبلغ|بمبلغ|مبلغ)[:\s]*([0-9,]+(?:\.[0-9]+)?)""")
        .find(text)?.groupValues?.getOrNull(1)?.replace(",", "")
        ?: Regex("""\b([0-9]{3,}(?:,[0-9]{3})*(?:\.[0-9]+)?)\b""")
            .findAll(text)
            .map { it.groupValues[1].replace(",", "") }
            .firstOrNull { it != refMatch }
    val senderMatch = Regex("""(?:المرسل|من)[:\s]+([^\n,/،]+)""")
        .find(text)?.groupValues?.getOrNull(1)?.trim()
    val receiverMatch = Regex("""(?:المستلم|إلى|الى)[:\s]+([^\n,/،]+)""")
        .find(text)?.groupValues?.getOrNull(1)?.trim()
    val knownCompanies = listOf(
        "الكريمي", "النجم", "الامتياز", "العمقي", "بن دول", "داديه",
        "الحوشبي", "البسيري", "المسيري", "يمن إكسبرس", "يمن اكسبرس", "العالمي"
    )
    val companyMatch = knownCompanies.firstOrNull { text.contains(it) }
    return ParsedRemitMessage(
        amount = amountMatch,
        ref = refMatch,
        sender = senderMatch,
        receiver = receiverMatch,
        company = companyMatch
    )
}

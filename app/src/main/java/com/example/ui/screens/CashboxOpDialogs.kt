package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.ui.LongPressSheetDialog
import com.example.ui.LpSheetItem

/**
 * Action sheet for choosing which remittance type to launch from a cashbox.
 * All full voucher operations now live in full-screen pages:
 * RemitScreen.kt and CashboxOpScreens.kt.
 */
@Composable
fun HawalaChoiceDialog(
    onSelectKind: (String) -> Unit,
    onDismiss: () -> Unit
) {
    LongPressSheetDialog(
        title = "حوالة",
        items = listOf(
            LpSheetItem("🧾", "تسديد مصروف") { onSelectKind("expense") },
            LpSheetItem("🏠", "تسديد اجارات خرج") { onSelectKind("rentOwner") },
            LpSheetItem("🏭", "تسديد مورد") { onSelectKind("supplier") }
        ),
        onDismiss = onDismiss
    )
}

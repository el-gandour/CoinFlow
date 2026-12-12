package com.example.coinflow

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@Composable
fun AddTransactionScreen(store: Store, initialType: String, onClose: () -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val cur = store.currency
    val wallets = store.wallets()

    // ----- what the user typed / picked -----
    var type by remember { mutableStateOf(initialType) }       // EXPENSE, INCOME or TRANSFER
    var amountText by remember { mutableStateOf("") }
    var categoryKey by remember { mutableStateOf("food") }
    var walletId by remember { mutableStateOf(wallets.first().id) }
    var toWalletId by remember { mutableStateOf(wallets.getOrElse(1) { wallets.first() }.id) }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(Dates.today()) }
    var error by remember { mutableStateOf("") }

    fun pickDate() {
        val c = Calendar.getInstance()
        c.timeInMillis = date
        val dialog = DatePickerDialog(
            context,
            { _, y, m, d ->
                val picked = Calendar.getInstance()
                picked.set(y, m, d)
                date = Dates.startOfDay(picked.timeInMillis)
            },
            c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)
        )
        // only today or earlier days can be picked (no future days)
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    fun save() {
        val amount = cents(amountText)
        if (amount == null) {
            error = "Enter an amount"
            return
        }
        val categoryToSave = when (type) {
            "EXPENSE" -> categoryKey
            "INCOME" -> "income"
            else -> "transfer"
        }
        val result = store.addTransaction(type, amount, walletId, toWalletId, categoryToSave, note, date)
        if (result != null) {
            error = result
            return
        }
        // warn the student when a budget is nearly used up
        if (type == "EXPENSE") {
            val warning = store.budgetWarning(categoryKey)
            if (warning != null) Toast.makeText(context, warning, Toast.LENGTH_LONG).show()
        }
        Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
        onClose()
    }

    val saveText = when (type) {
        "EXPENSE" -> "Save expense"
        "INCOME" -> "Save income"
        else -> "Save transfer"
    }
    val typeColor = when (type) {
        "EXPENSE" -> p.expense
        "INCOME" -> p.income
        else -> p.accent
    }
    val onTypeColor = when (type) {
        "EXPENSE" -> p.onExpense
        "INCOME" -> p.onIncome
        else -> p.onAccent
    }

    Column(Modifier.fillMaxSize().imePadding()) {

        // ----- scrollable form -----
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp)
        ) {
            // title row
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleButton("✕") { onClose() }
                Text(
                    "New transaction",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(44.dp))
            }
            Spacer(Modifier.height(16.dp))

            // Expense | Income | Transfer
            val tabShape = RoundedCornerShape(16.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(tabShape)
                    .background(p.card)
                    .border(1.dp, p.border, tabShape)
                    .padding(4.dp)
            ) {
                for ((key, label) in listOf("EXPENSE" to "Expense", "INCOME" to "Income", "TRANSFER" to "Transfer")) {
                    val selected = type == key
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) typeColor else p.card)
                            .clickable { type = key; error = "" }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (selected) onTypeColor else p.subText,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // big amount
            Spacer(Modifier.height(18.dp))
            Text("Amount", color = p.subText, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(cur, color = p.subText, fontSize = 18.sp, modifier = Modifier.padding(bottom = 12.dp, end = 8.dp))
                BasicTextField(
                    value = amountText,
                    onValueChange = { text ->
                        // only digits and one dot, max 2 decimals
                        if (text.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) {
                            amountText = text
                            error = ""
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(color = p.text, fontSize = 52.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                    cursorBrush = SolidColor(p.accent),
                    modifier = Modifier.width(210.dp),
                    decorationBox = { inner ->
                        Box(contentAlignment = Alignment.Center) {
                            if (amountText.isEmpty()) {
                                Text("0.00", color = p.subText.copy(alpha = 0.5f), fontSize = 52.sp, fontWeight = FontWeight.Bold)
                            }
                            inner()
                        }
                    }
                )
            }
            Box(
                Modifier
                    .padding(top = 2.dp)
                    .width(250.dp)
                    .height(2.dp)
                    .background(p.accent)
                    .align(Alignment.CenterHorizontally)
            )

            // category grid (only for expenses)
            if (type == "EXPENSE") {
                Spacer(Modifier.height(16.dp))
                Text("Category", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                for (rowCats in Categories.chunked(4)) {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (cat in rowCats) {
                            val selected = categoryKey == cat.key
                            val shape = RoundedCornerShape(16.dp)
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(shape)
                                    .background(if (selected) p.accent.copy(alpha = 0.12f) else p.card)
                                    .border(1.dp, if (selected) p.accent else p.border, shape)
                                    .clickable { categoryKey = cat.key }
                                    .padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(cat.emoji, fontSize = 22.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(cat.short, fontSize = 12.sp, color = if (selected) p.text else p.subText, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // wallet(s)
            Spacer(Modifier.height(8.dp))
            Text(if (type == "TRANSFER") "From wallet" else "Wallet", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            WalletPicker(store, wallets, walletId) { walletId = it }

            if (type == "TRANSFER") {
                Spacer(Modifier.height(16.dp))
                Text("To wallet", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                WalletPicker(store, wallets, toWalletId) { toWalletId = it }
            }

            // note + date
            Spacer(Modifier.height(16.dp))
            CardBox(Modifier.fillMaxWidth(), padding = 0.dp) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Note", color = p.subText, fontSize = 15.sp, modifier = Modifier.width(64.dp))
                    BasicTextField(
                        value = note,
                        onValueChange = { note = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 17.sp),
                        cursorBrush = SolidColor(p.accent),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            Box {
                                if (note.isEmpty()) Text("Optional", color = p.subText.copy(alpha = 0.6f), fontSize = 17.sp)
                                inner()
                            }
                        }
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { pickDate() }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Date", color = p.subText, fontSize = 15.sp, modifier = Modifier.width(64.dp))
                    val dateText = if (date == Dates.today()) "Today, " + Dates.fmt(date, "MMM d") else Dates.fmt(date, "EEE, MMM d, yyyy")
                    Text(dateText, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Text("›", color = p.subText, fontSize = 22.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        // ----- save button (always visible at the bottom) -----
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
            if (error.isNotEmpty()) {
                Text(
                    error,
                    color = p.expense,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                )
            }
            PrimaryButton(saveText, color = typeColor, textColor = onTypeColor) { save() }
        }
    }
}

// Row of wallet buttons (name + balance). Scrolls sideways if there are many.
@Composable
fun WalletPicker(store: Store, wallets: List<Wallet>, selectedId: Long, onSelect: (Long) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (w in wallets) {
            val selected = w.id == selectedId
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .width(112.dp)
                    .clip(shape)
                    .background(if (selected) p.accent.copy(alpha = 0.15f) else p.card)
                    .border(1.dp, if (selected) p.accent else p.border, shape)
                    .clickable { onSelect(w.id) }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(w.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1)
                Text(fmtShort(store.balance(w), store.currency), color = p.subText, fontSize = 12.sp, maxLines = 1)
            }
        }
    }
}
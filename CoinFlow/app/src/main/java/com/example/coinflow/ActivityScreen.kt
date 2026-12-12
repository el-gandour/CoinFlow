package com.example.coinflow

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ActivityScreen(store: Store) {
    val p = LocalPalette.current
    val cur = store.currency
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    // ----- screen state -----
    var month by remember { mutableStateOf(Dates.monthStart(System.currentTimeMillis())) }
    var filter by remember { mutableStateOf("All") }
    var showSearch by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hadFocus by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Txn?>(null) }
    var toRestore by remember { mutableStateOf<Txn?>(null) }

    // when the search opens: put the cursor in it and show the keyboard
    LaunchedEffect(showSearch) {
        if (showSearch) {
            hadFocus = false
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }

    val wallets = store.wallets()
    val names = wallets.associate { it.id to it.name }

    // ----- numbers for the month -----
    val income = store.income(month)
    val spent = store.spent(month)
    val net = income - spent

    // ----- list after filter + search -----
    val showingDeleted = filter == "Deleted"
    val q = query.trim().lowercase()
    val source = if (showingDeleted) store.deletedTransactions() else store.txnsInMonth(month)
    val list = source.filter { t ->
        val okFilter = when (filter) {
            "All", "Deleted" -> true
            "Expenses" -> t.type == "EXPENSE"
            "Income" -> t.type == "INCOME"
            "Transfers" -> t.type == "TRANSFER"
            else -> names[t.walletId] == filter || (t.type == "TRANSFER" && names[t.toWalletId] == filter)
        }
        val title = if (t.type == "EXPENSE") categoryOf(t.category).label else t.type
        val okSearch = q.isEmpty() || t.note.lowercase().contains(q) || title.lowercase().contains(q)
        okFilter && okSearch
    }
    val grouped = if (showingDeleted) list.groupBy { Dates.startOfDay(it.deletedAt) } else list.groupBy { it.date }

    Column(
        Modifier
            .fillMaxSize()
            // tapping on an empty part of the screen closes the keyboard
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboard?.hide()
                })
            }
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp)
    ) {

        // title + search icon  (the search box replaces both while searching)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (showSearch) {
                val shape = RoundedCornerShape(22.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(shape)
                        .background(p.card)
                        .border(1.dp, p.border, shape)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🔍", fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = p.text, fontSize = 16.sp),
                        cursorBrush = SolidColor(p.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            focusManager.clearFocus()
                            keyboard?.hide()
                        }),
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester)
                            .onFocusChanged { state ->
                                if (state.isFocused) {
                                    hadFocus = true
                                } else if (hadFocus && query.isEmpty()) {
                                    // keyboard closed and nothing typed: the icon comes back
                                    showSearch = false
                                    hadFocus = false
                                }
                            },
                        decorationBox = { inner ->
                            Box {
                                if (query.isEmpty()) {
                                    Text("Search notes or categories", color = p.subText, fontSize = 16.sp)
                                }
                                inner()
                            }
                        }
                    )
                    Text(
                        "✕",
                        color = p.subText,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .clickable {
                                query = ""
                                showSearch = false
                                focusManager.clearFocus()
                            }
                            .padding(start = 8.dp)
                    )
                }
            } else {
                Text("Activity", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                CircleButton("🔍") { showSearch = true }
            }
        }

        // month summary card
        Spacer(Modifier.height(12.dp))
        CardBox(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹",
                    fontSize = 26.sp,
                    color = p.subText,
                    modifier = Modifier.clickable { month = Dates.addMonths(month, -1) }.padding(horizontal = 12.dp)
                )
                Text(
                    Dates.fmt(month, "MMMM yyyy"),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "›",
                    fontSize = 26.sp,
                    color = p.subText,
                    modifier = Modifier.clickable { month = Dates.addMonths(month, 1) }.padding(horizontal = 12.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth()) {
                SummaryItem("Income", fmtShort(income, cur), p.income, Modifier.weight(1f))
                SummaryItem("Spent", fmtShort(spent, cur), p.expense, Modifier.weight(1f))
                val netText = (if (net >= 0) "+" else "-") + fmtShort(kotlin.math.abs(net), cur)
                SummaryItem("Net", netText, p.text, Modifier.weight(1f))
            }
        }

        // filter chips (the last one before the wallets is the deleted log)
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf("All", "Expenses", "Income", "Transfers", "Deleted") + wallets.map { it.name }
            for (f in filters) {
                ChipButton(f, selected = filter == f) { filter = f }
            }
        }

        // the list
        if (list.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    if (showingDeleted) "Nothing deleted" else "No transactions here",
                    color = p.subText,
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                grouped.forEach { (day, dayList) ->
                    item {
                        Text(
                            (if (showingDeleted) "Deleted " else "") + Dates.fmt(day, "EEEE, MMM d"),
                            color = p.subText,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
                        )
                    }
                    items(dayList, key = { it.id }) { t ->
                        TxnRow(t, names, cur) {
                            if (showingDeleted) toRestore = t else toDelete = t
                        }
                    }
                }
            }
        }
    }

    // ask before deleting (it goes to the Deleted list, nothing is lost)
    val target = toDelete
    if (target != null) {
        AppDialog(
            title = "Delete this transaction?",
            confirmText = "Delete",
            onDismiss = { toDelete = null },
            onConfirm = {
                store.deleteTransaction(target.id)
                toDelete = null
            }
        ) {
            Text("It moves to the Deleted list, where you can restore it.", color = p.subText)
        }
    }

    // restore a deleted transaction
    val restoring = toRestore
    if (restoring != null) {
        AppDialog(
            title = "Restore this transaction?",
            confirmText = "Restore",
            onDismiss = { toRestore = null },
            onConfirm = {
                val result = store.restoreTransaction(restoring.id)
                if (result != null) Toast.makeText(context, result, Toast.LENGTH_LONG).show()
                toRestore = null
            }
        ) {
            Text("It will count in your balances again.", color = p.subText)
        }
    }
}

@Composable
fun SummaryItem(label: String, value: String, color: Color, modifier: Modifier) {
    val p = LocalPalette.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = p.subText, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
    }
}

// One transaction line
@Composable
fun TxnRow(t: Txn, names: Map<Long, String>, cur: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    val walletName = names[t.walletId] ?: ""

    val emoji: String
    val badgeColor: Color
    val title: String
    val subtitle: String
    val amountText: String
    val amountColor: Color

    when (t.type) {
        "EXPENSE" -> {
            val cat = categoryOf(t.category)
            emoji = cat.emoji
            badgeColor = cat.color
            title = cat.label
            subtitle = if (t.note.isEmpty()) walletName else t.note + " · " + walletName
            amountText = "-" + fmtMoney(t.amount, cur)
            amountColor = p.expense
        }
        "INCOME" -> {
            emoji = "↙"
            badgeColor = p.income
            title = if (t.note.isEmpty()) "Income" else t.note
            subtitle = "Income · " + walletName
            amountText = "+" + fmtMoney(t.amount, cur)
            amountColor = p.income
        }
        "SAVING" -> {
            emoji = "🎯"
            badgeColor = p.accent
            title = "Saving goal"
            subtitle = t.note + " · " + walletName
            amountText = "-" + fmtMoney(t.amount, cur)
            amountColor = p.text
        }
        else -> {
            emoji = "⇄"
            badgeColor = p.subText
            title = "Transfer"
            subtitle = walletName + " → " + (names[t.toWalletId] ?: "")
            amountText = fmtMoney(t.amount, cur)
            amountColor = p.text
        }
    }

    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(emoji, badgeColor)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(subtitle, color = p.subText, fontSize = 13.sp, maxLines = 1)
        }
        Text(amountText, color = amountColor, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
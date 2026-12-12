package com.example.coinflow

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.roundToInt

// colors of the 3 big wallet cards (and the bar below them)
val WalletColors = listOf(
    listOf(Color(0xFF2F6BE0), Color(0xFF2450B8)),   // blue
    listOf(Color(0xFF14A8B8), Color(0xFF0B7A8C)),   // teal
    listOf(Color(0xFF6B4FC8), Color(0xFF4A3499)),   // purple
    listOf(Color(0xFFE0762F), Color(0xFFB85524))    // orange (extra wallets)
)

@Composable
fun WalletsScreen(store: Store, onBack: () -> Unit, onTransfer: () -> Unit) {
    val p = LocalPalette.current
    val cur = store.currency
    val wallets = store.wallets()
    val balances = wallets.map { store.balance(it) }
    val total = balances.sum()

    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Wallet?>(null) }
    var walletToDelete by remember { mutableStateOf<Wallet?>(null) }
    val context = LocalContext.current

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        // title row
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleButton("‹") { onBack() }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("Wallets", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text("Total " + fmtMoney(total, cur), color = p.subText, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(16.dp))

        // one big colored card per wallet (tap to set the starting balance)
        wallets.forEachIndexed { index, w ->
            val colors = WalletColors[index % WalletColors.size]
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(colors))
                    .clickable { editing = w }
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(w.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Pill(cur, Color(0x40000000), Color.White, 12.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(fmtMoney(balances[index], cur), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(store.txnCount(w).toString() + " transactions", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
        }

        // Transfer | Add wallet
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton("⇄  Transfer", p.accent, p.blueBg, Modifier.weight(1f)) { onTransfer() }
            ActionButton("+  Add wallet", p.text, p.card, Modifier.weight(1f)) { showAdd = true }
        }

        // where the money is
        Spacer(Modifier.height(16.dp))
        CardBox(Modifier.fillMaxWidth()) {
            Text("Where your money is", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            // wallets with money in them
            val shares = wallets.indices.filter { balances[it] > 0 }
            val sumPositive = shares.sumOf { balances[it] }

            Row(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(50)).background(p.track)) {
                for (i in shares) {
                    val fraction = balances[i].toFloat() / sumPositive
                    Box(
                        Modifier
                            .weight(max(fraction, 0.001f))
                            .height(14.dp)
                            .background(WalletColors[i % WalletColors.size][0])
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            if (shares.isEmpty()) {
                Text("No money in your wallets yet.", color = p.subText, fontSize = 13.sp)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (i in shares) {
                        val pct = (balances[i] * 100f / sumPositive).roundToInt()
                        Text("● " + wallets[i].name + " " + pct + "%", color = p.subText, fontSize = 13.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Tip: tap a wallet to set its starting balance.", color = p.subText, fontSize = 13.sp)
    }

    // ----- dialog: add a wallet -----
    if (showAdd) {
        var newName by remember { mutableStateOf("") }
        var newBalance by remember { mutableStateOf("") }
        AppDialog(
            title = "Add wallet",
            onDismiss = { showAdd = false },
            onConfirm = {
                if (newName.isNotBlank()) {
                    store.addWallet(newName, cents(newBalance) ?: 0L)
                    showAdd = false
                }
            }
        ) {
            AppField(newName, { newName = it }, "Wallet name")
            AppField(newBalance, { newBalance = it }, "Starting balance", number = true)
        }
    }

    // ----- dialog: change the starting balance of a wallet -----
    val w = editing
    if (w != null) {
        var text by remember(w.id) { mutableStateOf(plain(w.initial)) }
        AppDialog(
            title = w.name + " starting balance",
            onDismiss = { editing = null },
            onConfirm = {
                val v = cents(text)
                if (v != null && v >= 0) {
                    store.setStartingBalance(w.id, v)
                    editing = null
                }
            }
        ) {
            Text("Money you already had in this wallet before using the app.", color = p.subText, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
            AppField(text, { text = it }, "Starting balance", number = true)
            Text(
                "Delete wallet",
                color = p.expense,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable {
                        walletToDelete = w
                        editing = null
                    }
            )
        }
    }

    // ----- dialog: really delete the wallet? -----
    val deleting = walletToDelete
    if (deleting != null) {
        AppDialog(
            title = "Delete " + deleting.name + "?",
            confirmText = "Delete",
            onDismiss = { walletToDelete = null },
            onConfirm = {
                val result = store.deleteWallet(deleting.id)
                if (result != null) Toast.makeText(context, result, Toast.LENGTH_LONG).show()
                walletToDelete = null
            }
        ) {
            Text(
                "All " + store.txnCount(deleting) + " transactions of this wallet are deleted with it, including transfers to or from it. This cannot be undone.",
                color = p.subText
            )
        }
    }
}
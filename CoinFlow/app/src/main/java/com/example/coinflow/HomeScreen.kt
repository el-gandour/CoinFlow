package com.example.coinflow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@Composable
fun HomeScreen(
    store: Store,
    onWallets: () -> Unit,
    onAdd: (String) -> Unit,
    onPlan: () -> Unit
) {
    val p = LocalPalette.current
    val cur = store.currency

    // ----- all the numbers on this screen -----
    val month = Dates.monthStart(System.currentTimeMillis())
    val wallets = store.wallets()
    val totalBalance = wallets.sumOf { store.balance(it) }
    val income = store.income(month)
    val spent = store.spent(month)
    val daysLeft = Dates.daysLeftInMonth()
    // money left divided by the days left (rounded down to whole pounds)
    val perDay = store.dailyAmount(month)
    val budgets = store.budgets()
    val spentByCat = store.spentByCategory(month)

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = if (hour < 12) "Good morning" else if (hour < 18) "Good afternoon" else "Good evening"

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        // greeting + profile picture
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, color = p.subText, fontSize = 15.sp)
                Text(store.name, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            Avatar(store, 46.dp)
        }
        Spacer(Modifier.height(14.dp))

        // big balance card
        HeroCard {
            Row(Modifier.fillMaxWidth()) {
                Text("Total balance", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(Dates.fmt(month, "MMMM yyyy"), color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
            }
            Spacer(Modifier.height(6.dp))
            Text(fmtMoney(totalBalance, cur), color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "↙  Income " + fmtNum(income),
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0x33000000), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
                Text(
                    "↗  Spent " + fmtNum(spent),
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0x33000000), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        // wallets (first two)
        SectionHeader("Wallets", "See all", onWallets)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (w in wallets.take(2)) {
                CardBox(Modifier.weight(1f), onClick = onWallets) {
                    Text(w.name, color = p.subText, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(fmtShort(store.balance(w), cur), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // quick buttons
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton("↗  Expense", p.expense, p.expenseBg, Modifier.weight(1f)) { onAdd("EXPENSE") }
            ActionButton("↙  Income", p.income, p.incomeBg, Modifier.weight(1f)) { onAdd("INCOME") }
        }

        // daily spending guide
        CardBox(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("You can spend", color = p.subText, fontSize = 14.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(fmtShort(perDay, cur) + " a day", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Pill("$daysLeft days left", p.warn.copy(alpha = 0.18f), p.warn)
            }
        }

        // spending this month (3 biggest budgets)
        SectionHeader("Spending this month", "See all", onPlan)
        val shown = Categories
            .filter { (budgets[it.key] ?: 0L) > 0L }
            .sortedByDescending { spentByCat[it.key] ?: 0L }
            .take(3)
        if (shown.isEmpty()) {
            Text("No budgets yet. Set them in the Plan tab.", color = p.subText, fontSize = 14.sp)
        }
        for (cat in shown) {
            BudgetRow(cat, spentByCat[cat.key] ?: 0L, budgets[cat.key] ?: 0L, cur, showLeft = false)
        }
    }
}
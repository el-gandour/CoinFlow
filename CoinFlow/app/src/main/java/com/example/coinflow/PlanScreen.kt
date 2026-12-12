package com.example.coinflow

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlanScreen(store: Store) {
    val p = LocalPalette.current
    val cur = store.currency

    val month = Dates.monthStart(System.currentTimeMillis())
    val daysLeft = Dates.daysLeftInMonth()
    val budgets = store.budgets()
    val spentByCat = store.spentByCategory(month)
    val goals = store.goals()

    val budgetTotal = store.monthlyBudget()
    val left = store.leftToSpend(month)
    val perDay = store.dailyAmount(month)
    val leftFraction = if (budgetTotal > 0) left.toFloat() / budgetTotal else 0f

    var showEditBudgets by remember { mutableStateOf(false) }
    var showNewGoal by remember { mutableStateOf(false) }
    var addMoneyTo by remember { mutableStateOf<Goal?>(null) }
    var goalToDelete by remember { mutableStateOf<Goal?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        // title + new goal button
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Plan", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text(
                    Dates.fmt(month, "MMMM yyyy") + " · $daysLeft days left",
                    color = p.subText,
                    fontSize = 14.sp
                )
            }
            CircleButton("+") { showNewGoal = true }
        }
        Spacer(Modifier.height(14.dp))

        // left to spend
        HeroCard {
            Row(Modifier.fillMaxWidth()) {
                Text("Left to spend", color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("of " + fmtShort(budgetTotal, cur) + " budget", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(fmtShort(left, cur), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            ProgressBar(leftFraction, Color.White, height = 8.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                "About " + fmtShort(perDay, cur) + " a day for the next $daysLeft days",
                color = Color.White,
                fontSize = 14.sp
            )
        }

        // budgets
        SectionHeader("Budgets", "Edit") { showEditBudgets = true }
        val budgeted = Categories.filter { (budgets[it.key] ?: 0L) > 0L }
        if (budgeted.isEmpty()) {
            Text("No budgets yet. Tap Edit to set one.", color = p.subText, fontSize = 14.sp)
        }
        val overBudget = budgeted.filter {
            it.key !in store.fixedKeys && (spentByCat[it.key] ?: 0L) > (budgets[it.key] ?: 0L)
        }
        if (overBudget.isNotEmpty()) {
            val names = overBudget.joinToString(", ") { it.label }
            Text(
                "Over budget: $names. The extra money comes out of your total left to spend.",
                color = p.expense,
                fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        for (cat in budgeted.filter { it.key !in store.fixedKeys }) {
            BudgetRow(cat, spentByCat[cat.key] ?: 0L, budgets[cat.key] ?: 0L, cur, showLeft = true)
        }

        // fixed bills (rent, internet ...)
        val bills = Categories.filter { it.key in store.fixedKeys }
        if (bills.isNotEmpty()) {
            SectionHeader("Fixed bills")
            for (cat in bills) {
                val billLimit = budgets[cat.key] ?: 0L
                val billSpent = spentByCat[cat.key] ?: 0L
                if (billLimit > 0L) {
                    BudgetRow(cat, billSpent, billLimit, cur, showLeft = true)
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconBadge(cat.emoji, cat.color)
                        Spacer(Modifier.width(14.dp))
                        Text(cat.label, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Text(fmtShort(billSpent, cur) + " paid", color = p.subText, fontSize = 14.sp)
                    }
                }
            }
        }

        // saving goals
        SectionHeader("Saving goal")
        if (goals.isEmpty()) {
            Text("No goal yet. Tap + to create one.", color = p.subText, fontSize = 14.sp)
        }
        for (g in goals) {
            val fraction = if (g.target > 0) g.saved.toFloat() / g.target else 0f
            val percent = (fraction * 100).toInt().coerceAtMost(100)
            val remaining = (g.target - g.saved).coerceAtLeast(0L)
            val perMonth = remaining / 12
            val finishDate = Dates.fmt(Dates.addMonths(System.currentTimeMillis(), 12), "MMM yyyy")

            CardBox(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge("🎯", p.accent, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(g.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (remaining == 0L) "Goal reached!" else "Save " + fmtShort(perMonth, cur) + " a month to reach it by " + finishDate,
                            color = p.subText,
                            fontSize = 13.sp
                        )
                    }
                    Text("$percent%", color = p.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
                ProgressBar(fraction, p.accent, height = 8.dp)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        fmtShort(g.saved, cur) + " of " + fmtNum(g.target),
                        color = p.subText,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (remaining > 0L) {
                        ActionButton("Add money", p.accent, p.blueBg, Modifier.width(140.dp)) { addMoneyTo = g }
                    }
                }
                Text(
                    "Delete goal",
                    color = p.expense,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp).clickable { goalToDelete = g }
                )
            }
        }
    }

    // ----- dialog: delete a goal -----
    val deleting = goalToDelete
    if (deleting != null) {
        AppDialog(
            title = "Delete this goal?",
            confirmText = "Delete",
            onDismiss = { goalToDelete = null },
            onConfirm = {
                store.deleteGoal(deleting.id)
                goalToDelete = null
            }
        ) {
            Text(deleting.name + " will be removed. The money you put into it goes back to your wallets.", color = p.subText)
        }
    }

    // ----- dialog: edit budgets -----
    if (showEditBudgets) {
        val texts = remember {
            mutableStateMapOf<String, String>().apply {
                for (cat in Categories) put(cat.key, plain(budgets[cat.key] ?: 0L))
            }
        }
        val fixedMap = remember {
            mutableStateMapOf<String, Boolean>().apply {
                for (cat in Categories) put(cat.key, cat.key in store.fixedKeys)
            }
        }
        AppDialog(
            title = "Monthly budgets",
            onDismiss = { showEditBudgets = false },
            onConfirm = {
                for (cat in Categories) {
                    store.setBudget(cat.key, cents(texts[cat.key] ?: "") ?: 0L)
                }
                store.updateFixed(Categories.filter { fixedMap[it.key] == true }.map { it.key }.toSet())
                showEditBudgets = false
            }
        ) {
            Column(Modifier.height(420.dp).verticalScroll(rememberScrollState())) {
                Text("Use 0 to remove a budget.", color = p.subText, fontSize = 13.sp)
                for (cat in Categories) {
                    AppField(texts[cat.key] ?: "", { texts[cat.key] = it }, cat.emoji + "  " + cat.label, number = true)
                    Text(
                        (if (fixedMap[cat.key] == true) "☑" else "☐") + "  Fixed bill (not in daily amount)",
                        color = p.subText,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { fixedMap[cat.key] = fixedMap[cat.key] != true }
                            .padding(bottom = 8.dp)
                    )
                }
            }
        }
    }

    // ----- dialog: new goal -----
    if (showNewGoal) {
        var goalName by remember { mutableStateOf("") }
        var goalTarget by remember { mutableStateOf("") }
        AppDialog(
            title = "New saving goal",
            onDismiss = { showNewGoal = false },
            onConfirm = {
                val target = cents(goalTarget)
                if (goalName.isNotBlank() && target != null && target > 0) {
                    store.addGoal(goalName, target)
                    showNewGoal = false
                }
            }
        ) {
            AppField(goalName, { goalName = it }, "Goal name (e.g. New laptop)")
            AppField(goalTarget, { goalTarget = it }, "Target amount", number = true)
        }
    }

    // ----- dialog: add money to a goal (choose the wallet) -----
    val g = addMoneyTo
    if (g != null) {
        var amountText by remember(g.id) { mutableStateOf("") }
        var fromWallet by remember(g.id) { mutableStateOf(store.wallets().first().id) }
        var addError by remember(g.id) { mutableStateOf("") }
        AppDialog(
            title = "Add money to " + g.name,
            confirmText = "Add",
            onDismiss = { addMoneyTo = null },
            onConfirm = {
                val amount = cents(amountText)
                if (amount == null) {
                    addError = "Enter an amount"
                } else {
                    val result = store.addToGoal(g.id, fromWallet, amount)
                    if (result != null) addError = result else addMoneyTo = null
                }
            }
        ) {
            Text(
                "Still needed: " + fmtShort((g.target - g.saved).coerceAtLeast(0L), cur),
                color = p.subText,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(10.dp))
            Text("Take the money from", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            WalletPicker(store, store.wallets(), fromWallet) { fromWallet = it; addError = "" }
            Spacer(Modifier.height(8.dp))
            AppField(amountText, { amountText = it; addError = "" }, "Amount", number = true)
            if (addError.isNotEmpty()) {
                Text(addError, color = p.expense, fontSize = 13.sp)
            }
        }
    }
}
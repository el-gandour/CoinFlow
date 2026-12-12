package com.example.coinflow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.CircleShape
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ReportsScreen(store: Store) {
    val p = LocalPalette.current
    val cur = store.currency

    val thisMonth = Dates.monthStart(System.currentTimeMillis())
    var month by remember { mutableStateOf(thisMonth) }
    var showCalendar by remember { mutableStateOf(false) }
    // the day chosen (from the calendar or from a bar). null = show the whole month
    var pickedDay by remember { mutableStateOf<Long?>(null) }

    // ----- last 7 days -----
    val days = store.last7Days()
    val weekTotal = days.sumOf { it.second }
    val maxDay = max(days.maxOf { it.second }, 1L)
    val selectedDate = pickedDay ?: 0L
    // position of the picked day inside the 7 bars (null if it is older than 7 days)
    val selectedIndex: Int? = pickedDay?.let { d -> (0..6).firstOrNull { Dates.daysAgo(6 - it) == d } }

    // ----- the month (used for the insight) -----
    val monthByCat = store.spentByCategory(month)
    val monthTotal = monthByCat.values.sum()
    val monthItems = Categories
        .filter { (monthByCat[it.key] ?: 0L) > 0L }
        .sortedByDescending { monthByCat[it.key] ?: 0L }

    // ----- what the donut and the list show: the selected day, or the whole month -----
    val byCat = if (pickedDay != null) store.spentByCategoryOnDay(selectedDate) else monthByCat
    val total = byCat.values.sum()
    val items = Categories
        .filter { (byCat[it.key] ?: 0L) > 0L }
        .sortedByDescending { byCat[it.key] ?: 0L }

    Column(
        Modifier
            .fillMaxSize()
            // tapping anywhere else shows the whole month again
            .pointerInput(Unit) { detectTapGestures(onTap = { pickedDay = null }) }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 16.dp)
    ) {
        // title + month picker (arrows, or tap the month for a long list)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Reports", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(
                "‹",
                fontSize = 26.sp,
                color = p.subText,
                modifier = Modifier
                    .clickable { month = Dates.addMonths(month, -1); pickedDay = null }
                    .padding(horizontal = 8.dp)
            )
            val shape = RoundedCornerShape(50)
            Text(
                (if (pickedDay != null) Dates.fmt(selectedDate, "d MMM yyyy") else Dates.fmt(month, "MMM yyyy")) + " ▾",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(shape)
                    .background(p.card)
                    .border(1.dp, p.border, shape)
                    .clickable { showCalendar = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            )
            val canGoForward = month < thisMonth
            Text(
                "›",
                fontSize = 26.sp,
                color = if (canGoForward) p.subText else p.subText.copy(alpha = 0.3f),
                modifier = Modifier
                    .clickable {
                        if (canGoForward) {
                            month = Dates.addMonths(month, 1)
                            pickedDay = null
                        }
                    }
                    .padding(horizontal = 8.dp)
            )
        }
        Spacer(Modifier.height(14.dp))

        // donut chart + list
        CardBox(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
                    val trackColor = p.track
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 28.dp.toPx()
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        val topLeft = Offset(stroke / 2, stroke / 2)
                        if (total <= 0L) {
                            drawArc(
                                color = trackColor, startAngle = 0f, sweepAngle = 360f, useCenter = false,
                                topLeft = topLeft, size = arcSize, style = Stroke(width = stroke)
                            )
                        } else {
                            var start = -90f
                            for (cat in items) {
                                val sweep = (byCat[cat.key] ?: 0L).toFloat() / total * 360f
                                drawArc(
                                    color = cat.color, startAngle = start, sweepAngle = max(sweep - 2f, 0.5f), useCenter = false,
                                    topLeft = topLeft, size = arcSize, style = Stroke(width = stroke)
                                )
                                start += sweep
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (pickedDay != null) Dates.fmt(selectedDate, "EEE, MMM d") else "Spent",
                            color = p.subText,
                            fontSize = 14.sp
                        )
                        Text(fmtShort(total, cur), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            if (items.isEmpty()) {
                Text(
                    if (pickedDay != null) "No spending on this day." else "No spending in this month.",
                    color = p.subText,
                    fontSize = 14.sp
                )
            }
            for (cat in items) {
                val amount = byCat[cat.key] ?: 0L
                val percent = (amount * 100f / total).roundToInt()
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(cat.color))
                    Spacer(Modifier.width(12.dp))
                    Text(cat.label, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    Text("$percent%", color = p.subText, fontSize = 14.sp, modifier = Modifier.width(48.dp), textAlign = TextAlign.End)
                    Text(
                        fmtShort(amount, cur),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier.width(100.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        }

        // last 7 days (tap a bar to see that day)
        Spacer(Modifier.height(14.dp))
        CardBox(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Last 7 days", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    if (selectedIndex != null) {
                        Dates.fmt(selectedDate, "EEE, MMM d") + ": " + fmtShort(days[selectedIndex].second, cur)
                    } else {
                        fmtShort(weekTotal, cur) + " total"
                    },
                    color = if (selectedIndex != null) p.accent else p.subText,
                    fontSize = 14.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().height(160.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEachIndexed { index, day ->
                    val barHeight = max(100f * day.second / maxDay, 6f)
                    val highlighted = if (pickedDay != null) index == selectedIndex else index == days.size - 1
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                val d = Dates.daysAgo(6 - index)
                                if (pickedDay == d) pickedDay = null else { pickedDay = d; month = Dates.monthStart(d) }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        if (selectedIndex == index) {
                            Text(fmtNum(day.second), color = p.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            Spacer(Modifier.height(4.dp))
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(barHeight.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (highlighted) p.accent else p.bar)
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(day.first, color = p.subText, fontSize = 12.sp)
                    }
                }
            }
        }

        // simple insight (always about the whole month)
        Spacer(Modifier.height(14.dp))
        val whenText = if (month == thisMonth) "this month" else "in " + Dates.fmt(month, "MMMM yyyy")
        val insight = if (monthItems.isEmpty()) {
            "Add some expenses to see spending insights."
        } else {
            val top = monthItems.first()
            val percent = ((monthByCat[top.key] ?: 0L) * 100f / monthTotal).roundToInt()
            top.label + " is your biggest cost " + whenText + ": " + percent + "% of everything you spent."
        }
        CardBox(Modifier.fillMaxWidth(), background = p.warn.copy(alpha = 0.10f), borderColor = p.warn.copy(alpha = 0.5f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💡", fontSize = 20.sp)
                Spacer(Modifier.width(12.dp))
                Text(insight, fontSize = 15.sp, modifier = Modifier.weight(1f))
            }
        }
    }

    if (showCalendar) {
        CalendarDialog(
            store = store,
            startMonth = month,
            onPickDay = { day -> pickedDay = day; month = Dates.monthStart(day); showCalendar = false },
            onPickMonth = { m -> pickedDay = null; month = m; showCalendar = false },
            onDismiss = { showCalendar = false }
        )
    }
}

// A small calendar: jump years / months with the arrows, tap a day to see it.
@Composable
fun CalendarDialog(
    store: Store,
    startMonth: Long,
    onPickDay: (Long) -> Unit,
    onPickMonth: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalPalette.current
    val today = Dates.today()
    val thisMonth = Dates.monthStart(today)
    var shown by remember { mutableStateOf(startMonth) }

    // days that have an expense get a small dot
    val spendDays = remember(shown, store.allTransactions().size) {
        store.allTransactions().filter { it.type == "EXPENSE" }.map { it.date }.toSet()
    }

    // layout of the month (weeks start on Saturday)
    val cal = Calendar.getInstance()
    cal.timeInMillis = shown
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val offset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SATURDAY + 7) % 7

    fun dayMs(d: Int): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = shown
        c.set(Calendar.DAY_OF_MONTH, d)
        return Dates.startOfDay(c.timeInMillis)
    }

    val canForwardMonth = shown < thisMonth
    val canForwardYear = Dates.addMonths(shown, 12) <= thisMonth

    Dialog(onDismissRequest = onDismiss) {
        CardBox(Modifier.fillMaxWidth()) {
            // « ‹ November 2026 › »
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("«", fontSize = 24.sp, color = p.subText, modifier = Modifier.clickable { shown = Dates.addMonths(shown, -12) }.padding(horizontal = 8.dp))
                Text("‹", fontSize = 26.sp, color = p.subText, modifier = Modifier.clickable { shown = Dates.addMonths(shown, -1) }.padding(horizontal = 8.dp))
                Text(
                    Dates.fmt(shown, "MMMM yyyy"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "›", fontSize = 26.sp,
                    color = if (canForwardMonth) p.subText else p.subText.copy(alpha = 0.3f),
                    modifier = Modifier.clickable { if (canForwardMonth) shown = Dates.addMonths(shown, 1) }.padding(horizontal = 8.dp)
                )
                Text(
                    "»", fontSize = 24.sp,
                    color = if (canForwardYear) p.subText else p.subText.copy(alpha = 0.3f),
                    modifier = Modifier.clickable { if (canForwardYear) shown = Dates.addMonths(shown, 12) }.padding(horizontal = 8.dp)
                )
            }
            Spacer(Modifier.height(12.dp))

            // week day names
            Row(Modifier.fillMaxWidth()) {
                for (name in listOf("Sa", "Su", "Mo", "Tu", "We", "Th", "Fr")) {
                    Text(name, color = p.subText, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(6.dp))

            // the days
            val rows = (offset + daysInMonth + 6) / 7
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val d = r * 7 + c - offset + 1
                        Box(Modifier.weight(1f).height(42.dp), contentAlignment = Alignment.Center) {
                            if (d in 1..daysInMonth) {
                                val ms = dayMs(d)
                                val future = ms > today
                                val isToday = ms == today
                                Box(
                                    Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) p.accent else androidx.compose.ui.graphics.Color.Transparent)
                                        .clickable(enabled = !future) { onPickDay(ms) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            d.toString(),
                                            fontSize = 15.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isToday -> p.onAccent
                                                future -> p.subText.copy(alpha = 0.35f)
                                                else -> p.text
                                            }
                                        )
                                        if (ms in spendDays) {
                                            Box(
                                                Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isToday) p.onAccent else p.expense)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("● days with spending", color = p.subText, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionButton("Whole month", p.accent, p.incomeBg, Modifier.weight(1f)) { onPickMonth(shown) }
                ActionButton("Close", p.text, p.card, Modifier.weight(1f)) { onDismiss() }
            }
        }
    }
}
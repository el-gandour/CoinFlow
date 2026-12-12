package com.example.coinflow

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Gradient background behind every screen
@Composable
fun AppBackground(content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind {
                // flat base color
                drawRect(p.base)
                // purple glow, top-left corner
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(p.glowTopLeft, p.glowTopLeft.copy(alpha = 0f)),
                        Offset(0f, 0f),
                        size.width * 0.95f
                    )
                )
                // blue glow, top-right corner
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(p.glowTopRight, p.glowTopRight.copy(alpha = 0f)),
                        Offset(size.width, size.height * 0.12f),
                        size.width * 0.85f
                    )
                )
                // indigo glow, bottom
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(p.glowBottom, p.glowBottom.copy(alpha = 0f)),
                        Offset(size.width / 2f, size.height),
                        size.width * 0.65f
                    )
                )
            }
    ) {
        content()
    }
}

// Rounded card (the dark/white boxes in the design)
@Composable
fun CardBox(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    background: Color? = null,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    var m = modifier
        .clip(shape)
        .background(background ?: p.card)
        .border(1.dp, borderColor ?: p.border, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Column(m.padding(padding), content = content)
}

// The big blue/purple card (Total balance, Left to spend)
@Composable
fun HeroCard(content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(p.hero))
            .padding(18.dp),
        content = content
    )
}

// Round button with a symbol inside: back, close, plus, search
@Composable
fun CircleButton(text: String, filled: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (filled) p.accent else p.card)
            .border(1.dp, p.border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = if (filled) p.onAccent else p.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// Big full-width button (Save expense ...)
@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
    textColor: Color? = null,
    onClick: () -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(color ?: p.accent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = textColor ?: p.onAccent, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

// Outlined button (Expense / Income / Transfer / Add wallet)
@Composable
fun ActionButton(text: String, color: Color, bg: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(54.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, color, shape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

// Small rounded label ("6 days left", "EGP 450")
@Composable
fun Pill(text: String, bg: Color, color: Color, fontSize: TextUnit = 13.sp) {
    Text(
        text,
        color = color,
        fontSize = fontSize,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

// Filter chip (All, Expenses, Income ...)
@Composable
fun ChipButton(text: String, selected: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(if (selected) p.accent.copy(alpha = 0.15f) else p.card)
            .border(1.dp, if (selected) p.accent else p.border, shape)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp)
    ) {
        Text(
            text,
            color = if (selected) p.accent else p.subText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// Section title with an optional blue link on the right ("See all")
@Composable
fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(action, color = p.accent, fontSize = 15.sp, modifier = Modifier.clickable { onAction() })
        }
    }
}

// Colored progress bar
@Composable
fun ProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val p = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(p.track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(color)
        )
    }
}

// Square icon with an emoji inside
@Composable
fun IconBadge(emoji: String, color: Color, size: Dp = 44.dp) {
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Text(emoji, fontSize = 20.sp)
    }
}

// One budget line: icon, name, amount text, progress bar.
// showLeft = false -> "EGP 720 of 900"   (Home)
// showLeft = true  -> "EGP 180 left"     (Plan, turns yellow when > 80% used)
@Composable
fun BudgetRow(cat: Category, spent: Long, limit: Long, cur: String, showLeft: Boolean) {
    val p = LocalPalette.current
    val fraction = if (limit > 0) spent.toFloat() / limit else 0f
    val left = limit - spent
    val warn = fraction > 0.8f

    val rightText = when {
        !showLeft -> fmtShort(spent, cur) + " of " + fmtNum(limit)
        left >= 0 -> fmtShort(left, cur) + " left"
        else -> "Over by " + fmtShort(-left, cur)
    }
    val rightColor = when {
        left < 0 -> p.expense
        showLeft && warn -> p.warn
        else -> p.subText
    }

    Row(
        Modifier.fillMaxWidth().padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(cat.emoji, cat.color)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(cat.label, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(
                    rightText,
                    color = rightColor,
                    fontSize = 14.sp,
                    fontWeight = if (showLeft && warn) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            Spacer(Modifier.height(8.dp))
            ProgressBar(fraction, cat.color)
        }
    }
}

// Profile picture, or a circle with the first letter of the name
@Composable
fun Avatar(store: Store, size: Dp) {
    val p = LocalPalette.current
    val photo = store.photo
    if (photo != null) {
        Image(
            bitmap = photo,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size).clip(CircleShape)
        )
    } else {
        Box(
            Modifier.size(size).clip(CircleShape).background(Brush.linearGradient(p.hero)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                store.name.take(1).uppercase().ifEmpty { "S" },
                color = Color.White,
                fontSize = (size.value * 0.4f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Pop-up window with Save / Cancel
@Composable
fun AppDialog(
    title: String,
    confirmText: String = "Save",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        titleContentColor = p.text,
        textContentColor = p.text,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Column(content = content) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = p.accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = p.subText) }
        }
    )
}

// Text box used inside dialogs
@Composable
fun AppField(value: String, onChange: (String) -> Unit, label: String, number: Boolean = false) {
    val p = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Decimal else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = p.text,
            unfocusedTextColor = p.text,
            focusedBorderColor = p.accent,
            unfocusedBorderColor = p.border,
            cursorColor = p.accent,
            focusedLabelColor = p.accent,
            unfocusedLabelColor = p.subText
        ),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    )
}

// Gap between small items in a Row
fun gap(dp: Int) = Arrangement.spacedBy(dp.dp)
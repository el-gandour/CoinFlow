package com.example.coinflow

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// =====================================================================
// 1) Categories (fixed list, like the design)
// =====================================================================
class Category(
    val key: String,
    val label: String,
    val short: String,
    val emoji: String,
    val color: Color
)

val Categories = listOf(
    Category("food", "Food", "Food", "🍴", Color(0xFFFFD54F)),
    Category("transport", "Transport", "Transport", "🚌", Color(0xFFFF9F5A)),
    Category("books", "Books & supplies", "Books", "📘", Color(0xFFB39DFF)),
    Category("phone", "Phone & internet", "Phone", "📱", Color(0xFF4DD0C0)),
    Category("fun", "Fun", "Fun", "🎬", Color(0xFFFF8FB1)),
    Category("dorm", "Dorm", "Dorm", "🏠", Color(0xFF7C9CFF)),
    Category("health", "Health", "Health", "❤️", Color(0xFFFF6B6B)),
    Category("other", "Other", "Other", "⋯", Color(0xFF9AA5B8))
)

fun categoryOf(key: String): Category =
    Categories.firstOrNull { it.key == key } ?: Categories.last()

// =====================================================================
// 2) Small data classes
//    Money is always stored as a whole number of piastres/cents
//    (EGP 45.50 is stored as 4550) so there are no rounding errors.
// =====================================================================
class Wallet(val id: Long, val name: String, val initial: Long)

// type is "EXPENSE", "INCOME" or "TRANSFER"
class Txn(
    val id: Long,
    val type: String,
    val amount: Long,
    val walletId: Long,
    val toWalletId: Long,   // only used by transfers
    val category: String,
    val note: String,
    val date: Long,         // start of the day, in milliseconds
    val deletedAt: Long = 0L  // only used by the deleted log
)

class Goal(val id: Long, val name: String, val target: Long, val saved: Long)

// =====================================================================
// 3) Helpers for dates and money
// =====================================================================
object Dates {
    fun startOfDay(ms: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        c.set(Calendar.HOUR_OF_DAY, 0)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    fun today(): Long = startOfDay(System.currentTimeMillis())

    // start of the day, n days ago (0 = today)
    fun daysAgo(n: Int): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -n)
        return startOfDay(c.timeInMillis)
    }

    fun monthStart(ms: Long): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        c.set(Calendar.DAY_OF_MONTH, 1)
        return startOfDay(c.timeInMillis)
    }

    fun addMonths(ms: Long, n: Int): Long {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        c.add(Calendar.MONTH, n)
        return c.timeInMillis
    }

    // days left in this month, counting today
    fun daysLeftInMonth(): Int {
        val c = Calendar.getInstance()
        return c.getActualMaximum(Calendar.DAY_OF_MONTH) - c.get(Calendar.DAY_OF_MONTH) + 1
    }

    fun fmt(ms: Long, pattern: String): String =
        SimpleDateFormat(pattern, Locale.ENGLISH).format(Date(ms))
}

// "45.5" -> 4550.  Returns null if the text is not a number.
fun cents(text: String): Long? {
    val v = text.replace(",", "").trim().toBigDecimalOrNull() ?: return null
    return v.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP).toLong()
}

// 4550 -> "EGP 45.50"
fun fmtMoney(c: Long, cur: String): String =
    cur + " " + String.format(Locale.US, "%,.2f", c / 100.0)

// 62000 -> "620" ,  4550 -> "45.50"
fun fmtNum(c: Long): String =
    if (c % 100L == 0L) String.format(Locale.US, "%,d", c / 100) else String.format(Locale.US, "%,.2f", c / 100.0)

// 62000 -> "EGP 620" ,  4550 -> "EGP 45.50"
fun fmtShort(c: Long, cur: String): String = cur + " " + fmtNum(c)

// text for a text field: 90000 -> "900"
fun plain(c: Long): String =
    if (c % 100L == 0L) (c / 100).toString() else String.format(Locale.US, "%.2f", c / 100.0)

// =====================================================================
// 4) The database (built into Android, no extra library needed)
// =====================================================================
class DbHelper(context: Context) : SQLiteOpenHelper(context, "coinflow.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE wallets (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, initial INTEGER NOT NULL)")
        db.execSQL(
            "CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT, type TEXT NOT NULL, " +
                    "amount INTEGER NOT NULL, wallet_id INTEGER NOT NULL, to_wallet_id INTEGER NOT NULL, " +
                    "category TEXT NOT NULL, note TEXT NOT NULL, date INTEGER NOT NULL, " +
                    "deleted INTEGER NOT NULL DEFAULT 0, deleted_at INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL("CREATE TABLE budgets (category TEXT PRIMARY KEY, monthly_limit INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE goals (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, target INTEGER NOT NULL, saved INTEGER NOT NULL)")

        // first launch: the 3 wallets, starting budgets and one goal
        for (n in listOf("Cash", "Bank card", "Savings")) {
            db.execSQL("INSERT INTO wallets (name, initial) VALUES ('$n', 0)")
        }
        db.execSQL("INSERT INTO budgets VALUES ('food', 90000)")
        db.execSQL("INSERT INTO budgets VALUES ('transport', 50000)")
        db.execSQL("INSERT INTO budgets VALUES ('books', 40000)")
        db.execSQL("INSERT INTO budgets VALUES ('phone', 20000)")
        db.execSQL("INSERT INTO budgets VALUES ('fun', 30000)")
        db.execSQL("INSERT INTO goals (name, target, saved) VALUES ('New laptop', 600000, 0)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // version 2 added the deleted log
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN deleted INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE transactions ADD COLUMN deleted_at INTEGER NOT NULL DEFAULT 0")
        }
    }
}

// =====================================================================
// 5) Store = everything the screens need (data + calculations + settings)
//    Whenever data changes we add 1 to "tick", so every screen that
//    read data redraws itself automatically.
// =====================================================================
class Store(private val context: Context) {

    private val db = DbHelper(context).writableDatabase
    private val prefs = context.getSharedPreferences("coinflow", Context.MODE_PRIVATE)

    private var tick by mutableStateOf(0)
    private fun observe() {
        if (tick < 0) return   // just reads "tick" so screens redraw when it changes
    }

    // ---------- settings (saved in SharedPreferences) ----------
    var darkMode by mutableStateOf(prefs.getBoolean("dark", true))
        private set
    var name by mutableStateOf(prefs.getString("name", "Student") ?: "Student")
        private set
    var currency by mutableStateOf(prefs.getString("currency", "EGP") ?: "EGP")
        private set
    var allowance by mutableStateOf(prefs.getLong("allowance", 400000L))
        private set
    var reminderOn by mutableStateOf(prefs.getBoolean("reminder", false))
        private set
    // time of the daily reminder (default 9:00 PM)
    var reminderHour by mutableStateOf(prefs.getInt("reminder_hour", 21))
        private set
    var reminderMinute by mutableStateOf(prefs.getInt("reminder_minute", 0))
        private set
    // categories that are fixed monthly bills (rent, internet ...): never counted in the daily amount
    var fixedKeys by mutableStateOf((prefs.getStringSet("fixed", null) ?: setOf("dorm", "phone")).toSet())
        private set
    var photo by mutableStateOf<ImageBitmap?>(null)
        private set

    init {
        val file = File(context.filesDir, "profile.jpg")
        if (file.exists()) photo = BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }

    fun updateDarkMode(v: Boolean) { darkMode = v; prefs.edit().putBoolean("dark", v).apply() }
    fun updateName(v: String) { name = v; prefs.edit().putString("name", v).apply() }
    fun updateCurrency(v: String) { currency = v; prefs.edit().putString("currency", v).apply() }
    fun updateAllowance(v: Long) { allowance = v; prefs.edit().putLong("allowance", v).apply() }
    fun updateReminder(v: Boolean) { reminderOn = v; prefs.edit().putBoolean("reminder", v).apply() }
    fun updateReminderTime(h: Int, m: Int) {
        reminderHour = h
        reminderMinute = m
        prefs.edit().putInt("reminder_hour", h).putInt("reminder_minute", m).apply()
    }
    fun updateFixed(keys: Set<String>) { fixedKeys = keys; prefs.edit().putStringSet("fixed", keys).apply() }

    fun savePhoto(uri: Uri) {
        val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return
        val scale = 512f / maxOf(bmp.width, bmp.height)
        val small = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else bmp
        File(context.filesDir, "profile.jpg").outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        photo = small.asImageBitmap()
    }

    // ---------- reading from the database ----------
    fun wallets(): List<Wallet> {
        observe()
        val list = mutableListOf<Wallet>()
        db.rawQuery("SELECT id, name, initial FROM wallets ORDER BY id", null).use { c ->
            while (c.moveToNext()) list.add(Wallet(c.getLong(0), c.getString(1), c.getLong(2)))
        }
        return list
    }

    // newest first
    fun allTransactions(): List<Txn> {
        observe()
        val list = mutableListOf<Txn>()
        db.rawQuery(
            "SELECT id, type, amount, wallet_id, to_wallet_id, category, note, date FROM transactions WHERE deleted = 0 ORDER BY date DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(Txn(c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3), c.getLong(4), c.getString(5), c.getString(6), c.getLong(7)))
            }
        }
        return list
    }

    // the deleted log (newest deletion first)
    fun deletedTransactions(): List<Txn> {
        observe()
        val list = mutableListOf<Txn>()
        db.rawQuery(
            "SELECT id, type, amount, wallet_id, to_wallet_id, category, note, date, deleted_at FROM transactions WHERE deleted = 1 ORDER BY deleted_at DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(Txn(c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3), c.getLong(4), c.getString(5), c.getString(6), c.getLong(7), c.getLong(8)))
            }
        }
        return list
    }

    fun budgets(): Map<String, Long> {
        observe()
        val map = mutableMapOf<String, Long>()
        db.rawQuery("SELECT category, monthly_limit FROM budgets", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getLong(1)
        }
        return map
    }

    fun goals(): List<Goal> {
        observe()
        val list = mutableListOf<Goal>()
        db.rawQuery("SELECT id, name, target, saved FROM goals ORDER BY id", null).use { c ->
            while (c.moveToNext()) list.add(Goal(c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3)))
        }
        return list
    }

    // ---------- calculations ----------

    // A wallet balance is never stored. We calculate it every time:
    // starting balance + income - expenses +/- transfers.
    fun balance(w: Wallet): Long {
        var b = w.initial
        for (t in allTransactions()) {
            if (t.type == "INCOME" && t.walletId == w.id) b += t.amount
            if (t.type == "EXPENSE" && t.walletId == w.id) b -= t.amount
            if (t.type == "SAVING" && t.walletId == w.id) b -= t.amount
            if (t.type == "TRANSFER") {
                if (t.walletId == w.id) b -= t.amount
                if (t.toWalletId == w.id) b += t.amount
            }
        }
        return b
    }

    fun txnCount(w: Wallet): Int =
        allTransactions().count { it.walletId == w.id || (it.type == "TRANSFER" && it.toWalletId == w.id) }

    fun txnsInMonth(monthStart: Long): List<Txn> {
        val end = Dates.addMonths(monthStart, 1)
        return allTransactions().filter { it.date >= monthStart && it.date < end }
    }

    // transfers are NOT counted as income or spending
    fun income(monthStart: Long): Long =
        txnsInMonth(monthStart).filter { it.type == "INCOME" }.sumOf { it.amount }

    fun spent(monthStart: Long): Long =
        txnsInMonth(monthStart).filter { it.type == "EXPENSE" }.sumOf { it.amount }

    fun spentByCategory(monthStart: Long): Map<String, Long> =
        txnsInMonth(monthStart).filter { it.type == "EXPENSE" }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

    // total of all category budgets (or the monthly allowance if no budgets exist)
    // (fixed bills are left out, they do not belong to everyday spending)
    fun monthlyBudget(): Long {
        val total = budgets().filterKeys { it !in fixedKeys }.values.sum()
        return if (total > 0) total else allowance
    }

    fun leftToSpend(monthStart: Long): Long {
        val b = budgets().filterKeys { it !in fixedKeys }
        val spentCat = spentByCategory(monthStart)
        val total = b.values.sum()
        return if (total > 0) {
            total - b.keys.sumOf { spentCat[it] ?: 0L }
        } else {
            allowance - spentCat.filterKeys { it !in fixedKeys }.values.sum()
        }
    }

    fun spentByCategoryOnDay(day: Long): Map<String, Long> =
        allTransactions().filter { it.type == "EXPENSE" && it.date == day }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

    // Money you can spend per day = (money left in budgets) / (days left in the month).
    fun dailyAmount(monthStart: Long): Long {
        return (leftToSpend(monthStart).coerceAtLeast(0L) / Dates.daysLeftInMonth() / 100) * 100
    }

    // spending for each of the last 7 days (oldest first)
    fun last7Days(): List<Pair<String, Long>> {
        val expenses = allTransactions().filter { it.type == "EXPENSE" }
        val result = mutableListOf<Pair<String, Long>>()
        for (i in 6 downTo 0) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, -i)
            val day = Dates.startOfDay(c.timeInMillis)
            result.add(Dates.fmt(day, "EEE") to expenses.filter { it.date == day }.sumOf { it.amount })
        }
        return result
    }

    // message to show after saving an expense if the budget is nearly used
    fun budgetWarning(category: String): String? {
        val limit = budgets()[category] ?: return null
        val month = Dates.monthStart(System.currentTimeMillis())
        val spentNow = spentByCategory(month)[category] ?: 0L
        val label = categoryOf(category).label
        return when {
            spentNow > limit -> "$label budget is over by " + fmtShort(spentNow - limit, currency)
            spentNow * 100 > limit * 80 -> "Careful: only " + fmtShort(limit - spentNow, currency) + " left for $label"
            else -> null
        }
    }

    // ---------- writing to the database ----------

    // Returns an error message, or null when everything was saved.
    fun addTransaction(
        type: String, amount: Long, walletId: Long, toWalletId: Long,
        category: String, note: String, date: Long
    ): String? {
        if (amount <= 0) return "Enter an amount bigger than 0"
        if (date > Dates.today()) return "You can't add a transaction in the future"
        val wallet = wallets().firstOrNull { it.id == walletId } ?: return "Choose a wallet"
        if (type == "TRANSFER" && walletId == toWalletId) return "Choose two different wallets"
        if (type != "INCOME" && amount > balance(wallet)) return "Not enough money in " + wallet.name

        val v = ContentValues()
        v.put("type", type)
        v.put("amount", amount)
        v.put("wallet_id", walletId)
        v.put("to_wallet_id", if (type == "TRANSFER") toWalletId else 0L)
        v.put("category", category)
        v.put("note", note.trim())
        v.put("date", date)
        db.insert("transactions", null, v)
        tick++
        return null
    }

    // Deleting does not erase anything: the transaction moves to the deleted log.
    fun deleteTransaction(id: Long) {
        val t = allTransactions().firstOrNull { it.id == id } ?: return
        if (t.type == "SAVING") {
            db.execSQL("UPDATE goals SET saved = MAX(saved - " + t.amount + ", 0) WHERE id = " + t.toWalletId)
        }
        val v = ContentValues()
        v.put("deleted", 1)
        v.put("deleted_at", System.currentTimeMillis())
        db.update("transactions", v, "id = ?", arrayOf(id.toString()))
        tick++
    }

    // Brings a deleted transaction back. Returns an error message, or null when it worked.
    fun restoreTransaction(id: Long): String? {
        val t = deletedTransactions().firstOrNull { it.id == id } ?: return "Transaction not found"
        val wallet = wallets().firstOrNull { it.id == t.walletId } ?: return "The wallet no longer exists"
        if (t.type == "TRANSFER" && wallets().none { it.id == t.toWalletId }) return "The other wallet no longer exists"
        if (t.type != "INCOME" && t.amount > balance(wallet)) return "Not enough money in " + wallet.name + " to restore this"
        if (t.type == "SAVING") {
            val goal = goals().firstOrNull { it.id == t.toWalletId } ?: return "The saving goal no longer exists"
            if (t.amount > goal.target - goal.saved) return "This would be more than the goal needs"
            db.execSQL("UPDATE goals SET saved = saved + " + t.amount + " WHERE id = " + goal.id)
        }
        val v = ContentValues()
        v.put("deleted", 0)
        v.put("deleted_at", 0L)
        db.update("transactions", v, "id = ?", arrayOf(id.toString()))
        tick++
        return null
    }

    // Deletes a wallet and every transaction that uses it (also transfers to or from it).
    fun deleteWallet(walletId: Long): String? {
        if (wallets().size <= 1) return "You need at least one wallet"
        // money this wallet put into saving goals is taken out of those goals
        for (t in allTransactions()) {
            if (t.type == "SAVING" && t.walletId == walletId) {
                db.execSQL("UPDATE goals SET saved = MAX(saved - " + t.amount + ", 0) WHERE id = " + t.toWalletId)
            }
        }
        val id = walletId.toString()
        db.delete("transactions", "wallet_id = ? OR (type = 'TRANSFER' AND to_wallet_id = ?)", arrayOf(id, id))
        db.delete("wallets", "id = ?", arrayOf(id))
        tick++
        return null
    }

    fun addWallet(name: String, startBalance: Long) {
        val v = ContentValues()
        v.put("name", name.trim())
        v.put("initial", startBalance)
        db.insert("wallets", null, v)
        tick++
    }

    fun setStartingBalance(walletId: Long, amount: Long) {
        val v = ContentValues()
        v.put("initial", amount)
        db.update("wallets", v, "id = ?", arrayOf(walletId.toString()))
        tick++
    }

    // limit 0 (or empty) removes the budget
    fun setBudget(category: String, limit: Long) {
        if (limit <= 0) {
            db.delete("budgets", "category = ?", arrayOf(category))
        } else {
            val v = ContentValues()
            v.put("category", category)
            v.put("monthly_limit", limit)
            db.insertWithOnConflict("budgets", null, v, SQLiteDatabase.CONFLICT_REPLACE)
        }
        tick++
    }

    fun addGoal(name: String, target: Long) {
        val v = ContentValues()
        v.put("name", name.trim())
        v.put("target", target)
        v.put("saved", 0L)
        db.insert("goals", null, v)
        tick++
    }

    // Takes the money from a wallet and puts it into the goal.
    // Returns an error message, or null when it worked.
    // (A saving is stored as a transaction of type SAVING; to_wallet_id holds the goal id.)
    fun addToGoal(goalId: Long, walletId: Long, amount: Long): String? {
        val goal = goals().firstOrNull { it.id == goalId } ?: return "Goal not found"
        val wallet = wallets().firstOrNull { it.id == walletId } ?: return "Choose a wallet"
        val remaining = goal.target - goal.saved
        if (amount <= 0) return "Enter an amount bigger than 0"
        if (remaining <= 0) return "This goal is already complete"
        if (amount > remaining) return "You only need " + fmtShort(remaining, currency) + " to finish this goal"
        if (amount > balance(wallet)) return "Not enough money in " + wallet.name

        val v = ContentValues()
        v.put("type", "SAVING")
        v.put("amount", amount)
        v.put("wallet_id", walletId)
        v.put("to_wallet_id", goalId)
        v.put("category", "goal")
        v.put("note", goal.name)
        v.put("date", Dates.today())
        db.insert("transactions", null, v)
        db.execSQL("UPDATE goals SET saved = saved + " + amount + " WHERE id = " + goalId)
        tick++
        return null
    }

    fun deleteGoal(goalId: Long) {
        db.delete("transactions", "type = 'SAVING' AND to_wallet_id = ?", arrayOf(goalId.toString()))
        db.delete("goals", "id = ?", arrayOf(goalId.toString()))
        tick++
    }

    // ---------- export (CSV opens directly in Excel) ----------
    fun exportCsv(): String {
        val names = wallets().associate { it.id to it.name }
        val sb = StringBuilder()
        sb.append(Char(0xFEFF))  // makes Excel read Arabic text correctly
        sb.append("Date,Type,Category,Wallet,To wallet,Amount,Note\n")
        for (t in allTransactions().reversed()) {
            val cat = when (t.type) {
                "EXPENSE" -> categoryOf(t.category).label
                "INCOME" -> "Income"
                "SAVING" -> "Saving goal"
                else -> "Transfer"
            }
            val note = "\"" + t.note.replace("\"", "\"\"") + "\""
            sb.append(Dates.fmt(t.date, "yyyy-MM-dd")).append(',')
                .append(t.type).append(',')
                .append("\"").append(cat).append("\"").append(',')
                .append("\"").append(names[t.walletId] ?: "").append("\"").append(',')
                .append("\"").append(if (t.type == "TRANSFER") names[t.toWalletId] ?: "" else "").append("\"").append(',')
                .append(plain(t.amount)).append(',')
                .append(note).append('\n')
        }
        return sb.toString()
    }
}
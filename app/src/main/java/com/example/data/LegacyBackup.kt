package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.CourierDatabase
import com.example.data.local.FuelingEntity
import com.example.data.local.ShiftEntity
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// One-time import from the original debug APK. Never replace a live Room database.
suspend fun restoreLegacy(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val tmp = File(context.cacheDir, UUID.randomUUID().toString())
    check(tmp.mkdir())
    val photos = mutableListOf<File>()
    var committed = false
    try {
        val dbName = "kurier_dennik.db"
        val image = Regex("""files/receipts/receipt_[a-zA-Z0-9_-]+\.jpg""")
        var remaining = 1024L * 1024 * 1024
        ZipInputStream(requireNotNull(context.contentResolver.openInputStream(uri))).use { zip ->
            val buf = ByteArray(65536)
            while (true) {
                val entry = zip.nextEntry ?: break
                val path = entry.name.replace('\\', '/').removePrefix("./")
                val keep = path == "databases/$dbName" || path == "databases/$dbName-wal" ||
                    image.matches(path)
                val target = if (keep) File(tmp, path.substringAfterLast('/')) else null
                if (target != null) check(target.createNewFile())
                target?.outputStream().use { out ->
                    while (true) {
                        val n = zip.read(buf)
                        if (n < 0) break
                        remaining -= n
                        require(remaining >= 0)
                        out?.write(buf, 0, n)
                    }
                }
            }
        }
        val dest = CourierDatabase.getInstance(context)
        SQLiteDatabase.openDatabase(File(tmp, dbName).path, null, SQLiteDatabase.OPEN_READWRITE).use { src ->
            check(src.isDatabaseIntegrityOk)
            dest.withTransaction {
                dest.openHelper.writableDatabase.query(
                    "SELECT (SELECT COUNT(*) FROM shifts) + (SELECT COUNT(*) FROM fuelings)"
                ).use { check(it.moveToFirst() && it.getLong(0) == 0L) }
                var shifts = 0
                var fuels = 0
                src.rawQuery("SELECT id,dateEpochDay,startMinutesOfDay,endMinutesOfDay,durationMinutes,distanceKm,odometerStartKm,odometerEndKm,baseEarningsEur,tipsEur,note,createdAtMillis FROM shifts", null).use { c ->
                    while (c.moveToNext()) {
                        dest.shiftDao().insertShift(ShiftEntity(
                            c.getLong(0), c.getLong(1), c.getInt(2), c.getInt(3), c.getInt(4),
                            c.getDouble(5), if (c.isNull(6)) null else c.getDouble(6),
                            if (c.isNull(7)) null else c.getDouble(7), c.getDouble(8),
                            c.getDouble(9), c.getString(10), c.getLong(11)))
                        shifts++
                    }
                }
                src.rawQuery("SELECT * FROM fuelings", null).use { c ->
                    val idx = c.getColumnIndex("receiptPhotoPath")
                    while (c.moveToNext()) {
                        val old = if (idx < 0 || c.isNull(idx)) null else File(c.getString(idx)).name
                        val path = old?.let {
                            require(image.matches("files/receipts/$it"))
                            val folder = File(context.filesDir, "receipts").apply { mkdirs() }
                            val file = File(folder, "receipt_${UUID.randomUUID()}.jpg")
                            photos.add(file)
                            check(File(tmp, it).renameTo(file))
                            file.absolutePath
                        }
                        val odo = c.getColumnIndexOrThrow("odometerKm")
                        dest.fuelingDao().insertFueling(FuelingEntity(
                            c.getLong(c.getColumnIndexOrThrow("id")),
                            c.getLong(c.getColumnIndexOrThrow("dateTimeEpochMillis")),
                            c.getDouble(c.getColumnIndexOrThrow("totalCostEur")),
                            c.getDouble(c.getColumnIndexOrThrow("pricePerLiterEur")),
                            c.getDouble(c.getColumnIndexOrThrow("liters")),
                            if (c.isNull(odo)) null else c.getDouble(odo), path,
                            c.getLong(c.getColumnIndexOrThrow("createdAtMillis"))))
                        fuels++
                    }
                }
                "Obnovené zmeny: $shifts, tankovania: $fuels, fotky: ${photos.size}."
            }.also { committed = true }
        }
    } finally {
        if (!committed) photos.forEach { it.delete() }
        tmp.deleteRecursively()
    }
}

package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.restoreLegacy
import com.example.data.local.CourierDatabase
import com.example.domain.AppUpdateEvaluator
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KurierMigrationTest {
    @Test fun releaseMustContainApk() {
        val json = """{"name":"Kuriér Denník 1.12","tag_name":"latest","assets":[{"name":"kurier.apk","state":"uploaded","size":100}]}"""
        assertEquals(13, AppUpdateEvaluator.parseReleaseJson(json)?.versionCode)
        assertNull(AppUpdateEvaluator.parseReleaseJson(json.replace("kurier.apk","test.apk")))
        assertNull(AppUpdateEvaluator.parseReleaseJson(json.replace("uploaded","pending")))
    }

    @Test fun restoreIntoEmptyDatabaseOnly() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val db = File(ctx.cacheDir, "old.db")
        SQLiteDatabase.openOrCreateDatabase(db, null).use {
            it.execSQL("CREATE TABLE shifts AS SELECT 1 id, 20400 dateEpochDay, 60 startMinutesOfDay, 180 endMinutesOfDay, 120 durationMinutes, 15 distanceKm, NULL odometerStartKm, NULL odometerEndKm, 22 baseEarningsEur, 3 tipsEur, 'test' note, 1 createdAtMillis")
            it.execSQL("CREATE TABLE fuelings AS SELECT 2 id, 1 dateTimeEpochMillis, 30 totalCostEur, 1.5 pricePerLiterEur, 20 liters, NULL odometerKm, '/old/receipt_1_ab.jpg' receiptPhotoPath, 1 createdAtMillis")
        }
        val zip = File(ctx.cacheDir, "Kurier.zip")
        ZipOutputStream(zip.outputStream()).use {
            it.putNextEntry(ZipEntry("databases/kurier_dennik.db"))
            it.write(db.readBytes())
            it.putNextEntry(ZipEntry("files/receipts/receipt_1_ab.jpg"))
            it.write(byteArrayOf(1,2,3))
        }
        runBlocking {
            val result = restoreLegacy(ctx, Uri.fromFile(zip))
            assertTrue(result.contains("zmeny: 1, tankovania: 1, fotky: 1"))
            assertTrue(runCatching { restoreLegacy(ctx, Uri.fromFile(zip)) }.isFailure)
        }
        val dest = CourierDatabase.getInstance(ctx).openHelper.readableDatabase
        dest.query("SELECT receiptPhotoPath, tipsEur FROM fuelings, shifts").use {
            assertTrue(it.moveToFirst())
            assertEquals(3, it.getInt(1))
            assertArrayEquals(byteArrayOf(1,2,3), File(it.getString(0)).readBytes())
        }
    }
}

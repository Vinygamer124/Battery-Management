package com.hiep.batterymanager.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Db private constructor(ctx: Context) : SQLiteOpenHelper(ctx, "battery.db", null, 1) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE samples (ts INTEGER PRIMARY KEY, level INTEGER, temp REAL, mv INTEGER, " +
                "ma REAL, uah INTEGER, plugged INTEGER, status INTEGER, screen INTEGER)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    @Synchronized
    fun insert(s: Sample) {
        val cv = ContentValues()
        cv.put("ts", s.ts)
        cv.put("level", s.level)
        cv.put("temp", s.tempC)
        cv.put("mv", s.voltageMv)
        cv.put("ma", s.currentMa)
        cv.put("uah", s.chargeUah)
        cv.put("plugged", s.plugged)
        cv.put("status", s.status)
        cv.put("screen", if (s.screenOn) 1 else 0)
        writableDatabase.insertWithOnConflict("samples", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun samplesSince(since: Long): List<Sample> {
        val out = ArrayList<Sample>()
        readableDatabase.rawQuery(
            "SELECT ts, level, temp, mv, ma, uah, plugged, status, screen FROM samples WHERE ts >= ? ORDER BY ts ASC",
            arrayOf(since.toString())
        ).use { c ->
            while (c.moveToNext()) {
                out.add(
                    Sample(
                        c.getLong(0), c.getInt(1), c.getFloat(2), c.getInt(3), c.getFloat(4),
                        c.getLong(5), c.getInt(6), c.getInt(7), c.getInt(8) == 1
                    )
                )
            }
        }
        return out
    }

    fun count(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM samples", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    @Synchronized
    fun prune(before: Long) {
        writableDatabase.delete("samples", "ts < ?", arrayOf(before.toString()))
    }

    @Synchronized
    fun clear() {
        writableDatabase.delete("samples", null, null)
    }

    companion object {
        @Volatile private var inst: Db? = null
        fun get(ctx: Context): Db =
            inst ?: synchronized(this) {
                inst ?: Db(ctx.applicationContext).also { inst = it }
            }
    }
}

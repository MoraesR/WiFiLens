package com.wifilens.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SessionEntity::class, SnapshotEntity::class, TimelineEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WifiLensDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun snapshotDao(): SnapshotDao
    abstract fun timelineEventDao(): TimelineEventDao

    companion object {
        const val NAME = "wifilens.db"
    }
}

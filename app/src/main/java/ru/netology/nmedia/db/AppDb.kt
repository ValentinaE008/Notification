package ru.netology.nmedia.db

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import ru.netology.nmedia.dao.PostDao
import ru.netology.nmedia.entity.PostEntity

@Database(entities = [PostEntity::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun postDao(): PostDao

    companion object{
        @Volatile
        private var instance: AppDb? = null

        fun getInstance(context: Context): AppDb {
            return instance ?: synchronized (this) {
                instance ?: buildDatabase(context).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context) = Room
            .databaseBuilder(context, AppDb::class.java, "app.db")
            .allowMainThreadQueries()
            .fallbackToDestructiveMigration(false)
            .build()
            .also {
                Log.d("DB_Debug", "New database created")
            }


        fun clearAndRecreate(context: Context) {
            synchronized(this) {
                instance?.let { db ->
                    db.close()
                    Log.d("DB_Debug", "Database instance closed")
                }
                instance = null
                Log.d("DB_Debug", "Database instance set to null")


                val dbFile = context.getDatabasePath("app.db")


                if (dbFile.exists()) {
                    val deleted = dbFile.delete()
                    Log.d("DB_Debug", "Main DB file deleted: $deleted")
                }


                val shmFile = context.getDatabasePath("app.db-shm")
                if (shmFile.exists()) {
                    val shmDeleted = shmFile.delete()
                    Log.d("DB_Debug", "SHM file deleted: $shmDeleted")
                }
                val walFile = context.getDatabasePath("app.db-wal")
                if (walFile.exists()) {
                    val walDeleted = walFile.delete()
                    Log.d("DB_Debug", "WAL file deleted: $walDeleted")
                }
                Log.d("DB_Debug", "DB cleared and ready for recreation")

            }
        }
    }
}
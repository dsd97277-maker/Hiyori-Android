package com.hiyori.diary

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "memos")
data class MemoEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val category: String, val done: Boolean = false, val createdAt: Long = System.currentTimeMillis())

@Entity(tableName = "transactions")
data class TxEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val type: String, val category: String, val amount: Double, val date: String, val note: String = "")

@Dao
interface DiaryDao {
    @Query("SELECT * FROM memos ORDER BY done ASC, createdAt DESC") fun memos(): Flow<List<MemoEntity>>
    @Insert suspend fun addMemo(item: MemoEntity)
    @Update suspend fun updateMemo(item: MemoEntity)
    @Query("DELETE FROM memos WHERE id=:id") suspend fun deleteMemo(id: Long)
    @Query("DELETE FROM memos WHERE done=1") suspend fun clearDone()
    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC") fun transactions(): Flow<List<TxEntity>>
    @Insert suspend fun addTx(item: TxEntity)
    @Query("DELETE FROM transactions WHERE id=:id") suspend fun deleteTx(id: Long)
}

@Database(entities = [MemoEntity::class, TxEntity::class], version = 1, exportSchema = false)
abstract class DiaryDatabase : RoomDatabase() {
    abstract fun dao(): DiaryDao
    companion object {
        @Volatile private var INSTANCE: DiaryDatabase? = null
        fun get(context: Context): DiaryDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, DiaryDatabase::class.java, "hiyori_diary.db").build().also { INSTANCE = it }
        }
    }
}

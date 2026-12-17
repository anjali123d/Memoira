package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diary_entries ORDER BY entryDateMillis DESC, updatedAt DESC")
    fun observeAllEntries(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries ORDER BY entryDateMillis DESC, updatedAt DESC")
    suspend fun getAllEntriesOnce(): List<DiaryEntryEntity>

    @Query("SELECT * FROM diary_entries WHERE id = :id LIMIT 1")
    fun observeEntryById(id: Long): Flow<DiaryEntryEntity?>

    @Query("SELECT * FROM diary_entries WHERE id = :id LIMIT 1")
    suspend fun getEntryById(id: Long): DiaryEntryEntity?

    @Query("SELECT * FROM diary_entries WHERE uuid = :uuid LIMIT 1")
    suspend fun getEntryByUuid(uuid: String): DiaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(entry: DiaryEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<DiaryEntryEntity>)

    @Query("UPDATE diary_entries SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM diary_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM diary_entries WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM diary_entries")
    suspend fun deleteAll()
}

@Dao
interface ThemeDao {
    @Query("SELECT * FROM custom_themes ORDER BY createdAt DESC")
    fun observeCustomThemes(): Flow<List<CustomThemeEntity>>

    @Query("SELECT * FROM custom_themes ORDER BY createdAt DESC")
    suspend fun getCustomThemesOnce(): List<CustomThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(theme: CustomThemeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(themes: List<CustomThemeEntity>)

    @Query("DELETE FROM custom_themes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM custom_themes")
    suspend fun deleteAll()
}

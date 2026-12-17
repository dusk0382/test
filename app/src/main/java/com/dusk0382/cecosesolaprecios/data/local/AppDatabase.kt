package com.dusk0382.cecosesolaprecios.data.local

import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProductEntity::class,
        FavoriteEntity::class,
        CartItemEntity::class,
        MetaEntity::class,
    ],
    // Sin fallback destructivo: favorites y cart_items son datos del usuario.
    // Cada versión nueva exige Migration en MIGRATIONS o Room falla al abrir.
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun cartDao(): CartDao
    abstract fun metaDao(): MetaDao

    companion object {
        const val NAME = "cecosesola.db"

        val MIGRATIONS = arrayOf(
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE products ADD COLUMN clase TEXT NOT NULL DEFAULT 'Otros'")
                }
            },
        )
    }
}

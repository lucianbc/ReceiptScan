package com.lucianbc.receiptscan.infrastructure.dao

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.lucianbc.receiptscan.infrastructure.entities.ExportEntity
import com.lucianbc.receiptscan.infrastructure.entities.OcrElementEntity
import com.lucianbc.receiptscan.infrastructure.entities.ProductEntity
import com.lucianbc.receiptscan.infrastructure.entities.ReceiptEntity

@Database(
    entities = [
        ReceiptEntity::class,
        OcrElementEntity::class,
        ProductEntity::class,
        ExportEntity::class
    ],
    version = 6,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun appDao(): AppDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `receipt` (
                        `imagePath` TEXT NOT NULL,
                        `merchantName` TEXT,
                        `date` INTEGER,
                        `total` REAL,
                        `currency` TEXT,
                        `creationTimestamp` INTEGER NOT NULL,
                        `isDraft` INTEGER NOT NULL,
                        `id` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT INTO `receipt` (
                        `imagePath`, `merchantName`, `date`, `total`, `currency`,
                        `creationTimestamp`, `isDraft`, `id`
                    )
                    SELECT
                        `imagePath`, `merchantName`, `date`, `total`, `currency`,
                        `creationTimestamp`,
                        CASE WHEN `isLinked` = 0 THEN 1 ELSE 0 END,
                        `id`
                    FROM `draft`
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ocrElement_new` (
                        `text` TEXT NOT NULL,
                        `top` INTEGER NOT NULL,
                        `left` INTEGER NOT NULL,
                        `bottom` INTEGER NOT NULL,
                        `right` INTEGER NOT NULL,
                        `receiptId` INTEGER,
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT,
                        FOREIGN KEY(`receiptId`) REFERENCES `receipt`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT INTO `ocrElement_new` (`text`, `top`, `left`, `bottom`, `right`, `receiptId`, `id`)
                    SELECT `text`, `top`, `left`, `bottom`, `right`, `receiptId`, `id` FROM `ocrElement`
                    """.trimIndent()
                )
                database.execSQL("DROP TABLE `ocrElement`")
                database.execSQL("ALTER TABLE `ocrElement_new` RENAME TO `ocrElement`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_ocrElement_receiptId` ON `ocrElement` (`receiptId`)")

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `productDraft_new` (
                        `name` TEXT NOT NULL,
                        `price` REAL NOT NULL,
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT,
                        `receiptId` INTEGER,
                        FOREIGN KEY(`receiptId`) REFERENCES `receipt`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL(
                    """
                    INSERT INTO `productDraft_new` (`name`, `price`, `id`, `receiptId`)
                    SELECT `name`, `price`, `id`, `receiptId` FROM `productDraft`
                    """.trimIndent()
                )
                database.execSQL("DROP TABLE `productDraft`")
                database.execSQL("ALTER TABLE `productDraft_new` RENAME TO `productDraft`")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_productDraft_receiptId` ON `productDraft` (`receiptId`)")

                database.execSQL("DROP TABLE `draft`")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Schema identical between v2 and v3
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `receipt` ADD COLUMN `category` TEXT NOT NULL DEFAULT 'NotAssigned'"
                )
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `export` (
                        `id` TEXT NOT NULL,
                        `firstDate` INTEGER NOT NULL,
                        `lastDate` INTEGER NOT NULL,
                        `content` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `downloadLink` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE `export` ADD COLUMN `creationTimestamp` INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Schema identical between v5 and v6
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6
        )

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "receiptscan.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
    }
}
package com.wishbell.app.data.db

import android.content.Context
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.wishbell.app.R

/**
 * A user-defined (or built-in) category used to group events, e.g. "Family",
 * "Friends", "Work". [colorHex] drives the category chip color and the
 * fallback illustration shown when an event has no photo.
 *
 * [name] carries a unique index: without it, two independent seeding paths
 * (Room's onCreate callback and WishBellApp's defensive re-seed) could race
 * on first launch and both insert a full "Family/Friends/Work/Other" set,
 * which is exactly what caused categories to appear multiple times in the
 * Events and Add/Edit screens. See AppDatabase's Migration(1, 2) for how
 * already-duplicated rows on an existing install are cleaned up.
 */
@Entity(tableName = "categories", indices = [Index(value = ["name"], unique = true)])
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val colorHex: String,
    val iconKey: String = "default",
    val isBuiltIn: Boolean = false,
    val sortOrder: Int = 0
)

object DefaultCategories {
    /** Seeded in the device's current locale (English/Tamil) so a fresh
     * install never shows English category names to a Tamil-language user. */
    fun seed(context: Context): List<CategoryEntity> = listOf(
        CategoryEntity(name = context.getString(R.string.category_family), colorHex = "#507F88", iconKey = "family", isBuiltIn = true, sortOrder = 0),
        CategoryEntity(name = context.getString(R.string.category_friends), colorHex = "#22B8D6", iconKey = "friends", isBuiltIn = true, sortOrder = 1),
        CategoryEntity(name = context.getString(R.string.category_work), colorHex = "#8A8F99", iconKey = "work", isBuiltIn = true, sortOrder = 2),
        CategoryEntity(name = context.getString(R.string.category_other), colorHex = "#B98A5E", iconKey = "other", isBuiltIn = true, sortOrder = 3)
    )
}

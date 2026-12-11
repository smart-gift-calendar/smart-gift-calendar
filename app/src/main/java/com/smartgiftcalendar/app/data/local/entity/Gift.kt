package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME_SQL

/** A gift in the shop catalogue. [price] is stored in toman. */
@Entity(tableName = "gifts")
data class Gift(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val description: String,
    /** Price in toman. */
    val price: Long,
    @ColumnInfo(name = "image_url")
    val imageUrl: String = "",
    val category: String = "",
    /** Person or shop that listed this gift; shown in the seller area. */
    @ColumnInfo(name = "seller_name", defaultValue = DEFAULT_SELLER_NAME_SQL)
    val sellerName: String = DEFAULT_SELLER_NAME,
    val active: Boolean = true
)

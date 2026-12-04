package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** An employee occasion recorded in the organization panel. [eventDate] is ISO `yyyy-MM-dd`. */
@Entity(
    tableName = "company_events",
    foreignKeys = [
        ForeignKey(
            entity = User::class,
            parentColumns = ["id"],
            childColumns = ["owner_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["owner_id"])]
)
data class CompanyEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** The organization account that recorded this event. */
    @ColumnInfo(name = "owner_id")
    val ownerId: Long,
    @ColumnInfo(name = "company_name")
    val companyName: String,
    @ColumnInfo(name = "employee_name")
    val employeeName: String,
    /** One of the `CompanyEventType` names. */
    val type: String,
    @ColumnInfo(name = "event_date")
    val eventDate: String
)

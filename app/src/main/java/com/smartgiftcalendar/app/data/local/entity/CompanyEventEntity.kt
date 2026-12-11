package com.smartgiftcalendar.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** An employee occasion recorded in the organization panel. [eventDate] is ISO `yyyy-MM-dd`. */
@Entity(tableName = "company_events")
data class CompanyEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "company_name")
    val companyName: String,
    @ColumnInfo(name = "employee_name")
    val employeeName: String,
    /** One of the `CompanyEventType` names. */
    val type: String,
    @ColumnInfo(name = "event_date")
    val eventDate: String
)

package com.smartgiftcalendar.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.smartgiftcalendar.app.data.local.entity.Order
import kotlinx.coroutines.flow.Flow

/** Data access for placed [Order] rows. */
@Dao
interface OrderDao {

    @Insert
    suspend fun insert(order: Order): Long

    @Insert
    suspend fun insertAll(orders: List<Order>): List<Long>

    @Update
    suspend fun update(order: Order)

    @Delete
    suspend fun delete(order: Order)

    @Query("SELECT * FROM orders ORDER BY created_at DESC")
    fun observeAll(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE owner_id = :ownerId ORDER BY created_at DESC")
    fun observeByOwner(ownerId: Long): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE status = :status ORDER BY created_at DESC")
    fun observeByStatus(status: String): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getById(id: Long): Order?

    @Query("SELECT * FROM orders WHERE owner_id = :ownerId AND status = :status ORDER BY created_at DESC")
    suspend fun getByOwnerAndStatus(ownerId: Long, status: String): List<Order>

    @Query("UPDATE orders SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("SELECT * FROM orders ORDER BY created_at DESC")
    suspend fun getAll(): List<Order>

    @Query("SELECT * FROM orders WHERE owner_id = :ownerId ORDER BY created_at DESC")
    suspend fun getByOwner(ownerId: Long): List<Order>

    /**
     * Orders placed by any account that contain a product owned by [sellerId].
     *
     * This is the only cross-account order query: it lets a seller see and advance orders for
     * their own products without exposing any other account's calendar or profile rows.
     */
    @Query(
        "SELECT orders.* FROM orders " +
            "INNER JOIN gifts ON orders.gift_id = gifts.id " +
            "WHERE gifts.seller_id = :sellerId " +
            "ORDER BY orders.created_at DESC"
    )
    suspend fun getBySellerProductOwner(sellerId: Long): List<Order>

    @Query("DELETE FROM orders WHERE owner_id = :ownerId")
    suspend fun deleteByOwner(ownerId: Long)

    @Query("SELECT COUNT(*) FROM orders")
    suspend fun count(): Int
}

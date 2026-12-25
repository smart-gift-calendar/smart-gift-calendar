package com.smartgiftcalendar.app.data.local

import android.content.Context
import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DEFAULT_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.model.UserProfile
import com.smartgiftcalendar.app.data.repository.AppState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Which persistence step produced a [PersistenceState.Failed] state. */
enum class PersistenceOperation {
    LOAD,
    LEGACY_IMPORT,
    SEED,
    SAVE
}

/**
 * Observable progress of the last persistence operation.
 *
 * Loading and saving are separate from success and failure so the UI never has to treat a
 * fallback snapshot as saved data or hide a failed write.
 */
sealed interface PersistenceState {
    data object Idle : PersistenceState
    data object Loading : PersistenceState
    data object Saving : PersistenceState
    data object Loaded : PersistenceState
    data object Saved : PersistenceState
    data class Failed(
        val operation: PersistenceOperation,
        val cause: Throwable
    ) : PersistenceState
}

private val IdlePersistenceState = MutableStateFlow<PersistenceState>(PersistenceState.Idle)

/**
 * Keeps the latest [AppState] across app launches.
 *
 * The repository depends on this small interface instead of Android classes, so unit tests can
 * use an in-memory fake and the Room implementation can load off the main thread. [load] is a
 * suspend function so restoring the saved panels never blocks the UI.
 */
interface AppStateStore {
    /** The saved state, or null when nothing valid has been stored yet. */
    suspend fun load(): AppState?

    /** Starts persisting [state]; implementations write off the calling thread. */
    fun save(state: AppState)

    /** Latest load/save outcome; simple fakes may keep the default [PersistenceState.Idle]. */
    val persistenceState: StateFlow<PersistenceState>
        get() = IdlePersistenceState
}

/**
 * The pre-Room JSON snapshot in private SharedPreferences.
 *
 * Only read once to import an install that upgraded from a build without Room; new data is always
 * written to the normalized Room tables.
 */
class SharedPreferencesAppStateStore(context: Context) : AppStateStore {

    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override suspend fun load(): AppState? = preferences.getString(KEY_STATE, null)?.let { raw ->
        // A schema change or a corrupted value falls back to the demo data instead of crashing.
        runCatching { AppStateJson.decode(raw) }.getOrNull()
    }

    override fun save(state: AppState) {
        // apply() writes on a background thread, so a tap never waits for the disk.
        preferences.edit().putString(KEY_STATE, AppStateJson.encode(state)).apply()
    }

    private companion object {
        const val PREFERENCES_NAME = "smart_gift_state"
        const val KEY_STATE = "state"
    }
}

/** Versioned JSON mapping for [AppState]; one bad row is skipped instead of dropping everything. */
internal object AppStateJson {

    private const val VERSION = 1

    fun encode(state: AppState): String = JSONObject()
        .put("version", VERSION)
        .put("profile", state.profile.toJson())
        .put("birthdays", state.birthdays.toJsonArray { it.toJson() })
        .put("gifts", state.gifts.toJsonArray { it.toJson() })
        .put("orders", state.orders.toJsonArray { it.toJson() })
        .put("discounts", state.discountCodes.toJsonArray { it.toJson() })
        .put("companyEvents", state.companyEvents.toJsonArray { it.toJson() })
        .put("invites", state.inviteRegistrations.toJsonArray { it.toJson() })
        .toString()

    fun decode(raw: String): AppState {
        val root = JSONObject(raw)
        return AppState(
            profile = root.getJSONObject("profile").toProfile(),
            birthdays = root.optJSONArray("birthdays").mapObjects { it.toBirthday() },
            gifts = root.optJSONArray("gifts").mapObjects { it.toGift() },
            orders = root.optJSONArray("orders").mapObjects { it.toOrder() },
            discountCodes = root.optJSONArray("discounts").mapObjects { it.toDiscountCode() },
            companyEvents = root.optJSONArray("companyEvents").mapObjects { it.toCompanyEvent() },
            inviteRegistrations = root.optJSONArray("invites").mapObjects { it.toInvite() }
        )
    }

    private fun UserProfile.toJson() = JSONObject()
        .put("name", name)
        .put("inviteCode", inviteCode)
        .put("hasInviteDiscount", hasInviteDiscount)

    private fun BirthdayEntry.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("relation", relation.name)
        .put("date", date.toString())
        .put("note", note)

    private fun Gift.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("description", description)
        .put("price", price)
        .put("category", category)
        .put("sellerName", sellerName)
        .put("imageUrl", imageUrl)
        .put("sellerId", sellerId)

    private fun Order.toJson() = JSONObject()
        .put("id", id)
        .put("customerName", customerName)
        .put("gift", gift.toJson())
        .put("recipientName", recipientName)
        .put("discountPercent", discountPercent)
        .put("createdAt", createdAt.toString())
        .put("status", status.name)

    private fun DiscountCode.toJson() = JSONObject()
        .put("code", code)
        .put("percent", percent)
        .put("createdBy", createdBy)
        .put("active", active)
        .put("expiryDate", expiryDate.toString())

    private fun CompanyEvent.toJson() = JSONObject()
        .put("id", id)
        .put("employeeName", employeeName)
        .put("type", type.name)
        .put("date", date.toString())
        .put("companyName", companyName)

    private fun InviteRegistration.toJson() = JSONObject()
        .put("name", name)
        .put("code", code)

    private fun JSONObject.toProfile() = UserProfile(
        name = optString("name"),
        inviteCode = optString("inviteCode"),
        hasInviteDiscount = optBoolean("hasInviteDiscount", false)
    )

    private fun JSONObject.toBirthday() = BirthdayEntry(
        id = getString("id"),
        name = getString("name"),
        relation = BirthdayRelation.entries.firstOrNull { it.name == optString("relation") }
            ?: BirthdayRelation.FRIEND,
        date = LocalDate.parse(getString("date")),
        note = optString("note")
    )

    private fun JSONObject.toGift() = Gift(
        id = getString("id"),
        name = getString("name"),
        description = optString("description"),
        price = optLong("price"),
        category = optString("category"),
        // Old snapshots have no seller field; they belong to the built-in catalogue.
        sellerName = optString("sellerName", DEFAULT_SELLER_NAME),
        imageUrl = optString("imageUrl"),
        sellerId = optString("sellerId").takeIf { it.isNotBlank() }
    )

    private fun JSONObject.toOrder() = Order(
        id = getString("id"),
        customerName = optString("customerName"),
        gift = getJSONObject("gift").toGift(),
        recipientName = optString("recipientName"),
        discountPercent = optInt("discountPercent", 0),
        createdAt = LocalDate.parse(getString("createdAt")),
        status = OrderStatus.entries.firstOrNull { it.name == optString("status") }
            ?: OrderStatus.PENDING
    )

    private fun JSONObject.toDiscountCode() = DiscountCode(
        code = getString("code"),
        percent = optInt("percent", 0),
        createdBy = optString("createdBy"),
        active = optBoolean("active", true),
        expiryDate = LocalDate.parse(getString("expiryDate"))
    )

    private fun JSONObject.toCompanyEvent() = CompanyEvent(
        id = getString("id"),
        employeeName = getString("employeeName"),
        type = CompanyEventType.entries.firstOrNull { it.name == optString("type") }
            ?: CompanyEventType.OTHER,
        date = LocalDate.parse(getString("date")),
        companyName = optString("companyName")
    )

    private fun JSONObject.toInvite() = InviteRegistration(
        name = getString("name"),
        code = optString("code")
    )

    private inline fun <T> List<T>.toJsonArray(toJson: (T) -> JSONObject): JSONArray =
        JSONArray().also { array -> forEach { array.put(toJson(it)) } }

    private inline fun <T> JSONArray?.mapObjects(toItem: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val items = ArrayList<T>(length())
        for (index in 0 until length()) {
            val row = optJSONObject(index) ?: continue
            runCatching { toItem(row) }.getOrNull()?.let(items::add)
        }
        return items
    }
}

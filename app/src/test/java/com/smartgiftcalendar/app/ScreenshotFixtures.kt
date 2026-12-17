package com.smartgiftcalendar.app

import com.smartgiftcalendar.app.data.UserRole
import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.InviteRegistration
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.ui.admin.AdminUiState
import com.smartgiftcalendar.app.ui.calendar.BirthdayUi
import com.smartgiftcalendar.app.ui.calendar.CalendarUiState
import com.smartgiftcalendar.app.ui.calendar.ReminderUi
import com.smartgiftcalendar.app.ui.company.CompanyUiState
import com.smartgiftcalendar.app.ui.dashboard.ChartMonth
import com.smartgiftcalendar.app.ui.dashboard.DashboardUiState
import com.smartgiftcalendar.app.ui.dashboard.OccasionUi
import com.smartgiftcalendar.app.ui.invite.InviteUiState
import com.smartgiftcalendar.app.ui.seller.SellerUiState
import com.smartgiftcalendar.app.ui.shop.ShopUiState
import java.time.LocalDate

/**
 * Fixed data for screenshot tests: every date is constant, so the Paparazzi baselines do not
 * drift when the tests run on another day or month.
 */
object ScreenshotFixtures {

    val today: LocalDate = LocalDate.of(2026, 12, 4)

    private val flowers = Gift(
        id = "gift-flowers",
        name = "دسته گل رز",
        description = "گل تازه فصلی، دسته‌شده با روبان",
        price = 3_500_000
    )
    private val chocolates = Gift(
        id = "gift-chocolates",
        name = "جعبه شکلات",
        description = "شکلات‌های ممتاز با طعم‌های متنوع",
        price = 2_400_000
    )
    private val watch = Gift(
        id = "gift-watch",
        name = "ساعت هوشمند",
        description = "پیگیری فعالیت روزانه و اعلان‌ها",
        price = 12_000_000
    )

    private val sarah = BirthdayEntry(
        id = "birthday-sarah",
        name = "سارا",
        relation = BirthdayRelation.FRIEND,
        date = today.plusDays(1),
        note = "عاشق قهوه و کتاب"
    )
    private val mother = BirthdayEntry(
        id = "birthday-mother",
        name = "مادر",
        relation = BirthdayRelation.FAMILY,
        date = today.plusDays(10),
        note = "گل و شکلات را دوست دارد"
    )
    private val ali = BirthdayEntry(
        id = "birthday-ali",
        name = "علی",
        relation = BirthdayRelation.FRIEND,
        date = today.plusDays(25),
        note = "کتاب‌خوان"
    )

    private val processingOrder = Order(
        id = "order-1",
        customerName = "سارا",
        gift = flowers,
        recipientName = "مادر",
        createdAt = today.minusDays(2),
        status = OrderStatus.PROCESSING
    )
    private val pendingOrder = Order(
        id = "order-2",
        customerName = "شرکت آفتاب",
        gift = chocolates,
        recipientName = "نازنین رضایی",
        createdAt = today.minusDays(1),
        status = OrderStatus.PENDING
    )
    private val shippedOrder = Order(
        id = "order-3",
        customerName = "علی",
        gift = watch,
        recipientName = "امیر کریمی",
        discountPercent = 10,
        createdAt = today.minusDays(5),
        status = OrderStatus.SHIPPED
    )

    private val birthdayEvent = CompanyEvent(
        id = "event-1",
        employeeName = "نازنین رضایی",
        type = CompanyEventType.BIRTHDAY,
        date = today.plusDays(7),
        companyName = "شرکت آفتاب"
    )
    private val anniversaryEvent = CompanyEvent(
        id = "event-2",
        employeeName = "امیر کریمی",
        type = CompanyEventType.ANNIVERSARY,
        date = today.plusDays(14),
        companyName = "شرکت آفتاب"
    )

    private val discounts = listOf(
        DiscountCode(code = "FRIEND10", percent = 10, createdBy = "دعوت دوستان"),
        DiscountCode(code = "WELCOME5", percent = 5, createdBy = "سیستم")
    )

    private val upcomingChart = listOf(
        ChartMonth(1405, 9, 2),
        ChartMonth(1405, 10, 1),
        ChartMonth(1405, 11, 0),
        ChartMonth(1405, 12, 2),
        ChartMonth(1406, 1, 1),
        ChartMonth(1406, 2, 0)
    )

    private val ordersChart = listOf(
        ChartMonth(1405, 4, 1),
        ChartMonth(1405, 5, 0),
        ChartMonth(1405, 6, 2),
        ChartMonth(1405, 7, 1),
        ChartMonth(1405, 8, 0),
        ChartMonth(1405, 9, 3)
    )

    fun dashboard(role: UserRole): DashboardUiState = when (role) {
        UserRole.USER -> DashboardUiState(
            role = role,
            nextOccasion = OccasionUi("سارا", R.string.relation_friend, today.plusDays(1)),
            upcoming = listOf(
                OccasionUi("مادر", R.string.relation_family, today.plusDays(10)),
                OccasionUi("علی", R.string.relation_friend, today.plusDays(25))
            ),
            latestOrder = processingOrder,
            recentOrders = listOf(processingOrder),
            today = today,
            chart = upcomingChart,
            occasionsCount = 4,
            soonCount = 2,
            ordersCount = 1,
            pendingCount = 0,
            activeDiscountCount = 2,
            giftCount = 3
        )
        UserRole.ADMIN -> DashboardUiState(
            role = role,
            latestOrder = pendingOrder,
            recentOrders = listOf(pendingOrder, processingOrder, shippedOrder),
            today = today,
            chart = ordersChart,
            ordersCount = 3,
            pendingCount = 1,
            activeDiscountCount = 2,
            giftCount = 3,
            deliveredRevenue = 0
        )
        UserRole.COMPANY -> DashboardUiState(
            role = role,
            nextOccasion = OccasionUi("نازنین رضایی", R.string.event_birthday, today.plusDays(7)),
            upcoming = listOf(
                OccasionUi("امیر کریمی", R.string.event_anniversary, today.plusDays(14))
            ),
            latestOrder = pendingOrder,
            recentOrders = listOf(pendingOrder),
            today = today,
            chart = upcomingChart,
            occasionsCount = 2,
            soonCount = 1,
            ordersCount = 1,
            pendingCount = 1,
            activeDiscountCount = 2,
            giftCount = 3
        )
        UserRole.SELLER -> DashboardUiState(
            role = role,
            latestOrder = pendingOrder,
            recentOrders = listOf(pendingOrder),
            today = today,
            chart = ordersChart,
            ordersCount = 1,
            pendingCount = 1,
            giftCount = 3
        )
    }

    val seller: SellerUiState = SellerUiState(
        sellerName = "فروشنده‌ی نمایشی",
        isLoading = false,
        gifts = listOf(flowers, chocolates, watch),
        orders = listOf(pendingOrder, processingOrder),
        productCount = 3,
        activeCount = 3,
        orderCount = 2,
        newOrderCount = 1,
        processingOrderCount = 1,
        completedOrderCount = 0,
        salesTotal = 0
    )

    val calendar: CalendarUiState = CalendarUiState(
        today = today,
        upcoming = listOf(
            BirthdayUi(
                id = sarah.id,
                name = sarah.name,
                relation = sarah.relation,
                date = sarah.date,
                note = sarah.note
            ),
            BirthdayUi(
                id = mother.id,
                name = mother.name,
                relation = mother.relation,
                date = mother.date,
                note = mother.note
            ),
            BirthdayUi(
                id = ali.id,
                name = ali.name,
                relation = ali.relation,
                date = ali.date,
                note = ali.note
            )
        ),
        reminders = listOf(ReminderUi(name = "سارا", daysUntil = 1))
    )

    val shop: ShopUiState = ShopUiState(
        gifts = listOf(flowers, chocolates, watch),
        discountCodes = discounts,
        availableDiscount = discounts.first()
    )

    val admin: AdminUiState = AdminUiState(
        orders = listOf(pendingOrder, processingOrder, shippedOrder),
        gifts = listOf(flowers, chocolates, watch),
        discounts = discounts,
        pendingCount = 1,
        deliveredRevenue = 0
    )

    val company: CompanyUiState = CompanyUiState(
        today = today,
        events = listOf(birthdayEvent, anniversaryEvent),
        gifts = listOf(flowers, chocolates, watch),
        orders = listOf(pendingOrder)
    )

    val invite: InviteUiState = InviteUiState(
        inviteCode = "GIFT2026",
        hasDiscount = true,
        registrations = listOf(
            InviteRegistration(name = "مریم", code = "GIFT2026"),
            InviteRegistration(name = "رضا", code = "GIFT2026")
        )
    )
}

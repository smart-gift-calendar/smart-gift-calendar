package com.smartgiftcalendar.app.data.repository

import com.smartgiftcalendar.app.data.model.BirthdayEntry
import com.smartgiftcalendar.app.data.model.BirthdayRelation
import com.smartgiftcalendar.app.data.model.CompanyEvent
import com.smartgiftcalendar.app.data.model.CompanyEventType
import com.smartgiftcalendar.app.data.model.DEMO_SELLER_NAME
import com.smartgiftcalendar.app.data.model.DiscountCode
import com.smartgiftcalendar.app.data.model.Gift
import com.smartgiftcalendar.app.data.model.Order
import com.smartgiftcalendar.app.data.model.OrderStatus
import com.smartgiftcalendar.app.data.model.UserProfile
import java.time.LocalDate

/**
 * Persian demo content shown before a real backend exists.
 *
 * Dates are relative to [today] so the dashboard always has something to count down to; the
 * screenshot fixtures use their own fixed state, so the baselines never drift with the clock.
 */
object DemoData {

    /**
     * Starting state for one signed-in account.
     *
     * The catalogue and discount codes are shared by every account, but birthdays, orders, company
     * events, invites and the profile start empty. A new account therefore never inherits another
     * account's personal demo data. The store reconciles the shared lists by content, so different
     * UUIDs on each call still map to the same gift rows.
     */
    fun accountState(
        name: String,
        inviteCode: String,
        today: LocalDate = LocalDate.now()
    ): AppState {
        val shared = initialState(today)
        return AppState(
            profile = UserProfile(name = name, inviteCode = inviteCode),
            gifts = shared.gifts,
            discountCodes = shared.discountCodes
        )
    }

    fun initialState(today: LocalDate = LocalDate.now()): AppState {
        val flowers = Gift(
            name = "دسته گل رز",
            description = "گل تازه فصلی، دسته‌شده با روبان",
            price = 3_500_000,
            category = "flowers",
            sellerName = DEMO_SELLER_NAME
        )
        val chocolates = Gift(
            name = "جعبه شکلات",
            description = "شکلات‌های ممتاز با طعم‌های متنوع",
            price = 2_400_000,
            category = "sweets",
            sellerName = DEMO_SELLER_NAME
        )
        val watch = Gift(
            name = "ساعت هوشمند",
            description = "پیگیری فعالیت روزانه و اعلان‌ها",
            price = 12_000_000,
            category = "electronics",
            sellerName = DEMO_SELLER_NAME
        )
        val books = Gift(
            name = "ست کتاب",
            description = "مجموعه‌ای از رمان‌های پرفروش",
            price = 4_500_000,
            category = "books",
            sellerName = DEMO_SELLER_NAME
        )
        val perfume = Gift(
            name = "ست عطر",
            description = "ادوپرفیوم همراه با لوسیون هم‌خانواده",
            price = 6_800_000,
            category = "beauty",
            sellerName = DEMO_SELLER_NAME
        )
        val giftCard = Gift(
            name = "کارت هدیه",
            description = "تا خودش هدیه دلخواهش را انتخاب کند",
            price = 5_000_000,
            category = "voucher",
            sellerName = DEMO_SELLER_NAME
        )

        return AppState(
            profile = UserProfile(name = "کاربر مهمان", inviteCode = "GIFT2026"),
            birthdays = listOf(
                BirthdayEntry(
                    name = "سارا",
                    relation = BirthdayRelation.FRIEND,
                    date = today.plusDays(1),
                    note = "عاشق قهوه و کتاب"
                ),
                BirthdayEntry(
                    name = "مادر",
                    relation = BirthdayRelation.FAMILY,
                    date = today.plusDays(10),
                    note = "گل و شکلات را دوست دارد"
                ),
                BirthdayEntry(
                    name = "خودم",
                    relation = BirthdayRelation.SELF,
                    date = today.plusDays(3),
                    note = "تولد خودم"
                ),
                BirthdayEntry(
                    name = "علی",
                    relation = BirthdayRelation.FRIEND,
                    date = today.plusDays(25),
                    note = "کتاب‌خوان و علاقه‌مند به فناوری"
                )
            ),
            gifts = listOf(flowers, chocolates, watch, books, perfume, giftCard),
            orders = listOf(
                Order(
                    customerName = "سارا",
                    gift = flowers,
                    recipientName = "مادر",
                    createdAt = today.minusDays(2),
                    status = OrderStatus.PROCESSING
                )
            ),
            discountCodes = listOf(
                DiscountCode(
                    code = "FRIEND10",
                    percent = 10,
                    createdBy = "دعوت دوستان",
                    expiryDate = today.plusMonths(6)
                ),
                DiscountCode(
                    code = "WELCOME5",
                    percent = 5,
                    createdBy = "سیستم",
                    expiryDate = today.plusMonths(3)
                ),
                DiscountCode(
                    code = "SPRING15",
                    percent = 15,
                    createdBy = "مدیر",
                    expiryDate = today.plusMonths(1)
                )
            ),
            companyEvents = listOf(
                CompanyEvent(
                    employeeName = "نازنین رضایی",
                    type = CompanyEventType.BIRTHDAY,
                    date = today.plusDays(7),
                    companyName = "شرکت آفتاب"
                ),
                CompanyEvent(
                    employeeName = "امیر کریمی",
                    type = CompanyEventType.ANNIVERSARY,
                    date = today.plusDays(14),
                    companyName = "شرکت آفتاب"
                ),
                CompanyEvent(
                    employeeName = "مریم احمدی",
                    type = CompanyEventType.OTHER,
                    date = today.plusDays(21),
                    companyName = "شرکت آفتاب"
                )
            )
        )
    }
}

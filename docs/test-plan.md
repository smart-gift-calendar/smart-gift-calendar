# برنامه تست نرم‌افزار
## Smart Gift Calendar

**نسخه:** 1.0  
**تاریخ:** ۱۴۰۴/۱۰/۰۴  
**وضعیت فعلی اجرا:** ۸۱ تست — ۸ failure — نرخ موفقیت ۹۰٪

---

## ۱. خلاصه وضعیت فعلی

| دسته | تعداد | وضعیت |
|------|-------|--------|
| کل تست‌ها | ۸۱ | — |
| موفق | ۷۳ | ✓ |
| شکست‌خورده | ۸ | نیاز به رفع |
| نادیده گرفته‌شده | ۰ | — |

### شکست‌های فعلی

| کلاس | متد | نوع خطا | اولویت |
|------|-----|---------|--------|
| ScreenshotTests | loginScreen | اختلاف بصری Paparazzi | متوسط |
| ScreenshotTests | loginScreenError | اختلاف بصری Paparazzi | متوسط |
| ScreenshotTests | mainScaffoldSeller | اختلاف بصری Paparazzi | متوسط |
| ScreenshotTests | sellerScreen | اختلاف بصری Paparazzi | متوسط |
| SellerRoleFlowsTest | sellerSeesOnlyOwnProductOrdersAcrossUsersAndDataPersists | ClassCastException (Failure → Success) | بالا |
| RoomPanelStateStoreTest | failedNewerSaveIsVisibleAfterOlderQueuedSave | ClassCastException (Saving → Failed) | بالا |
| RoomPanelStateStoreTest | newerSuccessfulSaveIsNotOverriddenByOlderFailure | مشابه timing | بالا |
| RoomPanelStateStoreTest | saveFailureIsReportedInsteadOfBeingSwallowed | مشابه | بالا |

---

## ۲. سناریوهای تست کارکردی

### ۲.۱ احراز هویت
| ID | سناریو | نقش | نتیجه مورد انتظار |
|----|--------|-----|-------------------|
| AUTH-01 | ورود با ایمیل و رمز صحیح | همه | هدایت به داشبورد نقش |
| AUTH-02 | ورود با رمز اشتباه | — | پیام خطا، ماندن در Login |
| AUTH-03 | ورود سریع نمایشی (مدیر/کاربر/سازمان) | — | ورود موفق به نقش انتخابی |
| AUTH-04 | ثبت‌نام با کد دعوت معتبر | Friend | ثبت‌نام + فعال شدن تخفیف |
| AUTH-05 | ثبت‌نام با کد دعوت تکراری | — | رد با پیام مناسب |
| AUTH-06 | خروج | همه | بازگشت به Login و پاک شدن session |

### ۲.۲ مناسبت‌ها (Occasion)
| ID | سناریو | نتیجه مورد انتظار |
|----|--------|-------------------|
| OCC-01 | افزودن تولد با تاریخ جلالی | ذخیره و نمایش در داشبورد و تقویم |
| OCC-02 | ویرایش مناسبت | به‌روزرسانی صحیح |
| OCC-03 | حذف مناسبت | حذف از لیست |
| OCC-04 | تاریخ نامعتبر | رد اعتبارسنجی |
| OCC-05 | جداسازی داده بین دو کاربر | هر کاربر فقط مناسبت خودش را می‌بیند |

### ۲.۳ محصولات و فروشنده
| ID | سناریو | نتیجه مورد انتظار |
|----|--------|-------------------|
| SEL-01 | ثبت محصول توسط فروشنده | ذخیره + persistence تصویر |
| SEL-02 | ویرایش محصول خود | موفق |
| SEL-03 | تلاش برای ویرایش محصول فروشنده دیگر | رد دسترسی |
| SEL-04 | آمار داشبورد فقط محصولات و سفارش‌های خود | اعداد صحیح |
| SEL-05 | بازیابی محصولات پس از restart | داده‌ها حفظ می‌شوند |

### ۲.۴ سفارش‌ها
| ID | سناریو | نتیجه مورد انتظار |
|----|--------|-------------------|
| ORD-01 | ثبت سفارش توسط کاربر | وضعیت NEW |
| ORD-02 | پیشبرد وضعیت توسط فروشنده مالک | NEW → PROCESSING → COMPLETED |
| ORD-03 | تلاش فروشنده برای پیشبرد سفارش دیگران | رد دسترسی |
| ORD-04 | اعمال کد تخفیف معتبر | کاهش قیمت |
| ORD-05 | کد تخفیف نامعتبر / منقضی | قیمت کامل |

### ۲.۵ نقش و دسترسی
| ID | سناریو | نتیجه مورد انتظار |
|----|--------|-------------------|
| RBAC-01 | تخصیص نقش SELLER به کاربر جدید | دسترسی‌های فروشنده فعال می‌شود |
| RBAC-02 | حذف نقش SELLER از کاربر | دسترسی‌ها برداشته می‌شود |
| RBAC-03 | Admin همچنان قدرت مدیریت دارد | حتی در سرویس فروشنده |
| RBAC-04 | کاربر بدون نقش مرتبط به صفحه Admin | پیام عدم مجوز |

---

## ۳. تست ماتریس دسترسی

برای هر نقش در `docs/role-permission-matrix.md` بررسی شود:

1. آیا به امکانات مجاز دسترسی دارد؟
2. آیا از امکانات غیرمجاز منع می‌شود؟
3. آیا پس از تغییر نقش، سطح دسترسی درست تغییر می‌کند؟
4. آیا تغییر نقش یک کاربر روی دیگران تأثیر ناخواسته ندارد؟

تست‌های موجود پوشش‌دهنده:
- `sellerCannotAdvanceAnOrderOfAnotherSeller`
- `sellerCannotEditAnotherSellersProduct`
- `sellerDashboardCountsReflectOnlyOwnRealOrdersAndProducts`
- `everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers`
- `PerUserDataIsolationTest`

---

## ۴. تست End-to-End (با Robolectric / Compose)

| جریان | تست موجود | وضعیت |
|-------|-----------|--------|
| Admin مدیریت کاتالوگ و سفارش | `adminFlow_managesTheCatalogueAndOrderStatus` | ✓ |
| Company افزودن رویداد و سفارش | `companyFlow_addsAnEmployeeEventAndPlacesAnOrder` | ✓ |
| Invite ثبت‌نام یک‌باره | `inviteFlow_registersAFriendOnlyOnce` | ✓ |
| سه پنل + سرویس فروشنده مشترک | `navigationFlow_keepsExactlyThreePanelsAndASharedSellerService` | ✓ |
| بازیابی لیست فروشنده پس از restart | `persistenceFlow_restoresSellerListingsAfterRestart` | ✓ |
| کاربر افزودن/حذف تولد | `userFlow_addsAndDeletesABirthday` | ✓ |

---

## ۵. تست Backend و Database

| موضوع | تست‌های مرتبط | وضعیت |
|-------|----------------|--------|
| CRUD مناسبت | AppRepositoryTest | بیشتر ✓ |
| کد تخفیف | AppRepositoryTest (valid/invalid/duplicate/expired) | ✓ |
| Migrationها | Migration2To3 … Migration5To6 | ✓ |
| Persistence پنل | RoomPanelStateStoreTest | ۳ failure |
| جداسازی داده | PerUserDataIsolationTest | ✓ |
| تاریخ جلالی | JalaliDateTest, OccasionDatesTest | ✓ |

---

## ۶. تست بصری (Paparazzi)

صفحات تحت پوشش:
- loginScreen / loginScreenError
- mainScaffold (Admin, User, Company, Seller)
- sellerScreen
- calendarScreen, shopScreen, inviteScreen, signUpScreen, dashboardها

**اقدام برای failureهای فعلی:**  
به‌روزرسانی baseline با دستور:
```bash
./gradlew recordPaparazziDebug
```
یا بررسی delta imageها و اصلاح UI در صورت نیاز واقعی.

---

## ۷. برنامه رفع failureهای فعلی (اولویت امشب)

### ۷.۱ ClassCastException در SellerRoleFlowsTest
**علت محتمل:** جایی که `GiftActionResult` برگردانده شده `Failure` است ولی تست آن را به `Success` cast می‌کند (خط ۳۲۵ تست).

**اقدام:**
1. در متد `sellerSeesOnlyOwnProductOrdersAcrossUsersAndDataPersists` نتیجه واقعی را لاگ کنید.
2. بررسی کنید چرا عملیات (احتمالاً ثبت سفارش یا پیشبرد وضعیت) با Failure مواجه شده.
3. یا شرط داده را درست کنید، یا assert را به صورت sealed class درست بنویسید:
```kotlin
when (val result = ...) {
    is GiftActionResult.Success -> { /* assert */ }
    is GiftActionResult.Failure -> fail("Expected success but got: ${result.reason}")
}
```

### ۷.۲ ClassCastException در RoomPanelStateStoreTest
**علت محتمل:** race condition در صف ذخیره. تست انتظار `Failed` دارد ولی هنوز `Saving` است.

**اقدام:**
1. در تست‌ها از `advanceUntilIdle()` یا `runCurrent()` بیشتر استفاده کنید.
2. یا timeout و polling اضافه کنید تا state به وضعیت نهایی برسد.
3. بررسی کنید که save جدیدتر واقعاً fail می‌شود و state به‌درستی emit می‌شود.

### ۷.۳ Screenshot Tests
```bash
# اگر تغییرات UI عمدی بوده:
./gradlew recordPaparazziDebug

# اگر تغییرات ناخواسته بوده:
# UI را به baseline قبلی برگردانید
```

---

## ۸. معیار پذیرش برای تحویل

- [ ] مستندات پنج‌گانه در مخزن موجود باشد
- [ ] حداقل تست‌های منطقی (غیر از screenshot) سبز باشند یا توضیح داشته باشند
- [ ] کنترل دسترسی در Repository اعمال شده باشد
- [ ] داده‌ها در Room ذخیره شوند
- [ ] برنچ با پسوند `_hw2` پوش شده باشد

---

## آخرین وضعیت اجرا (۲۵ دسامبر ۲۰۲۶، جایگزین آمار بالا)
- ساخت APK دیباگ در GitHub Actions: موفق.
- آخرین اجرای معتبر: ۸۲ تست، ۷۱ موفق، ۱۱ ناموفق.
  - ۵ تست تصویری (ScreenshotTests)
  - ۱ تست SellerRoleFlowsTest
  - ۳ تست RoomPanelStateStoreTest
  - ۲ تست PerUserDataIsolationTest
- اجرای بعدی ۳۴ شکست داشت؛ علت آن در لاگ خطای دانلود وابستگی Robolectric (IOException) بود.
- تست مهاجرت 6 → 7 اضافه شده است.
- تست خودکار برای مدیریت کاربران و آخرین مدیر هنوز نوشته نشده است.

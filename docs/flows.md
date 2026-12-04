# جریان‌های کاربری و نگاشت تست‌ها

این سند جریان‌های اصلی هر نقش را فهرست می‌کند و نشان می‌دهد هر جریان با کدام تست خودکار پوشش داده شده است. تست‌ها روی JVM اجرا می‌شوند و به امولاتور نیاز ندارند.

## ۱. قاعدهٔ سه پنل

| نقش | پنل | تب‌های نوار پایین |
|---|---|---|
| `USER` | پنل کاربری | داشبورد، تقویم، فروشگاه، دعوت |
| `ADMIN` | پنل مدیریت فروشگاه | داشبورد، پنل مدیریت |
| `COMPANY` | پنل سازمان | داشبورد، پنل سازمان |

«فروشنده» یک سرویس مشترک است، نه نقش یا پنل چهارم. مسیر `seller` فقط از منوی حساب باز می‌شود و در `AppDestinations.tabsFor` هیچ نقشی وجود ندارد. تست `navigationFlow_keepsExactlyThreePanelsAndASharedSellerService` همین قاعده را قفل می‌کند.

## ۲. جریان‌های کاربر عادی

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| U1 | ثبت و حذف مناسبت | افزودن تولد → مشاهده در تقویم → حذف با تأیید | `UserFlowsEndToEndTest.userFlow_addsAndDeletesABirthday` |
| U2 | ثبت هدیه به‌عنوان فروشنده | منوی حساب → ثبت گل با قیمت → مشاهده در «هدیه‌های من» | `UserFlowsEndToEndTest.userFlow_listsAFlowerOrdersItAndTracksDelivery` |
| U3 | سفارش هدیه با تخفیف | انتخاب هدیه → انتخاب مقصد → کد `FRIEND10` → نمایش قیمت نهایی | `UserFlowsEndToEndTest.userFlow_listsAFlowerOrdersItAndTracksDelivery` |
| U4 | ماندگاری پس از بستن اپ | ثبت هدیه → ساخت مجدد مخزن از همان `AppStateStore` → مشاهدهٔ هدیه | `UserFlowsEndToEndTest.persistenceFlow_restoresSellerListingsAfterRestart` |
| U5 | ورود و ثبت‌نام | ورود با حساب نمایشی یا ساخت حساب جدید | `ScreenshotTests.loginScreen`، `loginScreenError` و `signUpScreen` |

## ۳. جریان دعوت دوستان

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| I1 | ثبت تولد مهمان | ورود با کد دعوت → ثبت نام و تاریخ → افزودن به تقویم صاحب لینک | `UserFlowsEndToEndTest.inviteFlow_registersAFriendOnlyOnce` |
| I2 | جلوگیری از ثبت تکراری | ارسال دوبارهٔ همان فرم → بدون تولد یا ثبت دعوت تکراری | `UserFlowsEndToEndTest.inviteFlow_registersAFriendOnlyOnce` |
| I3 | اعطای تخفیف دعوت | بعد از ثبت موفق، `hasInviteDiscount` روشن می‌شود | همان تست |

## ۴. جریان پنل مدیریت

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| A1 | مدیریت هدیه‌ها | افزودن هدیه → ویرایش نام و قیمت → حذف | `UserFlowsEndToEndTest.adminFlow_managesTheCatalogueAndOrderStatus` |
| A2 | تغییر وضعیت سفارش | سفارش در انتظار → در حال پردازش → ارسال → تحویل | `UserFlowsEndToEndTest.adminFlow_managesTheCatalogueAndOrderStatus` و `userFlow_listsAFlowerOrdersItAndTracksDelivery` |
| A3 | ساخت کد تخفیف | درصد و تاریخ انقضا → رد کد تکراری و منقضی | `AppRepositoryTest.duplicateDiscountCodeIsRejected` و `expiredCodeIsIgnored` |
| A4 | مشاهدهٔ هدیه‌های فروشنده | هدیهٔ ثبت‌شده توسط کاربر در کاتالوگ مدیر دیده می‌شود | `userFlow_listsAFlowerOrdersItAndTracksDelivery` (کاتالوگ مشترک) |

## ۵. جریان پنل سازمان

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| C1 | ثبت مناسبت کارمند | نام کارمند، نوع مناسبت و تاریخ → نمایش در فهرست سازمان | `UserFlowsEndToEndTest.companyFlow_addsAnEmployeeEventAndPlacesAnOrder` |
| C2 | سفارش هدیهٔ سازمانی | انتخاب هدیه → ثبت سفارش برای کارمند → وضعیت «در انتظار» | همان تست |

## ۶. جریان‌های مشترک و زیرساختی

| # | جریان | توضیح | تست |
|---|---|---|---|
| S1 | سه پنل و سرویس مشترک | فروشنده در تب‌های هیچ نقشی نیست ولی برای هر سه نقش باز می‌شود | `UserFlowsEndToEndTest.navigationFlow_keepsExactlyThreePanelsAndASharedSellerService` |
| S2 | مهاجرت ۲→۳ | انتقال snapshot قدیمی JSON به جدول‌های نرمال‌شده | `Migration2To3Test` |
| S3 | مهاجرت ۳→۴ | افزودن `seller_name` با مقدار پیش‌فرض و حفظ داده‌های قبلی | `Migration3To4Test` |
| S4 | قالب‌بندی فارسی | ارقام فارسی، جداکنندهٔ هزارگان، تومان، تاریخ شمسی و یادآوری‌ها | `JalaliDateTest` و `OccasionDatesTest` |
| S5 | اسکرین‌شات‌ها | رندر ثابت صفحه‌ها با تاریخ `2026-12-04` | `ScreenshotTests` (Paparazzi) |

## ۷. اجرای تست‌ها

```bash
gradle testDebugUnitTest      # تست‌های واحد، جریان‌ها و مهاجرت Room
gradle verifyPaparazziDebug   # همان تست‌ها + مقایسهٔ تصاویر
```

در GitHub Actions، ورک‌فلوی `.github/workflows/build.yml` بعد از هر push به `main` این دو دستور را اجرا می‌کند و در صورت تغییر اسکرین‌شات، تصویر diff و گزارش تست را به‌عنوان artifact آپلود می‌کند.

## ۸. بررسی دستی سریع

1. با `user@smartgift.app` / `1234` وارد شوید.
2. منوی حساب → «ثبت هدیه توسط فروشنده».
3. یک هدیه با دستهٔ «گل و گیاه» و قیمت دلخواه ثبت کنید.
4. به تب فروشگاه برگردید؛ هدیه باید در فهرست باشد و با کد `FRIEND10` قیمت نهایی کاهش یابد.
5. با `admin@smartgift.app` / `admin123` وارد شوید؛ هدیه در تب «هدیه‌ها» دیده می‌شود.
6. با `company@smartgift.app` / `1234` وارد شوید؛ منوی حساب همچنان سرویس فروشنده را نشان می‌دهد.

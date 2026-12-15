# فلوهای اصلی Smart Gift Calendar

این سند فلوهای قابل تست محصول را تعریف می‌کند. هر فلو یک مسیر کاربری end-to-end است و باید با تست خودکار یا چک‌لیست دستی قابل تأیید باشد.

## ۱. فلوهای پنل کاربر

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| U1 | ورود و داشبورد | ورود با نقش کاربر → دیدن داشبورد → نمایش KPI و تولدهای نزدیک | `UserFlowsEndToEndTest.userFlow_signsInAndReachesTheDashboard` |
| U2 | ثبت تولد | رفتن به تقویم → افزودن تولد → نمایش در لیست | `UserFlowsEndToEndTest.userFlow_addsABirthdayAndSeesItInTheList` |
| U3 | سفارش هدیه | رفتن به فروشگاه → انتخاب هدیه → ثبت سفارش با گیرنده و کد تخفیف | `UserFlowsEndToEndTest.userFlow_placesAnOrderAndItShowsUpInAdmin` |
| U4 | دعوت دوست | رفتن به دعوت → ثبت نام دوست با کد دعوت → فعال شدن تخفیف دعوت | `UserFlowsEndToEndTest.userFlow_invitesAFriendAndUnlocksTheDiscount` |

## ۲. فلوهای پنل ادمین

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| A1 | ورود ادمین | ورود با نقش ادمین → مشاهده KPIها و سفارش‌ها | `UserFlowsEndToEndTest.adminFlow_seesOrdersAndCatalogueKpis` |
| A2 | افزودن و ویرایش سفارش | سفارش در انتخاب → در حال پردازش → ارسال → تحویل | `UserFlowsEndToEndTest.adminFlow_managesTheCatalogueAndOrderStatus` |
| A3 | ساخت کد تخفیف | تعریف و بازبینی انتخاب → رد کد تکراری و منقضی | `AppRepositoryTest.duplicateDiscountCodeIsRejected` و `expiredCodeIsIgnored` |
| A4 | غیرفعال‌کردن محصول هر فروشنده | مدیر می‌تواند محصول هر فروشنده را غیرفعال کند | `SellerRoleFlowsTest.userAndCompanyCannotCreateOrEditProductsAndTheAdminCanDeactivateAny` |

## ۳. فلوهای پنل سازمان

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| C1 | ثبت مناسبت کارمند | نام کارمند، نوع مناسبت و تاریخ → نمایش در فهرست سازمان | `UserFlowsEndToEndTest.companyFlow_addsAnEmployeeEventAndPlacesAnOrder` |
| C2 | سفارش هدیه سازمانی | انتخاب هدیه → ثبت سفارش برای کارمند → وضعیت «در انتخاب» | دستی |

## ۴. فلوهای پنل فروشنده

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| S1 | داشبورد فروشنده | تعداد محصولات من، فعال، سفارش‌های محصولات من و جمع فروش | `ScreenshotTests.sellerScreen` |
| S2 | افزودن محصول | نام، توضیحات، قیمت تومانی (با ارقام فارسی)، دسته، عکس → نمایش در فروشگاه | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` |
| S3 | ویرایش محصول خود | فقط صاحب محصول می‌تواند ویرایش کند | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` |
| S4 | غیرفعال‌کردن محصول | محصول از فروشگاه و فهرست «محصول‌های من» خارج می‌شود | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` |
| S5 | سفارش‌های محصولات من | فروشنده فقط سفارش‌های شامل محصول خودش را می‌بیند | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` |
| S6 | مهاجرت فروشنده ۵→۶ | افزودن `seller_id`، انتساب هدیه‌های موجود به فروشنده نمایشی، ساخت حساب فروشنده در صورت نبود، و حفظ داده‌های کاربر | `Migration5To6Test` |
| S7 | بارگذاری عکس | Photo Picker → کپی در فضای خصوصی به JPEG → مسیر در `image_url` | `SellerProductPersistenceTest.productAndItsPhotoPathComeBackWithTheOwner` |
| S8 | ماندگاری محصول و عکس | ساخت دوباره‌ی مخزن از همان دیتابیس → همان نام، عکس و فروشنده | `SellerRoleFlowsTest.productAndImageSurviveARebuiltRepository` و `SellerProductPersistenceTest` |

### دسترسی در لایه‌ی مخزن

| قاعده | خطای برگردانده‌شده | تست |
|---|---|---|
| نقش غیر فروشنده/ادمین محصول می‌سازد | `GiftAccessError.NOT_A_SELLER` | `SellerRoleFlowsTest.userAndCompanyCannotCreateOrEditProductsAndTheAdminCanDeactivateAny` |
| فروشنده محصول دیگری را ویرایش یا غیرفعال می‌کند | `GiftAccessError.NOT_THE_OWNER` | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` |
| فروشنده وضعیت سفارش محصول دیگری را تغییر می‌دهد | `false` | `SellerRoleFlowsTest.sellerCannotAdvanceAnOrderOfAnotherSeller` |
| مدیر هر محصول را غیرفعال می‌کند | — | `sellerCannotEditAnotherSellersProduct` و تست مدیر |

## ۵. فلوهای مشترک و زیرساختی

| # | سناریو | توضیح | تست |
|---|---|---|---|
| S1 | سه پنل و سرویس مشترک | فروشنده در تب‌های پنل نقش نیست ولی برای هر سه نقش باز می‌شود | `UserFlowsEndToEndTest.navigationFlow_keepsExactlyThreePanelsAndASharedSellerService` |
| S2 | مهاجرت ۲→۳ | انتقال snapshot قدیمی JSON به جدول‌های نرمال‌شده | `Migration2To3Test` |
| S3 | مهاجرت ۳→۴ | افزودن `seller_name` با مقدار پیش‌فرض و حفظ داده‌های قبلی | `Migration3To4Test` |
| S4 | تاریخ‌گذاری فارسی | تبدیل ارقام، محاسبه روزهای باقی‌مانده، امروز شمسی و یادآوری‌ها | `JalaliDateTest` و `OccasionDatesTest` |
| S5 | اسکرین‌شات‌ها | رندر ثابت صفحات با تاریخ `2026-12-04` | `ScreenshotTests` (Paparazzi) |
| S6 | مهاجرت ۴→۵ | افزودن `owner_id` به جدول‌های شخصی و انتساب داده‌های قدیمی به قدیمی‌ترین حساب | `Migration4To5Test` |
| S7 | جداسازی داده‌های حساب‌ها | جابه‌جایی پروفایل، دعوت‌ها، سفارش‌ها و داده‌های سازمانی هر حساب بین حساب‌ها | `PerUserDataIsolationTest` |
| S8 | مهاجرت ۵→۶ فروشنده | افزودن `seller_id` به gifts، ساخت حساب فروشنده نمایشی در صورت نبود، و انتساب هدیه‌های موجود به فروشنده نمایشی بدون دست‌زدن به داده‌های کاربر | `Migration5To6Test` |
| S9 | نقش فروشنده و جداسازی پنل | مسیر seller فقط برای نقش SELLER باز است و هر نقش به پنل خودش می‌رود | `SellerRoleFlowsTest.everyRoleKeepsItsOwnPanelAndTheSellerRouteIsClosedToTheOthers` |

## ۶. جداسازی داده‌ی هر حساب

هر حساب واردشده یک مخزن محلی خودش دارد: `AppRepositoryFactory.forUser` برای هر `SessionUser` یک `RoomPanelStateStore` با `owner_id` همان حساب می‌سازد. بنابراین با عوض کردن حساب، پروفایل، لینک دعوت، ثبت‌نام دعوت، سفارش‌ها و رویدادهای سازمانی حساب قبلی نمایش داده نمی‌شود.

| داده | مالک | دید ادمین |
|---|---|---|
| تولدها و پروفایل | صاحب حساب | فقط داده‌ی خودش |
| لینک دعوت و ثبت مهمان | صاحب یک دعوت | فقط داده‌ی خودش |
| سفارش‌های کاربر و شرکت | همان حساب سفارش‌دهنده | همه‌ی سفارش‌ها برای تغییر وضعیت |
| رویدادهای سازمانی | حساب شرکت | فقط داده‌ی خودش |
| کاتالوگ هدیه و کدهای تخفیف | مشترک بین همه | مشترک |

ادمین هنگام تغییر وضعیت سفارش‌های موجود را بازنویسی نمی‌کند و سفارش یک حساب را به حساب دیگری منتقل نمی‌کند. کدهای حذف‌شده از کاتالوگ به‌جای پاک شدن غیرفعال می‌شوند تا تاریخچه سفارش‌ها معتبر بماند.

قاعده دید فروشنده: کاتالوگ هدیه‌ها سراسری است (بدون `owner_id`) اما هر ردیف `seller_id` دارد و فروشنده فقط محصول خودش را ویرایش می‌کند. فروشنده سفارش‌های همه کاربران را می‌بیند فقط اگر شامل محصول خودش باشند و فقط همان سفارش‌ها را می‌تواند جلو ببرد؛ این دید از طریق کوئری مشخص مخزن/DAO (`getBySellerProductOwner`) فراهم می‌شود و تقویم/پروفایل/ثبت‌نام‌های سایر کاربران برای فروشنده قابل مشاهده نیست.

## ۷. اجرای تست‌ها

```powershell
.\gradlew.bat test
.\gradlew.bat testDebugUnitTest
.\gradlew.bat verifyPaparazziDebug
.\gradlew.bat recordPaparazziDebug
```

## ۸. چک‌لیست دستی قبل از انتشار

1. با نقش کاربر وارد شو، یک تولد اضافه کن، یک سفارش ثبت کن.
2. با `seller@smartgift.app` / `1234` وارد شو.
3. در پنل فروشنده یک محصول با عکس اضافه کن و ببین در فروشگاه کاربر دیده می‌شود.
4. با نقش ادمین وارد شو و وضعیت همان سفارش را جلو ببر.
5. با نقش شرکت وارد شو و یک مناسبت ثبت کن.
6. با دو حساب کاربر مختلف وارد شو و مطمئن شو تولد/سفارش/دعوت یکی در دیگری دیده نمی‌شود.
7. خروج و ورود دوباره را امتحان کن.
8. اسکرین‌شات‌ها را با `verifyPaparazziDebug` بررسی کن.

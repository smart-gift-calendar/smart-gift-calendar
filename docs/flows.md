# فلوهای اصلی Smart Gift Calendar

این سند فلوهای قابل تست محصول را تعریف می‌کند. هر فلو یک مسیر کاربری end-to-end است و باید با تست خودکار یا چک‌لیست دستی قابل تأیید باشد.

اپ دقیقاً **سه پنل اصلی** دارد: پنل کاربری (`USER`)، پنل مدیریت فروشگاه (`ADMIN`) و پنل سازمان (`COMPANY`). فروشندگی یک **سرویس مشترک** است که از منوی حساب هر سه پنل باز می‌شود و پنل چهارم یا تب نوار پایین نیست. نقش و حساب آزمایشی `SELLER` برای سازگاری حفظ شده‌اند. این نقش از پوستهٔ `USER` استفاده می‌کند، خانهٔ آن داشبورد است و سرویس فروشنده از منوی حساب باز می‌شود. مسیر `seller` مربوط به سرویس فروشنده است.

## ۱. فلوهای پنل کاربر

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| U1 | ورود و داشبورد | ورود با نقش کاربر → دیدن داشبورد → نمایش KPI و مناسبت‌های نزدیک | `ScreenshotTests.dashboardUser` و `ScreenshotTests.mainScaffoldUser` (رندر)؛ ورود دستی |
| U2 | ثبت و حذف تولد | رفتن به تقویم → افزودن تولد → نمایش در لیست → حذف با تأیید | `UserFlowsEndToEndTest.userFlow_addsAndDeletesABirthday`، `AppRepositoryTest.addingABirthdayKeepsTheListSortedForDisplay` و `deletingABirthdayRemovesIt` |
| U3 | سفارش هدیه | رفتن به فروشگاه → انتخاب هدیه → ثبت سفارش با گیرنده و کد تخفیف | `UserFlowsEndToEndTest.sellerFlow_listsAFlowerOrdersItAndTracksDelivery`، `AppRepositoryTest.validCodeReducesTheOrderTotal`، `unknownCodeChargesTheFullPrice` و `expiredCodeIsIgnored` |
| U4 | دعوت دوست | رفتن به دعوت → ثبت نام دوست با کد دعوت → فعال شدن تخفیف دعوت و جلوگیری از ثبت تکراری | `UserFlowsEndToEndTest.inviteFlow_registersAFriendOnlyOnce`، `AppRepositoryTest.inviteRegistersTheFriendAndEnablesTheDiscount` و `wrongInviteCodeAddsNothing` |
| U5 | سرویس فروشنده از منوی حساب | باز کردن «ثبت هدیه توسط فروشنده» از منوی حساب → ساخت محصول با مالکیت حساب فعال | `UserFlowsEndToEndTest.sharedSellerService_givesEveryMainRoleAnOwnedProduct` و `SellerRoleFlowsTest.everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` |

## ۲. فلوهای پنل ادمین

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| A1 | ورود ادمین و داشبورد | ورود با نقش ادمین → مشاهده KPIها و سفارش‌ها | `ScreenshotTests.dashboardAdmin` و `ScreenshotTests.mainScaffoldAdmin` (رندر)؛ ورود دستی |
| A2 | مدیریت کاتالوگ و وضعیت سفارش | افزودن/ویرایش هدیه کاتالوگ → تغییر وضعیت سفارش → غیرفعال‌کردن هدیه | `UserFlowsEndToEndTest.adminFlow_managesTheCatalogueAndOrderStatus` |
| A3 | کد تخفیف | تعریف کد جدید → رد کد تکراری و منقضی | `AppRepositoryTest.duplicateDiscountCodeIsRejected` و `expiredCodeIsIgnored` |
| A4 | غیرفعال‌کردن محصول فروشنده و حفظ تاریخچه | مدیر محصول هر حساب را غیرفعال می‌کند و سفارش‌های قبلی خوانا می‌مانند | `RoomPanelStateStoreTest.adminCanDeactivateProductAndOrderHistoryRemainsReadable` و `SellerRoleFlowsTest.everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` |
| A5 | تغییر وضعیت همه سفارش‌ها بدون تغییر مالکیت | ادمین وضعیت سفارش هر حساب را جلو می‌برد، اما مالک سفارش عوض نمی‌شود | `PerUserDataIsolationTest.ordersAreOwnedByTheirAccountAndTheAdminCanAdvanceThem` |

## ۳. فلوهای پنل سازمان

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| C1 | ثبت مناسبت کارمند و سفارش سازمانی | نام کارمند، نوع مناسبت و تاریخ → نمایش در فهرست سازمان → ثبت سفارش سازمانی با وضعیت «در انتخاب» | `UserFlowsEndToEndTest.companyFlow_addsAnEmployeeEventAndPlacesAnOrder` |
| C2 | جداسازی داده سازمانی | رویدادها و سفارش‌های سازمانی فقط برای همان حساب سازمان دیده می‌شوند | `PerUserDataIsolationTest.companyEventsAndCompanyOrdersStayWithTheCompanyAccount` |
| C3 | سرویس فروشنده از منوی حساب سازمان | باز کردن سرویس فروشنده از منوی حساب سازمان و ساخت محصول با مالکیت همان حساب | `UserFlowsEndToEndTest.sharedSellerService_givesEveryMainRoleAnOwnedProduct` و `SellerRoleFlowsTest.everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` |

## ۴. فلوهای سرویس مشترک فروشنده (نه پنل چهارم)

سرویس فروشنده از منوی سه‌نقطهٔ حساب در هر سه پنل اصلی باز می‌شود. `SellerViewModel` همیشه `sellerService = true` می‌فرستد و محصولات را با `seller_id` حساب فعال می‌سازد. نقش حفظ‌شده `SELLER` هم از پوستهٔ `USER` استفاده می‌کند و خانهٔ آن داشبورد است؛ سرویس فروشنده از منوی حساب باز می‌شود. پوستهٔ اصلی `SELLER` مشابه `USER` است و داشبورد آن مانند کاربر رفتار می‌کند، اما هویت و نقش `SELLER` حفظ می‌شود. فروشنده فقط محصولات و سفارش‌های مرتبط با محصولات خودش را مدیریت می‌کند و اختیارات `ADMIN` و `COMPANY` تغییر نکرده‌اند.

| # | سناریو | قدم‌های اصلی | تست |
|---|---|---|---|
| S1 | داشبورد سرویس فروشنده | تعداد محصولات من، فعال، سفارش‌های محصولات من و جمع فروش | `SellerRoleFlowsTest.sellerDashboardCountsReflectOnlyOwnRealOrdersAndProducts` و `ScreenshotTests.sellerScreen` |
| S2 | افزودن محصول | نام، توضیحات، قیمت تومانی (با ارقام فارسی)، دسته، عکس → نمایش در فروشگاه | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` و `UserFlowsEndToEndTest.sellerFlow_listsAFlowerOrdersItAndTracksDelivery` |
| S3 | ویرایش و غیرفعال‌کردن محصول خود | فقط صاحب محصول می‌تواند ویرایش یا غیرفعال کند؛ Snapshot قدیمی محصول دیگری را غیرفعال نمی‌کند | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct`، `RoomPanelStateStoreTest.sellerSaveDoesNotDeactivateAnotherSellersActiveProduct`، `staleOrderSnapshotDoesNotDeactivateAnotherSellersActiveProduct` و `sellerSaveDoesNotDeactivateNullSellerPublicProduct` |
| S4 | سفارش‌های محصولات من | فروشنده فقط سفارش‌های شامل محصول خودش را می‌بیند و فقط همان‌ها را جلو می‌برد | `SellerRoleFlowsTest.sellerSeesOnlyOwnProductOrdersAcrossUsersAndDataPersists` و `sellerCannotAdvanceAnOrderOfAnotherSeller` |
| S5 | مهاجرت فروشنده ۵→۶ | افزودن `seller_id`، انتساب هدیه‌های موجود به فروشنده نمایشی، ساخت حساب فروشنده در صورت نبود، و حفظ داده‌های کاربر | `Migration5To6Test.existingGiftsGetTheDemoSellerAndTheSellerAccountAppears` |
| S6 | بارگذاری عکس | Photo Picker → کپی در فضای خصوصی به JPEG → مسیر در `image_url` | `SellerProductPersistenceTest.productAndItsPhotoPathComeBackWithTheOwner` |
| S7 | ماندگاری محصول و عکس | ساخت دوباره‌ی مخزن از همان دیتابیس → همان نام، عکس و فروشنده | `SellerRoleFlowsTest.productAndImageSurviveARebuiltRepository` و `UserFlowsEndToEndTest.persistenceFlow_restoresSellerListingsAfterRestart` |
| S8 | سه پنل و سرویس مشترک | مسیر `seller` در تب‌های هیچ نقشی نیست، برای همه نقش‌ها از منو باز است و نقش `SELLER` از همان تب‌های اصلی `USER` استفاده می‌کند و خانه آن `dashboard` است؛ مسیر `seller` برای دسترسی به سرویس مشترک فروشنده استفاده می‌شود | `UserFlowsEndToEndTest.navigationFlow_keepsExactlyThreePanelsAndASharedSellerService` و `SellerRoleFlowsTest.everyRoleUsesThreePanelsAndTheSharedSellerService` |

### دسترسی در لایه‌ی مخزن

| قاعده | نتیجه | تست |
|---|---|---|
| `addGift` با `sellerService = false` توسط غیر ADMIN | `GiftAccessError.NOT_A_SELLER` | بدون تست مستقیم؛ UI همیشه از `sellerService = true` استفاده می‌کند |
| `addGift` با `sellerService = true` توسط هر حساب | محصول با `sellerId` و `sellerName` همان حساب ساخته می‌شود | `UserFlowsEndToEndTest.sharedSellerService_givesEveryMainRoleAnOwnedProduct` و `SellerRoleFlowsTest.everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` |
| ویرایش یا غیرفعال‌کردن محصول دیگری با `sellerService = true` | `GiftAccessError.NOT_THE_OWNER` | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` و `everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` |
| تغییر وضعیت سفارش محصول دیگری با `sellerService = true` | `false` | `SellerRoleFlowsTest.sellerCannotAdvanceAnOrderOfAnotherSeller` |
| مدیر با `sellerService = false` | مدیریت هر محصول کاتالوگ (از جمله محصول سایر حساب‌ها) | `SellerRoleFlowsTest.everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` و `RoomPanelStateStoreTest.adminCanDeactivateProductAndOrderHistoryRemainsReadable` |
| مدیر با `sellerService = true` | فقط محصول متعلق به حساب خودش را مدیریت می‌کند | `SellerRoleFlowsTest.everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` |

## ۵. فلوهای مشترک، ماندگاری و زیرساختی

| # | سناریو | توضیح | تست |
|---|---|---|---|
| F1 | سه پنل و سرویس مشترک | فروشنده در تب‌های پنل هیچ نقشی نیست ولی برای همه نقش‌ها از منو باز می‌شود | `UserFlowsEndToEndTest.navigationFlow_keepsExactlyThreePanelsAndASharedSellerService` و `SellerRoleFlowsTest.everyRoleUsesThreePanelsAndTheSharedSellerService` |
| F2 | مهاجرت ۲→۳ | انتقال snapshot قدیمی JSON به جدول‌های نرمال‌شده | `Migration2To3Test.snapshotIsMovedIntoTheNormalizedTables` |
| F3 | مهاجرت ۳→۴ | افزودن `seller_name` با مقدار پیش‌فرض و حفظ داده‌های قبلی | `Migration3To4Test.existingGiftsGetTheDefaultSellerName` |
| F4 | تاریخ‌گذاری فارسی | تبدیل ارقام، محاسبه روزهای باقی‌مانده، امروز شمسی و یادآوری‌ها | `JalaliDateTest` و `OccasionDatesTest` |
| F5 | اسکرین‌شات‌ها | رندر ثابت صفحات با تاریخ `2026-12-04` | `ScreenshotTests` (Paparazzi) |
| F6 | مهاجرت ۴→۵ | افزودن `owner_id` به جدول‌های شخصی و انتساب داده‌های قدیمی به قدیمی‌ترین حساب | `Migration4To5Test.existingPanelRowsAreAssignedToTheOldestUser` |
| F7 | جداسازی داده‌های حساب‌ها | جابه‌جایی پروفایل، دعوت‌ها، سفارش‌ها و داده‌های سازمانی هر حساب بین حساب‌ها | `PerUserDataIsolationTest.birthdaysAndProfileAreIsolatedBetweenAccounts`، `ordersAreOwnedByTheirAccountAndTheAdminCanAdvanceThem`، `companyEventsAndCompanyOrdersStayWithTheCompanyAccount` و `perAccountDataSurvivesRecreationAndAccountSwitches` |
| F8 | مهاجرت ۵→۶ فروشنده | افزودن `seller_id` به gifts، ساخت حساب فروشنده نمایشی در صورت نبود، و انتساب هدیه‌های موجود به فروشنده نمایشی بدون دست‌زدن به داده‌های کاربر | `Migration5To6Test.existingGiftsGetTheDemoSellerAndTheSellerAccountAppears` |
| F9 | import سفارش‌های Legacy | سفارش بدون مالک به قدیمی‌ترین حساب نسبت داده می‌شود، `ownerId` مدل برگشتی هم پر می‌شود و حساب دوم داده تکراری نمی‌گیرد | `RoomPanelStateStoreTest.legacyImportNormalizesOrderOwnerAndDoesNotDuplicateForAnotherAccount` |
| F10 | خطای بارگذاری و Retry | خطای Load پنهان نمی‌شود و Retry داده ذخیره‌شده را برمی‌گرداند | `AppRepositoryTest.loadFailureIsExposedAndRetryRestoresSavedState` |
| F11 | خطای ذخیره و Retry | خطای Save گزارش می‌شود و Retry آخرین Snapshot حافظه را بدون بارگذاری دوباره Room ذخیره می‌کند | `AppRepositoryTest.failedSaveIsExposedAndRetrySavesLatestMemoryWithoutReloading` و `RoomPanelStateStoreTest.saveFailureIsReportedInsteadOfBeingSwallowed` |
| F12 | محافظت از ذخیره ذخیره‌نشده | `refresh()` داده ذخیره‌نشده/ناموفق را با داده قدیمی Room بازنویسی نمی‌کند | `AppRepositoryTest.refreshDoesNotOverwriteAFailedLocalSave` |
| F13 | ترتیب نتیجه ذخیره‌ها | نتیجه ذخیره قدیمی‌تر وضعیت ذخیره جدیدتر را خراب نمی‌کند و خطای ذخیره جدیدتر دیده می‌شود | `RoomPanelStateStoreTest.newerSuccessfulSaveIsNotOverriddenByOlderFailure` و `failedNewerSaveIsVisibleAfterOlderQueuedSave` |
| F14 | عدم ایجاد داده تکراری | seed و ذخیره دوباره کاتالوگ/کد تخفیف ردیف تکراری نمی‌سازد | `RoomPanelStateStoreTest.seedStateIsStoredOnceAndReusedWithoutDuplicateSharedRows` |

## ۶. جداسازی داده‌ی هر حساب

هر حساب واردشده یک مخزن محلی خودش دارد: `AppRepositoryFactory.forUser` برای هر `SessionUser` یک `RoomPanelStateStore` با `owner_id` همان حساب و `sellerId = user.id` می‌سازد. بنابراین با عوض کردن حساب، پروفایل، لینک دعوت، ثبت‌نام دعوت، سفارش‌ها و رویدادهای سازمانی حساب قبلی نمایش داده نمی‌شود.

| داده | مالک | دید ادمین | دید سرویس فروشنده |
|---|---|---|---|
| تولدها و پروفایل | صاحب حساب (`owner_id`) | فقط داده‌ی خودش | فقط داده‌ی خودش |
| لینک دعوت و ثبت مهمان | صاحب یک دعوت (`owner_id`) | فقط داده‌ی خودش | فقط داده‌ی خودش |
| سفارش‌های کاربر و شرکت | حساب سفارش‌دهنده (`orders.owner_id`) | همه‌ی سفارش‌ها برای تغییر وضعیت | سفارش‌های خودش + سفارش‌های محصولات خودش |
| رویدادهای سازمانی | حساب شرکت (`owner_id`) | فقط داده‌ی خودش | فقط داده‌ی خودش |
| محصولات | حساب فروشنده (`gifts.seller_id`؛ `null` برای کاتالوگ داخلی) | همه | فقط محصولات خودش |
| کاتالوگ هدیه و کدهای تخفیف | مشترک بین همه | مشترک | مشترک (فقط خواندن/استفاده) |

- `InMemoryAppRepository.placeOrder` و `placeCompanyOrder` مقدار `ownerId = accountId` را از حساب فعال می‌گیرند.
- `DashboardViewModel` و `CompanyViewModel` فقط سفارش‌هایی را نمایش می‌دهند که `ownerId == accountId` است؛ fallback قدیمی `ownerId == null` حذف شده است.
- سفارش‌های Legacy هنگام import از SharedPreferences به قدیمی‌ترین حساب نسبت داده می‌شوند و مدل برگشتی `load()` نیز `ownerId` همان حساب را دارد.
- ادمین هنگام تغییر وضعیت سفارش‌های موجود را بازنویسی نمی‌کند و سفارش یک حساب را به حساب دیگری منتقل نمی‌کند. کدهای حذف‌شده از کاتالوگ به‌جای پاک شدن غیرفعال می‌شوند تا تاریخچه سفارش‌ها معتبر بماند.
- قاعده دید سرویس فروشنده: کاتالوگ هدیه‌ها سراسری است اما هر ردیف `seller_id` دارد و هر حساب فقط محصول خودش را ویرایش یا غیرفعال می‌کند. سفارش‌های محصولات خودش از طریق کوئری `getBySellerProductOwner` خوانده می‌شوند و تقویم/پروفایل/ثبت‌نام‌های سایر کاربران قابل مشاهده نیست.

## ۷. اجرای تست‌ها

```powershell
.\gradlew.bat test
.\gradlew.bat testDebugUnitTest
.\gradlew.bat verifyPaparazziDebug
.\gradlew.bat recordPaparazziDebug
```

## ۸. چک‌لیست دستی قبل از انتشار

1. با نقش کاربر وارد شو، یک تولد اضافه/حذف کن و یک سفارش ثبت کن.
2. از منوی حساب کاربر «ثبت هدیه توسط فروشنده» را باز کن، یک محصول با عکس اضافه کن و ببین در فروشگاه و کاتالوگ مدیر دیده می‌شود.
3. با نقش ادمین وارد شو، محصول را ببین، وضعیت همان سفارش را جلو ببر و محصول را غیرفعال کن؛ سفارش قبلی باید خوانا بماند.
4. با نقش شرکت وارد شو، یک مناسبت ثبت کن، سفارش سازمانی ثبت کن و از منوی حساب محصول بساز.
5. با حساب حفظ‌شده `seller@smartgift.app` / `1234` وارد شو؛ باید پوستهٔ `USER` و داشبورد را ببیند و سرویس فروشنده را از منوی حساب باز کند.
6. با دو حساب کاربر مختلف وارد شو و مطمئن شو تولد/سفارش/دعوت یکی در دیگری دیده نمی‌شود و هر حساب فقط محصول خودش را ویرایش می‌کند.
7. خطای بارگذاری/ذخیره را بررسی کن: خطای Load باید صفحه خطا با «تلاش مجدد» نشان دهد (نه داده نمایشی) و خطای Save باید اعلان با «تلاش مجدد» نشان دهد؛ Retry باید آخرین وضعیت حافظه را ذخیره کند.
8. خروج و ورود دوباره را امتحان کن و ماندگاری داده‌ها را ببین.
9. اسکرین‌شات‌ها را با `verifyPaparazziDebug` بررسی کن.

# نقش‌ها، پنل‌ها و ماتریس دسترسی (RBAC)

این سند رفتار واقعی کد فعلی را برای نقش‌ها، سه پنل اصلی و سرویس مشترک فروشندگی توصیف می‌کند.

## ۱. خلاصه تصمیم فعلی

- اپ دقیقاً **سه پنل اصلی** دارد: پنل کاربری (`USER`)، پنل مدیریت فروشگاه (`ADMIN`) و پنل سازمان (`COMPANY`).
- فروشندگی یک **سرویس مشترک** است که از منوی حساب کاربری هر سه پنل اصلی باز می‌شود؛ نه یک پنل چهارم و نه یک تب در نوار پایین.
- نقش `SELLER` و حساب آزمایشی `seller@smartgift.app` / `1234` برای سازگاری حفظ شده‌اند. این نقش در نوار پایین هیچ تبی ندارد (`tabsFor(SELLER)` خالی است) و مسیر خانه‌اش مستقیماً صفحه سرویس فروشنده است؛ بنابراین پنل چهارمی به سه پنل اصلی اضافه نمی‌کند.
- داده‌های شخصی هر حساب با `owner_id` جدا می‌شوند و مالکیت محصول با `gifts.seller_id` و مالکیت سفارش با `orders.owner_id` مشخص می‌شود.

## ۲. نقش‌های واقعی در کد

| نقش در `UserRole` | مقدار `users.role` | حساب نمایشی | تب‌های نوار پایین | مسیر خانه |
|---|---|---|---|---|
| `USER` | `user` | `user@smartgift.app` / `1234` | `dashboard`, `calendar`, `shop`, `invite` | `dashboard` |
| `ADMIN` | `admin` | `admin@smartgift.app` / `admin123` | `dashboard`, `admin` | `dashboard` |
| `COMPANY` | `company` | `company@smartgift.app` / `1234` | `dashboard`, `company` | `dashboard` |
| `SELLER` (حفظ‌شده) | `seller` | `seller@smartgift.app` / `1234` | بدون تب | `seller` |

شواهد کد:

- `UserRole` در `AuthRepository.kt` چهار مقدار دارد و `canUseSellerService()` برای همه آن‌ها `true` است.
- `AppDestinations.tabsFor` برای سه پنل اصلی تب‌های جدول بالا و برای `SELLER` لیست خالی برمی‌گرداند.
- `AppDestinations.canOpenSeller(role)` از `canUseSellerService()` استفاده می‌کند و برای همه نقش‌ها باز است؛ مسیر `seller` در `tabsFor` هیچ نقشی نیست.
- `MainScaffold` مسیر `seller` را با `AppDestinations.canOpenSeller` محافظت می‌کند و گزینه سرویس فروشنده را در منوی حساب هر نقش نمایش می‌دهد. متد بلااستفاده `canAccessSellerPanel()` حذف شده است.
- `LoginScreen` چهار دکمه نمایشی برای چهار حساب seed‌شده دارد؛ `DatabaseSeeder` هر چهار حساب را یک‌بار و به‌صورت idempotent می‌سازد.

## ۳. ماتریس دسترسی پنل‌ها

راهنما: ✓ مجاز، — غیرمجاز.

| مسیر یا بخش | USER | ADMIN | COMPANY | SELLER (حفظ‌شده) |
|---|---|---|---|---|
| پنل کاربری (تقویم/فروشگاه/دعوت) | ✓ | — | — | — |
| پنل مدیریت فروشگاه | — | ✓ | — | — |
| پنل سازمان | — | — | ✓ | — |
| داشبورد پنل خود | ✓ | ✓ | ✓ | — |
| سرویس فروشنده از منوی حساب | ✓ | ✓ | ✓ | ✓ |
| صفحه سرویس فروشنده به‌صورت مسیر مستقیم | ✓ (از منو) | ✓ (از منو) | ✓ (از منو) | ✓ (مسیر خانه) |

`MainScaffold` پیش از باز کردن مسیرهای مدیریتی و سازمانی دوباره نقش را با `canAccessAdminPanel()` و `canAccessCompanyPanel()` بررسی می‌کند و در غیر این صورت `AccessDenied` نشان می‌دهد.

## ۴. ماتریس دسترسی عملیات در Repository

راهنما:
- ✓ مجاز
- خ فقط داده‌های حساب خودش
- م فقط محصولات و سفارش‌های محصولات خودش (بر اساس `seller_id`)
- — غیرمجاز

| عملیات یا منبع | USER | ADMIN | COMPANY | سرویس فروشنده روی هر سه نقش | SELLER (حفظ‌شده) |
|---|---|---|---|---|---|
| ورود، خروج، بازیابی نشست | ✓ | ✓ | ✓ | — | ✓ |
| ثبت‌نام حساب جدید با نقش USER | ✓ (خروجی ثبت‌نام) | — | — | — | ✓ (خروجی ثبت‌نام) |
| مشاهده، افزودن و حذف تولد | خ | — | — | — | — |
| مشاهده کد دعوت شخصی و ثبت دوست با آن | خ | — | — | — | — |
| مشاهده کاتالوگ هدیه فعال | ✓ | ✓ | ✓ | ✓ | ✓ |
| ثبت سفارش شخصی | خ | — | — | — | — |
| ثبت سفارش سازمانی | — | — | خ | — | — |
| مشاهده سفارش‌های خود در داشبورد/پنل | خ | ✓ (همه) | خ | — | — |
| مشاهده سفارش‌های محصولات خود | م | ✓ (همه) | م | ✓ م | ✓ م |
| تغییر وضعیت سفارش | — (در UI) | ✓ (همه) | — (در UI) | ✓ م | ✓ م |
| افزودن هدیه به کاتالوگ داخلی (`sellerService = false`) | — | ✓ (`seller_id = null`) | — | — | — |
| افزودن محصول از سرویس فروشنده (`sellerService = true`) | ✓ (با `seller_id` خود) | ✓ (فقط با سرویس فروشنده) | ✓ (با `seller_id` خود) | ✓ | ✓ |
| ویرایش یا غیرفعال‌کردن هدیه با کاتالوگ مدیر | — | ✓ (همه) | — | — | — |
| ویرایش یا غیرفعال‌کردن محصول با سرویس فروشنده | — | ✓ م (برای محصول خودش) | — | ✓ م | ✓ م |
| ساخت کد تخفیف | — (در UI) | ✓ | — (در UI) | — | — |
| مشاهده و افزودن رویداد کارمند | — | — | خ | — | — |
| مشاهده تقویم یا پروفایل حساب دیگران | — | — | — | — | — |
| بازنشانی داده نمایشی از منوی حساب | ✓ | ✓ | ✓ | — | ✓ |

توضیح‌های مهم:

- در Repository، `addGift` فقط وقتی `NOT_A_SELLER` برمی‌گرداند که `actor.sellerService == false` و نقش `ADMIN` نباشد. `SellerViewModel` همیشه `sellerService = true` می‌فرستد، بنابراین هر حساب واردشده محصول خودش را با `sellerId` و نام خودش ثبت می‌کند.
- `updateGift` و `deactivateGift` با `sellerService = true` فقط محصولی را می‌پذیرند که `seller_id` آن برابر شناسه حساب فعال باشد؛ با `sellerService = false` فقط `ADMIN` اختیار کاتالوگ را دارد.
- `updateOrderStatus` برای `ADMIN` همه سفارش‌ها را می‌پذیرد و برای سرویس فروشنده فقط سفارش‌هایی را که هدیه‌شان متعلق به همان حساب است.
- Admin هنگام ذخیره فقط وضعیت سفارش‌های موجود را تغییر می‌دهد و مالکیت یا رکورد سفارش دیگران را حذف/منتقل نمی‌کند.
- `addDiscountCode` بررسی نقش در Repository ندارد؛ ساخت کد فقط از پنل ADMIN در UI در دسترس است.
- عملیات تقویم، دعوت، سفارش شخصی و سازمانی در Repository بررسی نقش ندارند و از طریق مخزن owner-scoped هر حساب فقط داده همان حساب را تغییر می‌دهند.
- بازنشانی داده نمایشی فعلاً برای همه نقش‌ها در منوی حساب فعال است.

## ۵. جداسازی داده و مالکیت سفارش

| داده | مالک | دید ADMIN | دید سرویس فروشنده |
|---|---|---|---|
| تولدها و پروفایل | صاحب حساب (`owner_id`) | فقط داده خودش | فقط داده خودش |
| دعوت و ثبت مهمان | صاحب حساب (`owner_id`) | فقط داده خودش | فقط داده خودش |
| رویداد سازمانی | حساب سازمان (`owner_id`) | فقط داده خودش | فقط داده خودش |
| سفارش‌ها | حساب ثبت‌کننده (`orders.owner_id`) | همه | سفارش‌های خودش + سفارش‌های محصولات خودش |
| محصولات | حساب فروشنده (`gifts.seller_id`؛ `null` برای کاتالوگ داخلی) | همه | فقط محصولات خودش |
| کد تخفیف | مشترک | همه | فقط خواندن/استفاده از کاتالوگ مشترک |

- `InMemoryAppRepository.placeOrder` و `placeCompanyOrder` مقدار `ownerId = accountId` را از حساب فعال می‌گیرند.
- `DashboardViewModel` و `CompanyViewModel` فقط سفارش‌هایی را نمایش می‌دهند که `ownerId == accountId` است؛ fallback قدیمی `ownerId == null` حذف شده است.
- سفارش‌های Legacy که هنگام import از SharedPreferences مالک ندارند، در `RoomPanelStateStore.load()` به قدیمی‌ترین حساب نسبت داده می‌شوند؛ هم ردیف Room با `owner_id` همان حساب ذخیره می‌شود و هم Snapshot برگشتی برای اولین بار `ownerId` همان حساب را دارد.
- `SellerViewModel` سفارش‌های محصولات خود را از طریق `RoomPanelStateStore` (کوئری `getBySellerProductOwner`) می‌بیند و در صفحه سرویس فروشنده نمایش می‌دهد و می‌شمارد؛ سفارش‌های خریداران دیگر که محصول این حساب را خریده‌اند در داشبورد/پنل آن خریدار یا ADMIN باقی می‌مانند، اما در داشبورد اصلی پنل حساب فروشنده (`DashboardViewModel`) به‌عنوان سفارش‌های خود آن حساب شمرده نمی‌شوند.

## ۶. مدیریت خطای ذخیره‌سازی و اثر آن بر دسترسی

- `PersistenceState` وضعیت‌های `Idle`، `Loading`، `Saving`، `Loaded`، `Saved` و `Failed(operation, cause)` را از هم جدا می‌کند.
- `CancellationException` در مسیرهای Room/Repository دوباره پرتاب می‌شود و بلعیده نمی‌شود.
- خطای `LOAD`/`LEGACY_IMPORT`/`SEED`: `MainScaffold` به‌جای نمایش داده نمایشی/fallback، صفحه خطای بارگذاری با دکمه «تلاش مجدد» نشان می‌دهد.
- خطای `SAVE`: `MainScaffold` اعلان خطای ذخیره با دکمه «تلاش مجدد» نمایش می‌دهد؛ Retry آخرین Snapshot حافظه را ذخیره می‌کند و داده قدیمی Room را جایگزین حافظه نمی‌کند.
- تا زمان Retry موفق، `refresh()` (مثلاً جابه‌جایی حساب) از بازنویسی Snapshot ذخیره‌نشده جلوگیری می‌کند. محدودیت: اگر Process پیش از Retry موفق بسته شود، تغییر ذخیره‌نشده از بین می‌رود.

## ۷. قواعد پذیرش تست فعلی

1. هر نقش فقط به پنل خودش دسترسی دارد؛ مسیرهای مدیریتی و سازمانی برای نقش اشتباه `AccessDenied` می‌دهند.
2. مسیر فروشنده در نوار پایین هیچ نقشی نیست و برای هر سه پنل اصلی از منوی حساب باز می‌شود (`SellerRoleFlowsTest.everyRoleUsesThreePanelsAndTheSharedSellerService` و `UserFlowsEndToEndTest.navigationFlow_keepsExactlyThreePanelsAndASharedSellerService`).
3. `USER`، `ADMIN` و `COMPANY` از سرویس فروشنده محصول با مالکیت خودشان می‌سازند و محصول دیگری را ویرایش/غیرفعال نمی‌کنند (`everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers` و `sharedSellerService_givesEveryMainRoleAnOwnedProduct`).
4. `ADMIN` اختیارات کاتالوگ و تغییر وضعیت همه سفارش‌ها را حفظ می‌کند، اما مالکیت یا رکورد سفارش دیگران را تغییر نمی‌دهد (`adminCanDeactivateProductAndOrderHistoryRemainsReadable` و `ordersAreOwnedByTheirAccountAndTheAdminCanAdvanceThem`).
5. سفارش‌های Legacy بدون مالک به قدیمی‌ترین حساب منتقل می‌شوند و در مدل برگشتی نیز `ownerId` معتبر دارند (`legacyImportNormalizesOrderOwnerAndDoesNotDuplicateForAnotherAccount`).
6. خطای ذخیره/بارگذاری پنهان نمی‌شود و Retry آخرین وضعیت حافظه را حفظ می‌کند (`saveFailureIsReportedInsteadOfBeingSwallowed`، `failedSaveIsExposedAndRetrySavesLatestMemoryWithoutReloading`، `loadFailureIsExposedAndRetryRestoresSavedState`).

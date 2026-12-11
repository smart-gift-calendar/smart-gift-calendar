# جریان‌های کاربری و نگاشت تست‌ها

این سند جریان‌های اصلی هر نقش را فهرست می‌کند و نشان می‌دهد هر جریان با کدام تست خودکار پوشش داده شده است. تست‌ها روی JVM اجرا می‌شوند و به امولاتور نیاز ندارند.

## ۱. چهار نقش و چهار پنل

| نقش | پنل | تب‌های نوار پایین |
|---|---|---|
| `USER` | پنل کاربری | داشبورد، تقویم، فروشگاه، دعوت |
| `ADMIN` | پنل مدیریت فروشگاه | داشبورد، پنل مدیریت |
| `COMPANY` | پنل سازمان | داشبورد، پنل سازمان |
| `SELLER` | پنل فروشنده | پنل فروشنده |

هر نقش فقط تب‌های خودش را می‌بیند و `AppDestinations.isTab` تنها مسیرهای همان نقش را باز می‌کند. مسیر `seller` فقط برای نقش `SELLER` است و برای سه نقش دیگر بسته است. تست `SellerRoleFlowsTest.everyRoleKeepsItsOwnPanelAndTheSellerRouteIsClosedToTheOthers` همین قاعده را قفل می‌کند.

حساب نمایشی فروشنده: `seller@smartgift.app` با رمز `1234`. دکمهٔ «فروشنده» در صفحهٔ ورود این حساب را پر می‌کند.

## ۲. جریان‌های کاربر عادی

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| U1 | ثبت و حذف مناسبت | افزودن تولد → مشاهده در تقویم → حذف با تأیید | `UserFlowsEndToEndTest.userFlow_addsAndDeletesABirthday` |
| U2 | مشاهدهٔ محصول فروشنده | محصول فروشنده در فروشگاه کاربر دیده می‌شود | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` |
| U3 | سفارش هدیه با تخفیف | انتخاب هدیه → انتخاب مقصد → کد `FRIEND10` → نمایش قیمت نهایی | `UserFlowsEndToEndTest.sellerFlow_listsAFlowerOrdersItAndTracksDelivery` |
| U4 | مشاهدهٔ تغییر وضعیت | فروشنده وضعیت را پیش می‌برد → کاربر همان وضعیت را می‌بیند | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` |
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
| A1 | مدیریت محصولات | افزودن محصول → ویرایش نام و قیمت → غیرفعال‌کردن | `UserFlowsEndToEndTest.adminFlow_managesTheCatalogueAndOrderStatus` |
| A2 | تغییر وضعیت سفارش | سفارش در انتظار → در حال پردازش → ارسال → تحویل | `UserFlowsEndToEndTest.adminFlow_managesTheCatalogueAndOrderStatus` |
| A3 | ساخت کد تخفیف | درصد و تاریخ انقضا → رد کد تکراری و منقضی | `AppRepositoryTest.duplicateDiscountCodeIsRejected` و `expiredCodeIsIgnored` |
| A4 | غیرفعال‌کردن محصول هر فروشنده | مدیر می‌تواند محصول هر فروشنده را غیرفعال کند | `SellerRoleFlowsTest.userAndCompanyCannotCreateOrEditProductsAndTheAdminCanDeactivateAny` |

## ۵. جریان پنل سازمان

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| C1 | ثبت مناسبت کارمند | نام کارمند، نوع مناسبت و تاریخ → نمایش در فهرست سازمان | `UserFlowsEndToEndTest.companyFlow_addsAnEmployeeEventAndPlacesAnOrder` |
| C2 | سفارش هدیهٔ سازمانی | انتخاب هدیه → ثبت سفارش برای کارمند → وضعیت «در انتظار» | همان تست |

## ۶. جریان پنل فروشنده

| # | جریان | گام‌های اصلی | تست |
|---|---|---|---|
| S1 | داشبورد فروشنده | تعداد محصولات من، فعال، سفارش‌های محصولات من و جمع فروش | `ScreenshotTests.sellerScreen` |
| S2 | افزودن محصول | نام، توضیح، قیمت تومانی (با ارقام فارسی)، دسته و عکس → نمایش در فروشگاه | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` |
| S3 | ویرایش محصول خود | فقط صاحب محصول می‌تواند ویرایش کند | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` |
| S4 | غیرفعال‌کردن محصول | محصول از فروشگاه و فهرست «محصول‌های من» خارج می‌شود | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` |
| S5 | سفارش‌های محصولات من | فروشنده فقط سفارش‌های شامل محصول خودش را می‌بیند | `SellerRoleFlowsTest.sellerProductIsOrderedAndTheStatusAdvances` |
| S6 | پیش‌بردن وضعیت | در انتظار → در حال پردازش → ارسال شده → تحویل شده | همان تست و `sellerCannotAdvanceAnOrderOfAnotherSeller` |
| S7 | بارگذاری عکس | Photo Picker → کوچک‌شدن تا ۱۰۲۴ پیکسل → JPEG در حافظهٔ خصوصی → مسیر در `image_url` | `SellerProductPersistenceTest.productAndItsPhotoPathComeBackWithTheOwner` |
| S8 | ماندگاری محصول و عکس | ساخت دوبارهٔ مخزن از همان ذخیره‌گاه → همان نام، عکس و فروشنده | `SellerRoleFlowsTest.productAndImageSurviveARebuiltRepository` و `SellerProductPersistenceTest` |

### دسترسی در لایهٔ مخزن

| قاعده | خطای برگشتی | تست |
|---|---|---|
| فقط فروشنده و مدیر محصول می‌سازند | `GiftAccessError.NOT_A_SELLER` | `SellerRoleFlowsTest.userAndCompanyCannotCreateOrEditProductsAndTheAdminCanDeactivateAny` |
| فروشنده فقط محصول خودش را ویرایش یا غیرفعال می‌کند | `GiftAccessError.NOT_THE_OWNER` | `SellerRoleFlowsTest.sellerCannotEditAnotherSellersProduct` |
| فروشنده فقط وضعیت سفارش محصول خودش را تغییر می‌دهد | `false` | `SellerRoleFlowsTest.sellerCannotAdvanceAnOrderOfAnotherSeller` |
| مدیر هر محصول را غیرفعال می‌کند | — | `sellerCannotEditAnotherSellersProduct` و تست مدیر |

## ۷. جریان‌های مشترک و زیرساختی

| # | جریان | توضیح | تست |
|---|---|---|---|
| S9 | چهار پنل و گارد ناوبری | مسیر فروشنده فقط برای `SELLER` باز است | `SellerRoleFlowsTest.everyRoleKeepsItsOwnPanelAndTheSellerRouteIsClosedToTheOthers` |
| S10 | مهاجرت ۲→۳ | انتقال snapshot قدیمی JSON به جدول‌های نرمال‌شده | `Migration2To3Test` |
| S11 | مهاجرت ۳→۴ | افزودن `seller_name` با مقدار پیش‌فرض و حفظ داده‌های قبلی | `Migration3To4Test` |
| S12 | مهاجرت ۴→۵ | افزودن `seller_id` با کلید خارجی، ساخت حساب فروشنده و نسبت‌دادن هدیه‌های موجود | `Migration4To5Test` |
| S13 | قالب‌بندی فارسی | ارقام فارسی، جداکنندهٔ هزارگان، تومان، تاریخ شمسی و یادآوری‌ها | `JalaliDateTest` و `OccasionDatesTest` |
| S14 | اسکرین‌شات‌ها | رندر ثابت صفحه‌ها با تاریخ `2026-12-04` | `ScreenshotTests` (Paparazzi) |

## ۸. اجرای تست‌ها

```bash
gradle testDebugUnitTest      # تست‌های واحد، جریان‌ها و مهاجرت Room
gradle verifyPaparazziDebug   # همان تست‌ها + مقایسهٔ تصاویر
```

در GitHub Actions، ورک‌فلوی `.github/workflows/build.yml` بعد از هر push به `main` این دو دستور را اجرا می‌کند و در صورت تغییر اسکرین‌شات، تصویر diff و گزارش تست را به‌عنوان artifact آپلود می‌کند.

## ۹. بررسی دستی سریع

1. با `user@smartgift.app` / `1234` وارد شوید و محصول تازهٔ فروشنده را در فروشگاه ببینید.
2. با `seller@smartgift.app` / `1234` وارد شوید.
3. در تب «محصول‌ها» یک محصول با عکس اضافه کنید.
4. با حساب کاربر سفارش بدهید؛ دوباره با فروشنده وارد شوید و در تب «سفارش‌ها» وضعیت را پیش ببرید.
5. با `admin@smartgift.app` / `admin123` وارد شوید؛ محصول در تب «هدیه‌ها» دیده می‌شود و قابل غیرفعال‌کردن است.
6. با `company@smartgift.app` / `1234` وارد شوید؛ پنل سازمان باز می‌شود و مسیر فروشنده بسته است.

# سند طراحی پایگاه داده — Smart Gift Calendar

## ۱. اطلاعات پایه و شمارش تأییدشده

| مورد | مقدار تأییدشده از کد |
|---|---|
| نام پایگاه داده | `smart_gift_calendar.db` |
| کتابخانه | Room 2.7.2 |
| نسخه فعلی | 6 |
| تعداد Entity و جدول | 12 |
| تعداد DAO | 12 |
| تعداد کلید خارجی | 14 |
| تعداد ایندکس | 17 (4 یکتا و 13 غیریکتا) |
| تعداد مهاجرت | 5 (`1→2`, `2→3`, `3→4`, `4→5`, `5→6`) |
| صدور طرح‌واره | `exportSchema = true`؛ مسیر تنظیم‌شده `app/schemas` |
| فایل‌های طرح‌واره در مخزن | وجود ندارد |
| ذخیره نشست | DataStore، خارج از Room |

این سند بر اساس کد فعلی نوشته شده است: Entityها، DAOها، `AppDatabase`، `PanelMappers`، `RoomPanelStateStore`، `DatabaseSeeder`، `LegacySnapshotImport` و `DemoData`.

جدول‌ها و ستون‌هایی که در کد وجود دارند اما در جریان فعلی برنامه پر نمی‌شوند، با وضعیت «بدون استفاده در جریان فعلی» مشخص شده‌اند. تصمیم‌های آینده در بخش ۱۳ با برچسب «پیشنهادی» آمده‌اند.

## ۲. اصول طراحی فعلی

- تاریخ‌ها در ستون‌های متنی به شکل ISO `yyyy-MM-dd` ذخیره می‌شوند.
- زمان‌ها به شکل epoch میلی‌ثانیه (`INTEGER`) ذخیره می‌شوند.
- مبلغ‌ها به تومان و به شکل `INTEGER` ذخیره می‌شوند.
- مقدارهای منطقی به شکل `INTEGER` با مقدار 0 یا 1 ذخیره می‌شوند.
- داده‌های شخصی هر حساب با `owner_id` از هم جدا می‌شوند.
- کاتالوگ هدیه و کدهای تخفیف بین حساب‌ها مشترک‌اند.
- هدیه حذف‌شده از کاتالوگ بایگانی می‌شود (`active = 0`) تا سفارش‌های قبلی معتبر بمانند.
- از نسخه 3 به بعد هیچ JSON در پایگاه داده نگهداری نمی‌شود.

## ۳. گروه‌بندی جدول‌ها

| گروه | جدول‌ها |
|---|---|
| هویت و پروفایل | `users`, `panel_profile` |
| تقویم شخصی و یادآوری | `persons`, `reminders` |
| دعوت | `invite_links`, `invite_registrations` |
| کاتالوگ، سفارش و تخفیف | `gifts`, `orders`, `discount_codes` |
| سازمان | `organizations`, `employees`, `company_events` |

## ۴. نمودار موجودیت-رابطه

```mermaid
erDiagram
    users ||--o{ persons : "owner_id (CASCADE)"
    persons ||--o{ reminders : "person_id (CASCADE)"
    users |o--o{ gifts : "seller_id (SET NULL)"
    users ||--o{ orders : "owner_id (CASCADE)"
    persons |o--o{ orders : "person_id (SET NULL)"
    gifts ||--o{ orders : "gift_id (RESTRICT)"
    discount_codes |o--o{ orders : "discount_code_id (SET NULL)"
    users |o--o{ discount_codes : "owner_id (SET NULL)"
    users ||--o{ company_events : "owner_id (CASCADE)"
    users ||--o{ invite_registrations : "owner_id (CASCADE)"
    users ||--o| panel_profile : "owner_id (CASCADE, UNIQUE)"
    users ||--o{ invite_links : "owner_id (CASCADE)"
    users ||--o{ organizations : "admin_user_id (CASCADE)"
    organizations ||--o{ employees : "organization_id (CASCADE)"
```

## ۵. داده‌نامه جدول‌ها

### ۵.۱ `users`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه حساب |
| `name` | TEXT | خیر | — | — | نام نمایشی |
| `email` | TEXT | خیر | — | یکتا | ایمیل ورود، نرمال‌شده کوچک |
| `password_hash` | TEXT | خیر | — | — | هش SHA-256 با نمک |
| `salt` | TEXT | خیر | — | — | نمک تصادفی 16 بایتی، هگز |
| `role` | TEXT | خیر | — | — | در کد فعلی: `user`, `admin`, `company`, `seller` |
| `created_at` | INTEGER | خیر | — | — | زمان ساخت، epoch میلی‌ثانیه |

ایندکس: `email` یکتا.

### ۵.۲ `panel_profile`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه ردیف |
| `owner_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، یکتا | صاحب پروفایل |
| `name` | TEXT | خیر | — | — | نام نمایشی پروفایل |
| `invite_code` | TEXT | خیر | — | — | کد دعوت شخصی، الگوی فعلی `GIFT<userId>` |
| `has_invite_discount` | INTEGER | خیر | — | — | فعال بودن تخفیف دعوت، 0 یا 1 |

### ۵.۳ `persons`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه مناسبت |
| `owner_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، ایندکس | صاحب تقویم |
| `name` | TEXT | خیر | — | — | نام شخص |
| `relation` | TEXT | خیر | — | — | `SELF`, `FAMILY`, `FRIEND` |
| `event_type` | TEXT | خیر | — | — | در نگاشت فعلی همیشه `BIRTHDAY` |
| `event_date` | TEXT | خیر | — | — | تاریخ ISO `yyyy-MM-dd` |
| `note` | TEXT | خیر | مقدار مدل: `''` | — | یادداشت؛ DEFAULT در Entity تعریف نشده |

### ۵.۴ `reminders`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه یادآوری |
| `person_id` | INTEGER | خیر | — | FK → `persons.id` (CASCADE)، ایندکس | مناسبت مرتبط |
| `send_at` | INTEGER | خیر | — | — | زمان ارسال، epoch میلی‌ثانیه |
| `type` | TEXT | خیر | — | — | طبق توضیح Entity: `THREE_DAYS` یا `SAME_DAY` |
| `sent` | INTEGER | خیر | مقدار مدل: `false` | — | ارسال‌شده یا نه؛ DEFAULT در Entity تعریف نشده |

وضعیت: **بدون استفاده در جریان فعلی**. هیچ کد برنامه‌ای این جدول را نمی‌نویسد یا نمی‌خواند.

### ۵.۵ `invite_links`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه لینک |
| `code` | TEXT | خیر | — | یکتا | کد دعوت |
| `owner_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، ایندکس | صاحب لینک |
| `created_at` | INTEGER | خیر | مقدار مدل: زمان فعلی | — | زمان ساخت، epoch میلی‌ثانیه؛ DEFAULT در Entity تعریف نشده |

وضعیت: **بدون استفاده در جریان فعلی**. کد دعوت از `panel_profile.invite_code` خوانده می‌شود.

### ۵.۶ `invite_registrations`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه ثبت‌نام |
| `owner_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، ایندکس | صاحب کد دعوت |
| `name` | TEXT | خیر | — | — | نام دوست |
| `code` | TEXT | خیر | — | — | کد دعوت استفاده‌شده |
| `created_at` | INTEGER | خیر | — | — | زمان ثبت، epoch میلی‌ثانیه |

### ۵.۷ `gifts`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه هدیه |
| `name` | TEXT | خیر | — | — | نام هدیه |
| `description` | TEXT | خیر | — | — | توضیح |
| `price` | INTEGER | خیر | — | — | قیمت به تومان |
| `image_url` | TEXT | خیر | مقدار مدل: `''` | — | مسیر محلی عکس محصول یا خالی؛ DEFAULT در Entity تعریف نشده |
| `category` | TEXT | خیر | مقدار مدل: `''` | — | کلید انگلیسی دسته هدیه؛ DEFAULT در Entity تعریف نشده |
| `seller_name` | TEXT | خیر | SQL: `'فروشگاه هوشمند'` | — | نام فروشنده |
| `seller_id` | INTEGER | بله | — | FK → `users.id` (SET NULL)، ایندکس | حساب فروشنده؛ برای کاتالوگ داخلی خالی |
| `active` | INTEGER | خیر | مقدار مدل: `true` | — | فعال یا بایگانی‌شده؛ DEFAULT در Entity تعریف نشده |

### ۵.۸ `orders`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه سفارش |
| `owner_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، ایندکس | حساب ثبت‌کننده سفارش |
| `person_id` | INTEGER | بله | — | FK → `persons.id` (SET NULL)، ایندکس | شخص مرتبط؛ در نگاشت فعلی خالی می‌ماند |
| `gift_id` | INTEGER | خیر | — | FK → `gifts.id` (RESTRICT)، ایندکس | هدیه سفارش‌شده |
| `discount_code_id` | INTEGER | بله | — | FK → `discount_codes.id` (SET NULL)، ایندکس | کد تخفیف؛ در نگاشت فعلی خالی می‌ماند |
| `final_price` | INTEGER | خیر | — | — | مبلغ نهایی به تومان |
| `status` | TEXT | خیر | — | — | `PENDING`, `PROCESSING`, `SHIPPED`, `DELIVERED` |
| `created_at` | INTEGER | خیر | — | — | زمان ثبت، epoch میلی‌ثانیه |
| `customer_name` | TEXT | خیر | SQL: `''` | — | نام مشتری |
| `recipient_name` | TEXT | خیر | SQL: `''` | — | نام گیرنده |
| `discount_percent` | INTEGER | خیر | SQL: `0` | — | درصد تخفیف اعمال‌شده |

### ۵.۹ `discount_codes`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه کد |
| `code` | TEXT | خیر | — | یکتا | کد تخفیف، با حروف بزرگ نرمال می‌شود |
| `percent` | INTEGER | خیر | — | — | درصد تخفیف |
| `expires_at` | TEXT | خیر | — | — | تاریخ انقضا، ISO `yyyy-MM-dd` |
| `max_uses` | INTEGER | خیر | — | — | سقف استفاده؛ در نگاشت فعلی ثابت `100` |
| `used_count` | INTEGER | خیر | مقدار مدل: `0`؛ DEFAULT در Entity تعریف نشده | — | تعداد استفاده؛ در جریان فعلی افزایش نمی‌یابد |
| `owner_id` | INTEGER | بله | — | FK → `users.id` (SET NULL)، ایندکس | مالک کد؛ در نگاشت فعلی خالی می‌ماند |
| `created_by` | TEXT | خیر | SQL: `''` | — | سازنده کد |
| `active` | INTEGER | خیر | SQL: `1` | — | فعال بودن کد |

### ۵.۱۰ `organizations`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه سازمان |
| `name` | TEXT | خیر | — | — | نام سازمان |
| `admin_user_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، ایندکس | مدیر سازمان |

وضعیت: **بدون استفاده در جریان فعلی**.

### ۵.۱۱ `employees`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه کارمند |
| `organization_id` | INTEGER | خیر | — | FK → `organizations.id` (CASCADE)، ایندکس | سازمان |
| `name` | TEXT | خیر | — | — | نام کارمند |
| `birth_date` | TEXT | خیر | — | — | تاریخ تولد، ISO |
| `marriage_date` | TEXT | بله | — | — | تاریخ سالگرد ازدواج، ISO یا خالی |

وضعیت: **بدون استفاده در جریان فعلی**.

### ۵.۱۲ `company_events`

| ستون | نوع | Null | پیش‌فرض | کلید یا ایندکس | توضیح |
|---|---|---|---|---|---|
| `id` | INTEGER | خیر | خودافزا | PK | شناسه رویداد |
| `owner_id` | INTEGER | خیر | — | FK → `users.id` (CASCADE)، ایندکس | حساب سازمانی ثبت‌کننده |
| `company_name` | TEXT | خیر | — | — | نام شرکت |
| `employee_name` | TEXT | خیر | — | — | نام کارمند |
| `type` | TEXT | خیر | — | — | `BIRTHDAY`, `ANNIVERSARY`, `OTHER` |
| `event_date` | TEXT | خیر | — | — | تاریخ رویداد، ISO |

## ۶. کلیدهای خارجی (۱۴ مورد)

| # | جدول فرزند | ستون | جدول والد | رفتار حذف |
|---|---|---|---|---|
| 1 | `persons` | `owner_id` | `users` | CASCADE |
| 2 | `reminders` | `person_id` | `persons` | CASCADE |
| 3 | `gifts` | `seller_id` | `users` | SET NULL |
| 4 | `orders` | `owner_id` | `users` | CASCADE |
| 5 | `orders` | `person_id` | `persons` | SET NULL |
| 6 | `orders` | `gift_id` | `gifts` | RESTRICT |
| 7 | `orders` | `discount_code_id` | `discount_codes` | SET NULL |
| 8 | `discount_codes` | `owner_id` | `users` | SET NULL |
| 9 | `organizations` | `admin_user_id` | `users` | CASCADE |
| 10 | `employees` | `organization_id` | `organizations` | CASCADE |
| 11 | `invite_links` | `owner_id` | `users` | CASCADE |
| 12 | `company_events` | `owner_id` | `users` | CASCADE |
| 13 | `invite_registrations` | `owner_id` | `users` | CASCADE |
| 14 | `panel_profile` | `owner_id` | `users` | CASCADE |

## ۷. ایندکس‌ها (۱۷ مورد: ۴ یکتا و ۱۳ غیریکتا)

| # | جدول | ستون | یکتا |
|---|---|---|---|
| 1 | `users` | `email` | بله |
| 2 | `persons` | `owner_id` | خیر |
| 3 | `reminders` | `person_id` | خیر |
| 4 | `gifts` | `seller_id` | خیر |
| 5 | `orders` | `owner_id` | خیر |
| 6 | `orders` | `person_id` | خیر |
| 7 | `orders` | `gift_id` | خیر |
| 8 | `orders` | `discount_code_id` | خیر |
| 9 | `discount_codes` | `code` | بله |
| 10 | `discount_codes` | `owner_id` | خیر |
| 11 | `organizations` | `admin_user_id` | خیر |
| 12 | `employees` | `organization_id` | خیر |
| 13 | `invite_links` | `code` | بله |
| 14 | `invite_links` | `owner_id` | خیر |
| 15 | `company_events` | `owner_id` | خیر |
| 16 | `invite_registrations` | `owner_id` | خیر |
| 17 | `panel_profile` | `owner_id` | بله |

## ۸. DAOها و عملیات اصلی

| DAO | جدول | عملیات تعریف‌شده | وضعیت در جریان فعلی |
|---|---|---|---|
| `UserDao` | `users` | `insert`, `update`, `delete`, `observeAll`, `observeByRole`, `getById`, `getByEmail`, `firstId`, `count` | `getByEmail` در ورود و بررسی تکراری‌بودن ایمیل در ثبت‌نام، `insert` در ثبت‌نام، `getById` در بازیابی نشست و `firstId` در خواندن عکس فوری قدیمی SharedPreferences استفاده می‌شوند |
| `PersonDao` | `persons` | `insert`, `insertAll`, `update`, `delete`, `observeByOwner`, `observeByOwnerAndEventType`, `observeAll`, `getById`, `getByOwnerAndDate`, `getAllByOwner`, `deleteByOwner` | `getAllByOwner`, `deleteByOwner`, `insert` در ذخیره‌سازی استفاده می‌شوند |
| `ReminderDao` | `reminders` | `insert`, `insertAll`, `update`, `delete`, `observeAll`, `observeByPerson`, `getById`, `getDue`, `observeDue`, `markSent`, `deleteByPerson` | بدون استفاده |
| `GiftDao` | `gifts` | `insert`, `insertAll`, `update`, `delete`, `observeAll`, `observeActive`, `observeByCategory`, `search`, `getById`, `getAll`, `deleteAll`, `count` | `getAll`, `insert`, `update` استفاده می‌شوند |
| `OrderDao` | `orders` | `insert`, `insertAll`, `update`, `delete`, `observeAll`, `observeByOwner`, `observeByStatus`, `getById`, `getByOwnerAndStatus`, `updateStatus`, `getAll`, `getByOwner`, `getBySellerProductOwner`, `deleteByOwner`, `count` | `getAll`, `getByOwner`, `getBySellerProductOwner`, `deleteByOwner`, `insert`, `updateStatus` استفاده می‌شوند |
| `DiscountCodeDao` | `discount_codes` | `insert`, `insertAll`, `update`, `delete`, `observeAll`, `observeByOwner`, `getByCode`, `getById`, `incrementUsedCount`, `getAll`, `deleteAll`, `count` | `getAll`, `insert`, `update` استفاده می‌شوند؛ `incrementUsedCount` استفاده نمی‌شود |
| `InviteRegistrationDao` | `invite_registrations` | `insert`, `getByOwner`, `deleteByOwner` | فعال |
| `PanelProfileDao` | `panel_profile` | `upsert`, `getByOwner`, `count` | `upsert`, `getByOwner` فعال |
| `CompanyEventDao` | `company_events` | `insert`, `getByOwner`, `deleteByOwner` | فعال |
| `OrganizationDao` | `organizations` | `insert`, `update`, `delete`, `observeAll`, `observeByAdmin`, `getById`, `getByAdmin` | بدون استفاده |
| `EmployeeDao` | `employees` | `insert`, `insertAll`, `update`, `delete`, `observeByOrganization`, `observeAll`, `getById`, `getByOrganization`, `deleteByOrganization` | بدون استفاده |
| `InviteLinkDao` | `invite_links` | `insert`, `update`, `delete`, `observeAll`, `observeByOwner`, `getByCode`, `getById`, `getByOwner` | بدون استفاده |

توضیح: «بدون استفاده» یعنی در کد main هیچ فراخوانی مستقیم DAO پیدا نشد.

## ۹. نگاشت مدل دامنه و جدول‌ها

| مدل دامنه | جدول | قاعده نگاشت فعلی |
|---|---|---|
| `BirthdayEntry` | `persons` | `relation` با نام enum، `event_type = "BIRTHDAY"`، `event_date` به شکل ISO، `note` |
| `Gift` | `gifts` | `sellerId` رشته‌ای به `Long` تبدیل می‌شود؛ `active` پیش‌فرض true؛ `seller_id` برای کاتالوگ داخلی خالی و برای محصول سرویس فروشنده برابر حساب فعال است |
| `Order` | `orders` | `owner_id` از حساب فعال؛ `final_price` از `total`؛ `status` با نام enum؛ `created_at` از تاریخ به epoch با منطقه زمانی سیستم؛ `customer_name`, `recipient_name`, `discount_percent`؛ `person_id` و `discount_code_id` پر نمی‌شوند |
| `DiscountCode` | `discount_codes` | `expires_at` به شکل ISO؛ `max_uses = 100` ثابت؛ `owner_id` پر نمی‌شود |
| `CompanyEvent` | `company_events` | `type` با نام enum؛ `event_date` به شکل ISO |
| `InviteRegistration` | `invite_registrations` | `created_at` از ساعت تزریق‌شده در `RoomPanelStateStore` |
| `UserProfile` | `panel_profile` | `ownerId` از حساب جاری، `inviteCode` و `hasInviteDiscount` |

نکته شناسه‌ها: مدل‌های دامنه شناسه رشته‌ای دارند و Room با شناسه عددی خودافزا کار می‌کند. هنگام خواندن، شناسه عددی به رشته تبدیل می‌شود. هنگام نوشتن، پروفایل برای همه حساب‌ها upsert می‌شود، اشخاص، رویدادهای شرکت و ثبت‌نام دعوت برای همه حساب‌ها جایگزین می‌شوند، سفارش‌های شخصی حساب غیرادمین حذف و دوباره درج می‌شوند، سفارش‌های محصولات آن حساب که متعلق به خریدار دیگری‌اند فقط وضعیتشان به‌روزرسانی می‌شود و ادمین فقط وضعیت سفارش‌های موجود را به‌روزرسانی می‌کند.

## ۱۰. جریان خواندن و نوشتن فعلی

### ۱۰.۱ خواندن

- پروفایل، تولدها، رویدادهای سازمانی و ثبت‌نام‌های دعوت فقط با `owner_id` حساب جاری خوانده می‌شوند.
- ادمین همه سفارش‌ها را می‌خواند.
- هر حساب غیرادمین (سه پنل اصلی و نقش حفظ‌شده `SELLER`) سفارش‌های حساب خودش را با `getByOwner(ownerId)` و سفارش‌های محصولات خودش را با `getBySellerProductOwner(currentSellerId)` می‌خواند؛ این دو مجموعه یکپارچه می‌شوند. `AppRepositoryFactory.forUser` برای همه نقش‌ها `sellerId = user.id` را به Store می‌دهد.
- کاتالوگ هدیه و کدهای تخفیف برای همه حساب‌ها خوانده می‌شوند.
- هدیه‌های `active = 0` از کاتالوگ فروشگاه حذف می‌شوند اما برای تاریخچه سفارش می‌مانند.
- سفارش‌های Legacy هنگام اولین import به قدیمی‌ترین حساب نسبت داده می‌شوند و `load()` مدل برگشتی را نیز با `ownerId` همان حساب برمی‌گرداند.

### ۱۰.۲ نوشتن

- کل تغییرات در یک تراکنش Room نوشته می‌شوند.
- کاتالوگ هدیه با `contentKey` (نام، توضیح، قیمت، دسته، نام فروشنده، شناسه فروشنده) تطبیق داده می‌شود.
- کد تخفیف با کد بزرگ‌شده تطبیق داده می‌شود و شناسه ردیف حفظ می‌شود؛ فقط ادمین کدهای موجود را به‌روزرسانی یا بایگانی می‌کند و Snapshot قدیمی سایر حساب‌ها کد مشترک را تغییر نمی‌دهد.
- هدیه حذف‌شده از کاتالوگ به‌جای حذف فیزیکی، بایگانی می‌شود.
- ادمین هنگام ذخیره فقط وضعیت سفارش‌های موجود را تغییر می‌دهد و سفارش دیگری را حذف یا منتقل نمی‌کند.
- هر حساب غیرادمین فقط محصولات متعلق به `seller_id` خودش را به‌روزرسانی یا بایگانی می‌کند و Snapshot قدیمی نمی‌تواند محصول فعال دیگری یا محصول عمومی (`seller_id = null`) را غیرفعال کند. سفارش‌های محصولات خودش را فقط در حد تغییر وضعیت به‌روزرسانی می‌کند و رکورد یا مالکیت آن‌ها را تغییر نمی‌دهد.
- خطای `LOAD`/`LEGACY_IMPORT`/`SEED`/`SAVE` در `PersistenceState` گزارش می‌شود؛ `CancellationException` دوباره پرتاب می‌شود و نتیجه ذخیره قدیمی‌تر با `saveGeneration` نادیده گرفته می‌شود.

## ۱۱. مهاجرت‌ها (۵ مورد)

| مسیر | تغییرات واقعی در `AppDatabase` |
|---|---|
| `1 → 2` | ساخت جدول `app_snapshots` برای عکس فوری JSON |
| `2 → 3` | افزودن ستون‌های `customer_name`، `recipient_name`، `discount_percent` به `orders` و `created_by`، `active` به `discount_codes`؛ ساخت `company_events`، `invite_registrations` و `panel_profile`؛ انتقال داده با `LegacySnapshotImport`؛ حذف `app_snapshots` |
| `3 → 4` | افزودن `seller_name` به `gifts` با پیش‌فرض «فروشگاه هوشمند» |
| `4 → 5` | بازسازی `orders`، `company_events`، `invite_registrations` و `panel_profile` با `owner_id` و کلید خارجی؛ انتساب ردیف‌های قدیمی به قدیمی‌ترین حساب |
| `5 → 6` | بازسازی `gifts` با `seller_id` و کلید خارجی به `users`؛ ساخت حساب فروشنده نمایشی در صورت نبود؛ انتساب هدیه‌های موجود به حساب فروشنده نمایشی |

## ۱۲. داده اولیه و مهاجرت از SharedPreferences

- `DatabaseSeeder` در ساخت دیتابیس جدید چهار حساب نمایشی می‌سازد: `admin`, `user`, `company`, `seller`.
- seed فقط وقتی اجرا می‌شود که جدول `users` خالی باشد.
- کاتالوگ هدیه و کدهای تخفیف در seed دیتابیس ساخته نمی‌شوند. این داده‌ها از `DemoData.accountState` به مخزن هر حساب می‌آیند و هنگام ذخیره در Room همگام می‌شوند.
- داده نمونه شامل شش هدیه و سه کد تخفیف `FRIEND10`، `WELCOME5` و `SPRING15` است.
- حساب‌های جدید داده شخصی خالی و کاتالوگ و کدهای مشترک دریافت می‌کنند.
- عکس فوری قدیمی `SharedPreferences` با نام فایل `smart_gift_state` و کلید `state` فقط یک‌بار و فقط برای قدیمی‌ترین حساب خوانده می‌شود. سفارش‌های این snapshot هنگام import به همان قدیمی‌ترین حساب نسبت داده می‌شوند و `ownerId` مدل برگشتی نیز پر می‌شود.
- عکس فوری نسخه 2 در مهاجرت `2 → 3` وارد جدول‌های نرمال‌شده می‌شود و جدول `app_snapshots` حذف می‌شود.

## ۱۳. وضعیت فعلی، محدودیت‌ها و تصمیم‌های پیشنهادی

### ۱۳.۱ وضعیت فعلی کد

- جدول‌های `reminders`, `organizations`, `employees`, `invite_links` در کد تعریف شده‌اند اما در جریان برنامه استفاده نمی‌شوند.
- `orders.person_id` و `orders.discount_code_id` همیشه خالی می‌مانند.
- `discount_codes.owner_id` و `used_count` در جریان برنامه مدیریت نمی‌شوند و `max_uses` ثابت `100` است.
- `final_price` ذخیره می‌شود، اما `Order.total` هنگام خواندن از قیمت هدیه و درصد تخفیف دوباره محاسبه می‌شود.
- تطبیق کاتالوگ با `contentKey` انجام می‌شود؛ دو هدیه با ویژگی‌های یکسان ممکن است یک ردیف شوند.
- فایل‌های طرح‌واره Room در `app/schemas` وجود ندارند.
- `users.role` در کد فعلی چهار مقدار `user`, `admin`, `company`, `seller` دارد.
- نقش `SELLER` و حساب نمایشی آن حفظ شده‌اند، اما سه پنل اصلی `USER`/`ADMIN`/`COMPANY` هستند و فروشندگی سرویس مشترک از منوی حساب هر سه پنل است.
- `RoomPanelStateStore` وضعیت‌های `Idle/Loading/Saving/Loaded/Saved/Failed` را از طریق `AppStateStore.persistenceState` منتشر می‌کند؛ خطای Room پنهان نمی‌شود و Retry ذخیره آخرین Snapshot حافظه را می‌نویسد.
- محدودیت: اگر Process پیش از Retry موفق بسته شود، تغییر ذخیره‌نشده از بین می‌رود.

### ۱۳.۲ تصمیم‌های پیشنهادی (پیاده‌سازی‌نشده)

1. تصمیم نقش `SELLER` پیاده‌سازی شد: سه پنل اصلی `USER`/`ADMIN`/`COMPANY` حفظ شدند و فروشندگی سرویس مشترک از منوی حساب هر سه پنل است. مقدار `seller` در `users.role` و حساب نمایشی `seller@smartgift.app` برای سازگاری باقی مانده‌اند؛ `tabsFor(SELLER)` خالی است و مسیر خانه آن `seller` است. حذف یا تبدیل این نقش در آینده نیازمند تصمیم و مهاجرت است.
2. تعیین تکلیف جدول‌های بدون استفاده `reminders`, `organizations`, `employees`, `invite_links`: پیاده‌سازی یا حذف از طرح.
3. پر کردن `person_id` و `discount_code_id` در سفارش‌ها یا حذف این ستون‌ها از طرح.
4. اتصال جدول `reminders` به زمان‌بند پس‌زمینه یا حذف آن از طرح.
5. ثبت فایل‌های طرح‌واره Room در `app/schemas`.
6. روش فعال‌سازی سرویس فروشنده: در نیازمندی فعلی هر حساب واردشده می‌تواند از سرویس فروشنده استفاده کند (`canUseSellerService()` برای همه نقش‌ها true است و `sellerId = user.id` به Store داده می‌شود). اگر فعال‌سازی انتخابی لازم شود، نیازمند تصمیم و تغییر طرح است.
7. تعیین قاعده قطعی برای محاسبه مبلغ نهایی سفارش و حفظ هویت هدیه‌ها.
8. افزودن ویرایش تولد، فهرست کامل سفارش‌های کاربر، ویرایش و حذف رویداد سازمانی و یادآوری سازمانی، در صورت تأیید نیازمندی‌ها.

---

## ۱۴. نسخهٔ ۷: جداول RBAC (جایگزین شمارش‌ها و وضعیت نقش در بخش‌های قبل)

اکنون ۱۷ جدول و ۶ مهاجرت وجود دارد. مهاجرت 6 → 7 این جدول‌ها را می‌سازد و داده‌ها حفظ می‌شوند.

### users (ستون جدید)
| ستون | نوع | Null | پیش‌فرض | توضیح |
|---|---|---|---|---|
| is_active | INTEGER | خیر | 1 | فعال بودن حساب |

ستون role برای سازگاری باقی مانده است.

### roles
| ستون | نوع | Null | پیش‌فرض | کلید | توضیح |
|---|---|---|---|---|---|
| id | INTEGER | خیر | خودافزا | PK | شناسه |
| name | TEXT | خیر | - | یکتا | نام نقش |
| description | TEXT | خیر | '' | - | شرح |
| created_at | INTEGER | خیر | - | - | زمان ساخت |

### permissions
| ستون | نوع | Null | پیش‌فرض | کلید | توضیح |
|---|---|---|---|---|---|
| id | INTEGER | خیر | خودافزا | PK | شناسه |
| code | TEXT | خیر | - | یکتا | کد مجوز |
| description | TEXT | خیر | '' | - | شرح |
| created_at | INTEGER | خیر | - | - | زمان ساخت |

### user_roles
| ستون | نوع | Null | پیش‌فرض | کلید | توضیح |
|---|---|---|---|---|---|
| user_id | INTEGER | خیر | - | PK ترکیبی، FK users (CASCADE) | کاربر |
| role_id | INTEGER | خیر | - | PK ترکیبی، FK roles (CASCADE)، ایندکس | نقش |

### role_permissions
| ستون | نوع | Null | پیش‌فرض | کلید | توضیح |
|---|---|---|---|---|---|
| role_id | INTEGER | خیر | - | PK ترکیبی، FK roles (CASCADE) | نقش |
| permission_id | INTEGER | خیر | - | PK ترکیبی، FK permissions (CASCADE)، ایندکس | مجوز |

### audit_logs
| ستون | نوع | Null | پیش‌فرض | کلید | توضیح |
|---|---|---|---|---|---|
| id | INTEGER | خیر | خودافزا | PK | شناسه |
| actor_user_id | INTEGER | بله | - | - | انجام‌دهنده |
| action | TEXT | خیر | - | - | نوع عملیات |
| target_type | TEXT | خیر | - | - | نوع هدف |
| target_id | TEXT | خیر | - | - | شناسه هدف |
| details | TEXT | خیر | '' | - | جزئیات |
| created_at | INTEGER | خیر | - | - | زمان |

نشست کاربر در DataStore نگهداری می‌شود (جدول ندارد).

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned
    roles ||--o{ role_permissions : grants
    permissions ||--o{ role_permissions : included
    users |o..o{ audit_logs : "actor (no FK)"
```

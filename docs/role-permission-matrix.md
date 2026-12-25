# ماتریس نقش‌ها و مجوزها (RBAC)
## Smart Gift Calendar

**نسخه:** 1.0  
**تاریخ:** ۱۴۰۴/۱۰/۰۴

---

## ۱. تعریف نقش‌ها

| شناسه نقش | نام فارسی | شرح مسئولیت‌ها | هدف تعریف |
|-----------|-----------|----------------|-----------|
| `ADMIN` | مدیر سیستم | مدیریت کامل کاتالوگ، همه سفارش‌ها، کاربران و نقش‌ها | کنترل کامل سیستم بدون وابستگی به شخص خاص |
| `SELLER` | فروشنده | مدیریت محصولات خود و سفارش‌های مرتبط با آن‌ها | فروش و پیگیری سفارش بدون دسترسی به داده دیگران |
| `COMPANY` | سازمان / شرکت | ثبت رویداد سازمانی و سفارش گروهی برای کارکنان | پشتیبانی از استفاده سازمانی |
| `USER` | کاربر عادی | مدیریت مناسبت‌های شخصی، سفارش هدیه، دعوت دوستان | استفاده روزمره شخصی |
| `FRIEND` | دوست دعوت‌شده | ثبت‌نام با کد دعوت و دریافت تخفیف | تشویق معرفی دوستان |

> **اصل کلیدی:** نقش به مسئولیت وابسته است، نه به شخص. یک کاربر می‌تواند چند نقش همزمان داشته باشد.

---

## ۲. فهرست مجوزها (Permissions)

| شناسه مجوز | منبع | عمل | توضیح |
|------------|------|-----|--------|
| `occasion:create` | occasion | create | ثبت مناسبت |
| `occasion:read` | occasion | read | مشاهده مناسبت‌های خود |
| `occasion:update` | occasion | update | ویرایش مناسبت خود |
| `occasion:delete` | occasion | delete | حذف مناسبت خود |
| `product:create` | product | create | ثبت محصول |
| `product:read` | product | read | مشاهده محصولات |
| `product:update_own` | product | update | ویرایش محصول خود |
| `product:delete_own` | product | delete | حذف محصول خود |
| `product:manage_all` | product | manage | مدیریت همه محصولات (Admin) |
| `order:create` | order | create | ثبت سفارش |
| `order:read_own` | order | read | مشاهده سفارش‌های خود (خریدار) |
| `order:read_as_seller` | order | read | مشاهده سفارش‌های محصولات خود |
| `order:advance_own` | order | advance_status | پیشبرد وضعیت سفارش محصول خود |
| `order:manage_all` | order | manage | تغییر وضعیت همه سفارش‌ها |
| `invite:create` | invite | create | تولید کد دعوت |
| `invite:use` | invite | use | استفاده از کد دعوت |
| `user:read` | user | read | مشاهده کاربران |
| `user:manage` | user | manage | مدیریت کاربران |
| `role:assign` | role | assign | تخصیص نقش به کاربر |
| `role:manage` | role | manage | ایجاد/حذف نقش |
| `dashboard:admin` | dashboard | view | داشبورد مدیریتی |
| `dashboard:seller` | dashboard | view | داشبورد فروشنده |
| `dashboard:user` | dashboard | view | داشبورد شخصی |
| `dashboard:company` | dashboard | view | داشبورد سازمانی |

---

## ۳. ماتریس نقش × مجوز (Role-Permission Matrix)

| مجوز | ADMIN | SELLER | COMPANY | USER | FRIEND |
|------|-------|--------|---------|------|--------|
| occasion:create | ✓ | ✓ | ✓ | ✓ | ✓ |
| occasion:read | ✓ | ✓ | ✓ | ✓ | ✓ |
| occasion:update | ✓ | ✓ | ✓ | ✓ | ✓ |
| occasion:delete | ✓ | ✓ | ✓ | ✓ | ✓ |
| product:create | ✓ | ✓ | ✗ | ✗ | ✗ |
| product:read | ✓ | ✓ | ✓ | ✓ | ✓ |
| product:update_own | ✓ | ✓ | ✗ | ✗ | ✗ |
| product:delete_own | ✓ | ✓ | ✗ | ✗ | ✗ |
| product:manage_all | ✓ | ✗ | ✗ | ✗ | ✗ |
| order:create | ✓ | ✓ | ✓ | ✓ | ✓ |
| order:read_own | ✓ | ✓ | ✓ | ✓ | ✓ |
| order:read_as_seller | ✓ | ✓ | ✗ | ✗ | ✗ |
| order:advance_own | ✓ | ✓ | ✗ | ✗ | ✗ |
| order:manage_all | ✓ | ✗ | ✗ | ✗ | ✗ |
| invite:create | ✓ | ✓ | ✓ | ✓ | ✗ |
| invite:use | ✓ | ✓ | ✓ | ✓ | ✓ |
| user:read | ✓ | ✗ | ✗ | ✗ | ✗ |
| user:manage | ✓ | ✗ | ✗ | ✗ | ✗ |
| role:assign | ✓ | ✗ | ✗ | ✗ | ✗ |
| role:manage | ✓ | ✗ | ✗ | ✗ | ✗ |
| dashboard:admin | ✓ | ✗ | ✗ | ✗ | ✗ |
| dashboard:seller | ✓ | ✓ | ✗ | ✗ | ✗ |
| dashboard:user | ✓ | ✓ | ✓ | ✓ | ✓ |
| dashboard:company | ✓ | ✗ | ✓ | ✗ | ✗ |

**راهنما:**  
✓ = مجاز ✗ = غیرمجاز

---

## ۴. ماتریس تخصیص نقش به کاربران نمونه (User-Role Matrix)

| کاربر | ADMIN | SELLER | COMPANY | USER | FRIEND |
|-------|-------|--------|---------|------|--------|
| admin@smartgift.app | ✓ | — | — | — | — |
| seller_demo | — | ✓ | — | ✓ | — |
| company_demo | — | — | ✓ | ✓ | — |
| user@smartgift.app | — | — | — | ✓ | — |
| friend_invited | — | — | — | ✓ | ✓ |

> این جدول نمونه است. در سیستم واقعی از جدول `user_roles` خوانده می‌شود.

---

## ۵. سناریوی توسعه آینده (تغییر مسئولیت بدون تغییر کد)

**فرض:** قرار است کاربر جدیدی به نام `new_seller@smartgift.app` مسئولیت فروش یک بخش را بر عهده بگیرد و از فروشنده فعلی (`seller_demo`) این نقش گرفته شود.

### مراحل بدون تغییر کد برنامه:

1. Admin وارد سیستم می‌شود.
2. به بخش مدیریت کاربران می‌رود.
3. برای `new_seller@smartgift.app`:
   - نقش `SELLER` را تخصیص می‌دهد (`INSERT INTO user_roles`).
4. برای `seller_demo`:
   - نقش `SELLER` را حذف یا غیرفعال می‌کند (`DELETE FROM user_roles` یا فلگ).
5. محصولات قبلی می‌توانند به فروشنده جدید منتقل شوند (اختیاری، با update `seller_user_id`).
6. منوها و دسترسی‌ها بلافاصله بر اساس نقش‌های جدید اعمال می‌شوند.

**نتیجه:** هیچ تغییری در کد Kotlin/Compose یا Repository لازم نیست.

---

## ۶. نکات امنیتی پیاده‌سازی

| مورد | الزام |
|------|--------|
| Default Deny | اگر مجوزی در نقش نباشد → رد دسترسی |
| کنترل سمت سرور | بررسی مجوز در Repository / UseCase، نه فقط در UI |
| جلوگیری از دسترسی مستقیم | حتی اگر کاربر URL یا intent جعلی بفرستد، Backend رد کند |
| Audit | ثبت تغییرات نقش و مجوز در `audit_logs` |
| آخرین Admin | جلوگیری از حذف/غیرفعال‌سازی آخرین کاربر با نقش ADMIN |
| وضعیت فعال | کاربران و نقش‌های غیرفعال در نظر گرفته نشوند |
| مالکیت داده | حتی با نقش SELLER، فقط داده متعلق به خودش قابل تغییر است |

### مثال بررسی مجوز در کد (مفهومی)

```kotlin
fun canAdvanceOrder(userId: String, order: Order): Boolean {
    val roles = roleRepository.getRolesForUser(userId)
    if (roles.contains(Role.ADMIN)) return true
    if (roles.contains(Role.SELLER)) {
        val product = productRepository.getById(order.productId)
        return product?.sellerUserId == userId
    }
    return false
}
```

---

## ۷. تست ماتریس دسترسی (چک‌لیست)

برای هر نقش بررسی شود:

- [ ] به امکانات مجاز دسترسی دارد
- [ ] از امکانات غیرمجاز منع می‌شود
- [ ] پس از تغییر نقش، سطح دسترسی به‌درستی عوض می‌شود
- [ ] اضافه/حذف نقش روی سایر کاربران تأثیر ناخواسته ندارد
- [ ] فروشنده نمی‌تواند سفارش/محصول دیگران را تغییر دهد
- [ ] Admin همچنان قدرت مدیریت کامل دارد

تست‌های مرتبط موجود:
- `sellerCannotAdvanceAnOrderOfAnotherSeller`
- `sellerCannotEditAnotherSellersProduct`
- `sellerDashboardCountsReflectOnlyOwnRealOrdersAndProducts`
- `everyAccountUsesTheSharedSellerServiceAndAdminKeepsManagementPowers`
- `PerUserDataIsolationTest`

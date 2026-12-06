import React, { useState } from 'react';
import { CheckCircle2, Power, ReceiptText, Search, Tag, Trash2 } from 'lucide-react';
import { formatJalaliReadable, parseDateInput, todayIsoDate } from '../../core/jalaliDate';
import {
  compactToman,
  fromPersianDigits,
  toPersianDigits,
  toToman,
} from '../../core/persianFormat';
import {
  DEFAULT_SELLER_NAME,
  DiscountCode,
  Gift,
  GIFT_CATEGORIES,
  giftCategoryLabel,
  isDiscountUsable,
  normalizeGiftCategoryKey,
  Order,
  ORDER_STATUS_LABELS,
  ORDER_STATUS_LIST,
  OrderStatus,
  orderTotals,
} from '../../data/models';
import {
  AppCard,
  ConfirmDialog,
  EmptyState,
  OutlinedField,
  Pill,
  ScreenIntro,
  SectionHeader,
  StatusBanner,
} from '../components/Common';

interface AdminScreenProps {
  orders: Order[];
  gifts: Gift[];
  discounts: DiscountCode[];
  onUpdateStatus: (orderId: string, status: OrderStatus) => void;
  onSaveGift: (
    id: string | null,
    name: string,
    description: string,
    price: number,
    category: string,
    sellerName: string
  ) => void;
  onDeleteGift: (id: string) => void;
  onCreateDiscount: (code: string, percent: number, expiryDate: string) => boolean;
  onToggleDiscount: (code: string) => void;
  onDeleteDiscount: (code: string) => void;
}

function adminStatusAccent(status: OrderStatus): { bg: string; text: string } {
  switch (status) {
    case 'PENDING':
      return { bg: 'var(--joy-amber-container)', text: 'var(--joy-amber-ink)' };
    case 'PROCESSING':
      return { bg: 'var(--joy-sky-container)', text: 'var(--joy-sky-ink)' };
    case 'SHIPPED':
      return { bg: 'var(--joy-lavender-container)', text: 'var(--joy-lavender-ink)' };
    case 'DELIVERED':
      return { bg: 'var(--joy-mint-container)', text: 'var(--joy-mint-ink)' };
  }
}

function nextOrderStatus(status: OrderStatus): OrderStatus | null {
  switch (status) {
    case 'PENDING':
      return 'PROCESSING';
    case 'PROCESSING':
      return 'SHIPPED';
    case 'SHIPPED':
      return 'DELIVERED';
    case 'DELIVERED':
      return null;
  }
}

function prevOrderStatus(status: OrderStatus): OrderStatus | null {
  switch (status) {
    case 'PENDING':
      return null;
    case 'PROCESSING':
      return 'PENDING';
    case 'SHIPPED':
      return 'PROCESSING';
    case 'DELIVERED':
      return 'SHIPPED';
  }
}

export function AdminScreen({
  orders,
  gifts,
  discounts,
  onUpdateStatus,
  onSaveGift,
  onDeleteGift,
  onCreateDiscount,
  onToggleDiscount,
  onDeleteDiscount,
}: AdminScreenProps) {
  const [selectedTab, setSelectedTab] = useState<0 | 1 | 2>(0);

  const pendingCount = orders.filter((o) => o.status === 'PENDING').length;
  const deliveredRevenue = orders
    .filter((o) => o.status === 'DELIVERED')
    .reduce((sum, o) => sum + orderTotals(o).total, 0);

  const tabs = ['سفارش‌ها', 'هدیه‌ها', 'کدهای تخفیف'] as const;

  return (
    <div className="w-full p-4 lg:p-6 flex flex-col gap-4">
      <ScreenIntro
        title="پنل مدیریت"
        subtitle="مدیریت سفارش‌ها، هدیه‌ها و کدهای تخفیف."
      />

      {/* Admin KPIs */}
      <div className="grid grid-cols-3 gap-2.5">
        <AppCard className="!p-3">
          <ReceiptText className="w-5 h-5 text-[var(--primary)]" />
          <span className="text-[16px] font-bold text-[var(--on-surface)] tabular-nums">
            {toPersianDigits(orders.length)}
          </span>
          <span className="text-[11px] text-[var(--on-surface-variant)] truncate">
            سفارش‌ها
          </span>
        </AppCard>
        <AppCard className="!p-3">
          <Tag className="w-5 h-5 text-[var(--primary)]" />
          <span className="text-[16px] font-bold text-[var(--on-surface)] tabular-nums">
            {toPersianDigits(pendingCount)}
          </span>
          <span className="text-[11px] text-[var(--on-surface-variant)] truncate">
            در انتظار
          </span>
        </AppCard>
        <AppCard className="!p-3">
          <CheckCircle2 className="w-5 h-5 text-[var(--primary)]" />
          <span className="text-[16px] font-bold text-[var(--on-surface)] tabular-nums">
            {compactToman(deliveredRevenue)}
          </span>
          <span className="text-[11px] text-[var(--on-surface-variant)] truncate">
            فروش تحویل‌شده
          </span>
        </AppCard>
      </div>

      {/* Segmented Tabs */}
      <div className="grid grid-cols-3 gap-2">
        {tabs.map((label, idx) => {
          const active = selectedTab === idx;
          return (
            <button
              key={label}
              type="button"
              onClick={() => setSelectedTab(idx as 0 | 1 | 2)}
              className={`min-h-[44px] rounded-full py-2.5 px-3 text-[14px] font-medium transition-colors cursor-pointer whitespace-nowrap ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
              }`}
            >
              {label}
            </button>
          );
        })}
      </div>

      {selectedTab === 0 && (
        <OrdersTab orders={orders} onUpdateStatus={onUpdateStatus} />
      )}
      {selectedTab === 1 && (
        <GiftsTab gifts={gifts} onSaveGift={onSaveGift} onDeleteGift={onDeleteGift} />
      )}
      {selectedTab === 2 && (
        <DiscountsTab
          discounts={discounts}
          onCreateDiscount={onCreateDiscount}
          onToggleDiscount={onToggleDiscount}
          onDeleteDiscount={onDeleteDiscount}
        />
      )}
    </div>
  );
}

function OrdersTab({
  orders,
  onUpdateStatus,
}: {
  orders: Order[];
  onUpdateStatus: (orderId: string, status: OrderStatus) => void;
}) {
  const [statusFilter, setStatusFilter] = useState<OrderStatus | null>(null);
  const [searchQuery, setSearchQuery] = useState('');

  const query = searchQuery.trim().toLowerCase();
  const visibleOrders = orders.filter(
    (order) =>
      (statusFilter === null || order.status === statusFilter) &&
      (!query ||
        order.customerName.toLowerCase().includes(query) ||
        order.recipientName.toLowerCase().includes(query) ||
        order.gift.name.toLowerCase().includes(query))
  );

  return (
    <div className="flex flex-col gap-3">
      <OutlinedField
        label="جستجوی سفارش"
        value={searchQuery}
        onChange={setSearchQuery}
        leadingIcon={Search}
        placeholder="نام مشتری، گیرنده یا هدیه..."
      />

      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        <button
          type="button"
          onClick={() => setStatusFilter(null)}
          className={`min-h-[40px] rounded-full px-3.5 py-2 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
            statusFilter === null
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
          }`}
        >
          همه ({toPersianDigits(orders.length)})
        </button>
        {ORDER_STATUS_LIST.map((status) => {
          const active = statusFilter === status;
          return (
            <button
              key={status}
              type="button"
              onClick={() => setStatusFilter(status)}
              className={`min-h-[40px] rounded-full px-3.5 py-2 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
              }`}
            >
              {ORDER_STATUS_LABELS[status]}
            </button>
          );
        })}
      </div>

      {visibleOrders.length === 0 ? (
        <EmptyState
          icon={ReceiptText}
          title={orders.length === 0 ? 'هنوز سفارشی ثبت نشده است.' : 'سفارشی با این مشخصات نیست.'}
          body={
            orders.length === 0
              ? 'سفارش‌های کاربران و سازمان‌ها اینجا نمایش داده می‌شوند.'
              : 'وضعیت یا عبارت جست‌وجو را تغییر دهید.'
          }
          actionLabel={orders.length > 0 ? 'پاک کردن فیلترها' : undefined}
          onAction={
            orders.length > 0
              ? () => {
                  setSearchQuery('');
                  setStatusFilter(null);
                }
              : undefined
          }
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {visibleOrders.map((order) => {
            const accent = adminStatusAccent(order.status);
            const next = nextOrderStatus(order.status);
            const prev = prevOrderStatus(order.status);
            const { subtotal, discountAmount, total } = orderTotals(order);
            return (
              <AppCard key={order.id}>
                <div className="flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-[16px] font-bold text-[var(--on-surface)] truncate">
                      {order.gift.name} برای {order.recipientName}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)]">
                      مشتری: {order.customerName}
                      {order.customerRole === 'COMPANY' ? ' (سازمانی)' : ''}
                    </p>
                  </div>
                  <Pill
                    text={ORDER_STATUS_LABELS[order.status]}
                    bgColor={accent.bg}
                    textColor={accent.text}
                  />
                </div>
                <div className="flex items-center justify-between gap-2 pt-1 flex-wrap">
                  <div className="flex flex-col">
                    <span className="text-[14px] font-bold text-[var(--primary)] tabular-nums">
                      {toToman(total)}
                    </span>
                    {order.discountPercent > 0 && (
                      <span className="text-[11px] text-[var(--on-surface-variant)] tabular-nums">
                        مبلغ پایه {toToman(subtotal)} · تخفیف{' '}
                        {toPersianDigits(order.discountPercent)}٪ ({toToman(discountAmount)})
                      </span>
                    )}
                  </div>
                  <span className="text-[12px] text-[var(--on-surface-variant)]">
                    {formatJalaliReadable(order.createdAt)}
                  </span>
                </div>
                <div className="flex items-center gap-2 pt-1">
                  {next ? (
                    <button
                      type="button"
                      onClick={() => onUpdateStatus(order.id, next)}
                      className="flex-1 min-h-[42px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2 px-4 text-[13px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
                    >
                      انتقال به «{ORDER_STATUS_LABELS[next]}»
                    </button>
                  ) : (
                    <div
                      className="flex-1 flex items-center gap-1.5 text-[12px] font-medium"
                      style={{ color: 'var(--joy-mint-ink)' }}
                    >
                      <CheckCircle2 className="w-[18px] h-[18px]" />
                      <span>تحویل شده</span>
                    </div>
                  )}
                  {prev && (
                    <button
                      type="button"
                      onClick={() => onUpdateStatus(order.id, prev)}
                      className="min-h-[42px] rounded-full px-3 py-2 text-[12px] font-medium text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer whitespace-nowrap"
                    >
                      بازگشت
                    </button>
                  )}
                </div>
              </AppCard>
            );
          })}
        </div>
      )}
    </div>
  );
}

function GiftsTab({
  gifts,
  onSaveGift,
  onDeleteGift,
}: {
  gifts: Gift[];
  onSaveGift: AdminScreenProps['onSaveGift'];
  onDeleteGift: (id: string) => void;
}) {
  const [editingGift, setEditingGift] = useState<Gift | null>(null);
  const [pendingDeleteGift, setPendingDeleteGift] = useState<Gift | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [priceText, setPriceText] = useState('');
  const [category, setCategory] = useState<string>('flowers');
  const [sellerName, setSellerName] = useState<string>(DEFAULT_SELLER_NAME);
  const [feedback, setFeedback] = useState<{ text: string; isError: boolean } | null>(null);

  const fillForm = (gift: Gift) => {
    setEditingGift(gift);
    setName(gift.name);
    setDescription(gift.description);
    setPriceText(String(gift.price));
    setCategory(normalizeGiftCategoryKey(gift.category));
    setSellerName(gift.sellerName || DEFAULT_SELLER_NAME);
    setFeedback(null);
  };

  const clearForm = () => {
    setEditingGift(null);
    setName('');
    setDescription('');
    setPriceText('');
    setCategory('flowers');
    setSellerName(DEFAULT_SELLER_NAME);
    setFeedback(null);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const digitsOnly = fromPersianDigits(priceText).replace(/\D/g, '');
    const price = digitsOnly ? Number(digitsOnly) : NaN;
    if (!name.trim() || !description.trim() || !Number.isFinite(price) || price <= 0) {
      setFeedback({ text: 'نام، توضیحات و قیمت معتبر وارد کنید.', isError: true });
      return;
    }
    const wasEditing = editingGift !== null;
    onSaveGift(
      editingGift?.id ?? null,
      name.trim(),
      description.trim(),
      price,
      category,
      sellerName.trim() || DEFAULT_SELLER_NAME
    );
    clearForm();
    setFeedback({
      text: wasEditing ? 'هدیه به‌روزرسانی شد.' : 'هدیه اضافه شد.',
      isError: false,
    });
  };

  const query = searchQuery.trim().toLowerCase();
  const visibleGifts = !query
    ? gifts
    : gifts.filter(
        (g) =>
          g.name.toLowerCase().includes(query) ||
          g.sellerName.toLowerCase().includes(query)
      );

  return (
    <div className="flex flex-col gap-3">
      <AppCard>
        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <h2 className="text-[16px] font-bold text-[var(--on-surface)]">
            {editingGift ? 'ویرایش هدیه' : 'افزودن هدیه'}
          </h2>
          <OutlinedField label="نام هدیه" value={name} onChange={setName} required />
          <OutlinedField
            label="توضیحات"
            value={description}
            onChange={setDescription}
            multiline
            required
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <OutlinedField
              label="قیمت (تومان)"
              value={priceText}
              onChange={setPriceText}
              dir="ltr"
              required
            />
            <OutlinedField
              label="نام فروشنده"
              value={sellerName}
              onChange={setSellerName}
            />
          </div>
          <div className="flex flex-col gap-1.5">
            <span className="text-[12px] font-medium text-[var(--on-surface-variant)]">
              دسته‌بندی
            </span>
            <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
              {GIFT_CATEGORIES.map((item) => {
                const selected = item.key === category;
                return (
                  <button
                    key={item.key}
                    type="button"
                    onClick={() => setCategory(item.key)}
                    className={`min-h-[38px] rounded-full px-3.5 py-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                      selected
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
                    }`}
                  >
                    {item.label}
                  </button>
                );
              })}
            </div>
          </div>

          {feedback && (
            <StatusBanner
              variant={feedback.isError ? 'error' : 'success'}
              message={feedback.text}
            />
          )}

          <div className="flex items-center gap-2">
            <button
              type="submit"
              className="min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-5 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
            >
              {editingGift ? 'ذخیره تغییرات' : 'افزودن هدیه'}
            </button>
            {editingGift && (
              <button
                type="button"
                onClick={clearForm}
                className="min-h-[44px] rounded-full px-4 py-2 text-[14px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
              >
                انصراف
              </button>
            )}
          </div>
        </form>
      </AppCard>

      <SectionHeader title={`هدیه‌ها (${toPersianDigits(visibleGifts.length)})`} />

      <OutlinedField
        label="جستجو در کاتالوگ"
        value={searchQuery}
        onChange={setSearchQuery}
        leadingIcon={Search}
        placeholder="نام هدیه یا فروشنده..."
      />

      {visibleGifts.length === 0 ? (
        <EmptyState
          icon={Search}
          title="هدیه‌ای یافت نشد"
          body="عبارت جست‌وجو را تغییر دهید."
          actionLabel={query ? 'پاک کردن جستجو' : undefined}
          onAction={query ? () => setSearchQuery('') : undefined}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {visibleGifts.map((gift) => (
            <AppCard key={gift.id}>
              <div className="flex items-center justify-between gap-3">
                <div className="min-w-0 flex-1">
                  <p className="text-[16px] font-bold text-[var(--on-surface)] truncate">
                    {gift.name}
                  </p>
                  <p className="text-[12px] text-[var(--on-surface-variant)]">
                    {gift.description}
                  </p>
                  <p className="text-[11px] text-[var(--on-surface-variant)] pt-0.5">
                    فروشنده: {gift.sellerName}
                    {gift.category ? ` · ${giftCategoryLabel(gift.category)}` : ''}
                  </p>
                </div>
                <span className="text-[14px] font-medium text-[var(--primary)] whitespace-nowrap tabular-nums">
                  {toToman(gift.price)}
                </span>
              </div>
              <hr className="border-[var(--outline)]" />
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => fillForm(gift)}
                  className="min-h-[40px] px-3 rounded-full text-[13px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
                >
                  ویرایش
                </button>
                <button
                  type="button"
                  onClick={() => setPendingDeleteGift(gift)}
                  className="min-h-[40px] px-3 rounded-full text-[13px] font-medium text-[var(--error)] hover:bg-[var(--error-container)] transition-colors cursor-pointer"
                >
                  حذف
                </button>
              </div>
            </AppCard>
          ))}
        </div>
      )}

      <ConfirmDialog
        open={pendingDeleteGift !== null}
        title="حذف هدیه"
        message={
          pendingDeleteGift
            ? `«${pendingDeleteGift.name}» از فروشگاه حذف شود؟`
            : ''
        }
        confirmLabel="حذف"
        destructive
        onConfirm={() => {
          if (pendingDeleteGift) {
            if (editingGift?.id === pendingDeleteGift.id) {
              clearForm();
            }
            onDeleteGift(pendingDeleteGift.id);
          }
          setPendingDeleteGift(null);
        }}
        onCancel={() => setPendingDeleteGift(null)}
      />
    </div>
  );
}

function DiscountsTab({
  discounts,
  onCreateDiscount,
  onToggleDiscount,
  onDeleteDiscount,
}: {
  discounts: DiscountCode[];
  onCreateDiscount: (code: string, percent: number, expiryDate: string) => boolean;
  onToggleDiscount: (code: string) => void;
  onDeleteDiscount: (code: string) => void;
}) {
  const today = todayIsoDate();
  const [code, setCode] = useState('');
  const [percentText, setPercentText] = useState('');
  const [expiryText, setExpiryText] = useState('');
  const [pendingDeleteCode, setPendingDeleteCode] = useState<DiscountCode | null>(null);
  const [feedback, setFeedback] = useState<{ text: string; isError: boolean } | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const rawPercent = fromPersianDigits(percentText).trim();
    const percent = /^\d+$/.test(rawPercent) ? Number(rawPercent) : NaN;
    const expiry = parseDateInput(expiryText);

    if (!code.trim() || !Number.isInteger(percent) || percent < 1 || percent > 100 || !expiry) {
      setFeedback({
        text: 'کد، درصد (۱ تا ۱۰۰) و تاریخ انقضای معتبر وارد کنید.',
        isError: true,
      });
      return;
    }

    if (onCreateDiscount(code.trim(), percent, expiry)) {
      setFeedback({ text: 'کد تخفیف ایجاد شد.', isError: false });
      setCode('');
      setPercentText('');
      setExpiryText('');
    } else {
      setFeedback({ text: 'این کد تخفیف قبلاً ساخته شده است.', isError: true });
    }
  };

  return (
    <div className="flex flex-col gap-3">
      <AppCard>
        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <h2 className="text-[16px] font-bold text-[var(--on-surface)]">ایجاد کد تخفیف</h2>
          <OutlinedField label="کد" value={code} onChange={setCode} dir="ltr" required />
          <OutlinedField label="درصد (۱ تا ۱۰۰)" value={percentText} onChange={setPercentText} dir="ltr" required />
          <OutlinedField
            label="تاریخ انقضا (۱۴۰۵/۱۲/۲۹ یا 2027-03-20)"
            value={expiryText}
            onChange={setExpiryText}
            dir="ltr"
            placeholder="1405/12/29"
            required
          />
          {feedback && (
            <StatusBanner
              variant={feedback.isError ? 'error' : 'success'}
              message={feedback.text}
            />
          )}
          <button
            type="submit"
            className="w-full min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
          >
            ایجاد کد
          </button>
        </form>
      </AppCard>

      <SectionHeader title={`کدهای تخفیف (${toPersianDigits(discounts.length)})`} />

      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
        {discounts.map((discount) => {
          const usable = isDiscountUsable(discount, today);
          const expired = discount.expiryDate < today;
          return (
            <AppCard key={discount.code}>
              <div className="flex items-center justify-between gap-2">
                <div className="min-w-0">
                  <p className="text-[16px] font-bold text-[var(--on-surface)]">{discount.code}</p>
                  <p className="text-[12px] text-[var(--on-surface-variant)]">
                    تاریخ انقضا: {formatJalaliReadable(discount.expiryDate)}
                  </p>
                </div>
                <div className="flex flex-col items-end gap-1">
                  <Pill
                    text={`${toPersianDigits(discount.percent)}٪ تخفیف`}
                    bgColor="var(--primary-container)"
                    textColor="var(--on-primary-container)"
                  />
                  <Pill
                    text={usable ? 'فعال' : expired ? 'منقضی' : 'غیرفعال'}
                    bgColor={usable ? 'var(--joy-mint-container)' : 'var(--error-container)'}
                    textColor={usable ? 'var(--joy-mint-ink)' : 'var(--on-error-container)'}
                  />
                </div>
              </div>
              <hr className="border-[var(--outline)]" />
              <div className="flex items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={() => onToggleDiscount(discount.code)}
                  className="min-h-[40px] inline-flex items-center gap-1.5 px-3 rounded-full text-[13px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
                >
                  <Power className="w-4 h-4" />
                  <span>{discount.active ? 'غیرفعال کردن' : 'فعال کردن'}</span>
                </button>
                <button
                  type="button"
                  onClick={() => setPendingDeleteCode(discount)}
                  aria-label={`حذف کد ${discount.code}`}
                  className="w-10 h-10 rounded-full flex items-center justify-center text-[var(--on-surface-variant)] hover:text-[var(--error)] hover:bg-[var(--error-container)] transition-colors cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </AppCard>
          );
        })}
      </div>

      <ConfirmDialog
        open={pendingDeleteCode !== null}
        title="حذف کد تخفیف"
        message={
          pendingDeleteCode
            ? `کد تخفیف «${pendingDeleteCode.code}» حذف شود؟`
            : ''
        }
        confirmLabel="حذف"
        destructive
        onConfirm={() => {
          if (pendingDeleteCode) {
            onDeleteDiscount(pendingDeleteCode.code);
          }
          setPendingDeleteCode(null);
        }}
        onCancel={() => setPendingDeleteCode(null)}
      />
    </div>
  );
}

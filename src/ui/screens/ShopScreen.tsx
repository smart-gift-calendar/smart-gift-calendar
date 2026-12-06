import React, { useEffect, useState } from 'react';
import { Gift as GiftIcon, ReceiptText, Search, Tag } from 'lucide-react';
import { formatJalaliReadable, todayIsoDate } from '../../core/jalaliDate';
import { toPersianDigits, toToman } from '../../core/persianFormat';
import {
  BirthdayEntry,
  DiscountCode,
  Gift,
  GIFT_CATEGORIES,
  giftCategoryLabel,
  isDiscountUsable,
  normalizeGiftCategoryKey,
  Order,
  ORDER_STATUS_LABELS,
  OrderStatus,
  orderTotals,
  SessionUser,
} from '../../data/models';
import { PlaceOrderResult } from '../../data/repository';
import {
  AppCard,
  EmptyState,
  OutlinedField,
  Pill,
  ScreenIntro,
  SectionHeader,
  StatusBanner,
} from '../components/Common';

interface ShopScreenProps {
  user: SessionUser;
  gifts: Gift[];
  birthdays: BirthdayEntry[];
  orders: Order[];
  discountCodes: DiscountCode[];
  hasInviteDiscount: boolean;
  initialRecipient?: string;
  onPlaceOrder: (
    customerName: string,
    giftId: string,
    recipientName: string,
    discountCode: string
  ) => PlaceOrderResult;
}

function statusBadgeStyle(status: OrderStatus): { bg: string; text: string } {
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

export function ShopScreen({
  user,
  gifts,
  birthdays,
  orders,
  discountCodes,
  hasInviteDiscount,
  initialRecipient = '',
  onPlaceOrder,
}: ShopScreenProps) {
  const today = todayIsoDate();
  const availableDiscount = hasInviteDiscount
    ? discountCodes.find((d) => isDiscountUsable(d, today)) ?? null
    : null;

  const [selectedGiftId, setSelectedGiftId] = useState<string | null>(null);
  const [selectedCategory, setSelectedCategory] = useState<string | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [customerName, setCustomerName] = useState(user.name);
  const [recipientName, setRecipientName] = useState(initialRecipient);
  const [discountCode, setDiscountCode] = useState(availableDiscount?.code ?? '');
  const [error, setError] = useState<string | null>(null);
  const [placedOrder, setPlacedOrder] = useState<Order | null>(null);

  useEffect(() => {
    setCustomerName(user.name);
  }, [user.name]);

  useEffect(() => {
    if (initialRecipient) {
      setRecipientName(initialRecipient);
    }
  }, [initialRecipient]);

  useEffect(() => {
    if (availableDiscount?.code) {
      setDiscountCode((prev) => prev || availableDiscount.code);
    }
  }, [availableDiscount?.code]);

  const query = searchQuery.trim().toLowerCase();
  const visibleGifts = gifts.filter((g) => {
    const matchesCategory =
      selectedCategory === null || normalizeGiftCategoryKey(g.category) === selectedCategory;
    const matchesQuery =
      !query ||
      g.name.toLowerCase().includes(query) ||
      g.description.toLowerCase().includes(query) ||
      g.sellerName.toLowerCase().includes(query);
    return matchesCategory && matchesQuery;
  });

  const selectedGift =
    gifts.find((g) => g.id === selectedGiftId) ?? visibleGifts[0] ?? null;

  const trimmedCode = discountCode.trim();
  const rawMatch = trimmedCode
    ? discountCodes.find((d) => d.code.toLowerCase() === trimmedCode.toLowerCase())
    : undefined;
  const matchedDiscount = rawMatch && isDiscountUsable(rawMatch, today) ? rawMatch : undefined;

  let discountFieldError: string | undefined;
  let discountSupportingText: string | undefined;
  if (trimmedCode) {
    if (!rawMatch) {
      discountFieldError = 'کد تخفیف نامعتبر است.';
    } else if (!rawMatch.active) {
      discountFieldError = 'این کد تخفیف غیرفعال است.';
    } else if (rawMatch.expiryDate < today) {
      discountFieldError = 'این کد تخفیف منقضی شده است.';
    } else {
      discountSupportingText = `کد تخفیف ${toPersianDigits(rawMatch.percent)}٪ اعمال می‌شود.`;
    }
  }

  const subtotal = selectedGift?.price ?? 0;
  const discountPercent = matchedDiscount?.percent ?? 0;
  const discountAmount = Math.trunc((subtotal * discountPercent) / 100);
  const total = subtotal - discountAmount;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedGift) {
      setPlacedOrder(null);
      setError('یک هدیه انتخاب کنید.');
      return;
    }
    if (!customerName.trim() || !recipientName.trim()) {
      setPlacedOrder(null);
      setError('نام خود و گیرنده را وارد کنید.');
      return;
    }
    const result = onPlaceOrder(
      customerName.trim(),
      selectedGift.id,
      recipientName.trim(),
      discountCode
    );
    if (!result.ok) {
      setPlacedOrder(null);
      setError(result.error);
      return;
    }
    setError(null);
    setPlacedOrder(result.order);
    setRecipientName('');
  };

  const uniqueRecipients = Array.from(new Set(birthdays.map((b) => b.name))).slice(0, 6);

  return (
    <div className="w-full p-4 lg:p-6 flex flex-col gap-4">
      <ScreenIntro
        title="فروشگاه هدیه"
        subtitle="هدیه را انتخاب کنید، قیمت را برآورد کنید و سفارش ثبت کنید."
      />

      {availableDiscount && (
        <AppCard
          style={{
            backgroundColor: 'var(--secondary-container)',
            color: 'var(--on-secondary-container)',
          }}
        >
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <div className="flex items-center gap-2">
              <Tag className="w-5 h-5 shrink-0" />
              <p className="text-[14px] leading-[23px] font-medium">
                تخفیف دعوت فعال: {availableDiscount.code} (
                {toPersianDigits(availableDiscount.percent)}٪ تخفیف)
              </p>
            </div>
            {discountCode.trim().toUpperCase() !== availableDiscount.code && (
              <button
                type="button"
                onClick={() => {
                  setDiscountCode(availableDiscount.code);
                  setError(null);
                }}
                className="min-h-[36px] rounded-full bg-[var(--secondary)] text-[var(--on-secondary)] px-3 py-1 text-[12px] font-medium cursor-pointer"
              >
                اعمال کد
              </button>
            )}
          </div>
        </AppCard>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-start">
        {/* Gift Catalogue */}
        <div className="lg:col-span-7 flex flex-col gap-3">
          <SectionHeader title="هدیه‌ها" />
          <OutlinedField
            label="جستجوی هدیه"
            value={searchQuery}
            onChange={setSearchQuery}
            leadingIcon={Search}
            placeholder="نام هدیه، توضیحات یا فروشنده..."
          />

          {/* Category Filter Chips */}
          <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
            <button
              type="button"
              onClick={() => setSelectedCategory(null)}
              className={`min-h-[40px] rounded-full px-3.5 py-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                selectedCategory === null
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
              }`}
            >
              همه ({toPersianDigits(gifts.length)})
            </button>
            {GIFT_CATEGORIES.map((cat) => {
              const active = selectedCategory === cat.key;
              return (
                <button
                  key={cat.key}
                  type="button"
                  onClick={() => setSelectedCategory(cat.key)}
                  className={`min-h-[40px] rounded-full px-3.5 py-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                    active
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
                  }`}
                >
                  {cat.label}
                </button>
              );
            })}
          </div>

          {visibleGifts.length === 0 ? (
            <EmptyState
              icon={query || selectedCategory ? Search : GiftIcon}
              title={
                query || selectedCategory
                  ? 'هدیه‌ای با این مشخصات پیدا نشد.'
                  : 'هنوز هدیه‌ای در فروشگاه نیست'
              }
              body={
                query || selectedCategory
                  ? 'عبارت جستجو یا دسته‌بندی را تغییر دهید.'
                  : 'از منوی حساب کاربری می‌توانید به عنوان فروشنده هدیه ثبت کنید.'
              }
              actionLabel={query || selectedCategory ? 'پاک کردن فیلترها' : undefined}
              onAction={
                query || selectedCategory
                  ? () => {
                      setSearchQuery('');
                      setSelectedCategory(null);
                    }
                  : undefined
              }
            />
          ) : (
            <div className="flex flex-col gap-2.5">
              {visibleGifts.map((gift) => {
                const selected = gift.id === selectedGift?.id;
                return (
                  <button
                    key={gift.id}
                    type="button"
                    onClick={() => {
                      setSelectedGiftId(gift.id);
                      setPlacedOrder(null);
                      setError(null);
                    }}
                    className={`w-full rounded-[24px] bg-[var(--surface)] p-4 flex items-center gap-3 text-right transition-colors cursor-pointer ${
                      selected
                        ? 'border-2 border-[var(--primary)]'
                        : 'border border-[var(--outline)] hover:border-[var(--primary)]/50'
                    }`}
                  >
                    <div className="w-[46px] h-[46px] rounded-full bg-[var(--primary-container)] text-[var(--primary)] flex items-center justify-center shrink-0">
                      <GiftIcon className="w-5 h-5" />
                    </div>
                    <div className="flex-1 min-w-0 flex flex-col gap-0.5">
                      <span className="text-[16px] font-bold text-[var(--on-surface)] truncate">
                        {gift.name}
                      </span>
                      <span className="text-[12px] text-[var(--on-surface-variant)]">
                        {gift.description}
                      </span>
                      <span className="text-[11px] text-[var(--on-surface-variant)]">
                        فروشنده: {gift.sellerName}
                        {gift.category ? ` · ${giftCategoryLabel(gift.category)}` : ''}
                      </span>
                      <span className="text-[14px] font-medium text-[var(--primary)] pt-0.5 tabular-nums">
                        {toToman(gift.price)}
                      </span>
                    </div>
                    <span
                      className={`w-5 h-5 rounded-full border-2 flex items-center justify-center shrink-0 ${
                        selected
                          ? 'border-[var(--primary)]'
                          : 'border-[var(--on-surface-variant)]'
                      }`}
                    >
                      {selected && (
                        <span className="w-2.5 h-2.5 rounded-full bg-[var(--primary)]" />
                      )}
                    </span>
                  </button>
                );
              })}
            </div>
          )}
        </div>

        {/* Order Details & Price Estimate */}
        <div className="lg:col-span-5 lg:sticky lg:top-20">
          <AppCard>
            <form onSubmit={handleSubmit} className="flex flex-col gap-3">
              <h2 className="text-[16px] font-bold text-[var(--on-surface)]">جزئیات سفارش</h2>
              <OutlinedField
                label="نام شما"
                value={customerName}
                onChange={(v) => {
                  setCustomerName(v);
                  setPlacedOrder(null);
                  setError(null);
                }}
                required
              />
              <OutlinedField
                label="گیرنده"
                value={recipientName}
                onChange={(v) => {
                  setRecipientName(v);
                  setPlacedOrder(null);
                  setError(null);
                }}
                required
              />
              {uniqueRecipients.length > 0 && (
                <div className="flex flex-col gap-1">
                  <span className="text-[11px] text-[var(--on-surface-variant)] px-1">
                    انتخاب سریع از تقویم:
                  </span>
                  <div className="flex flex-wrap gap-1.5">
                    {uniqueRecipients.map((person) => {
                      const active = recipientName.trim() === person;
                      return (
                        <button
                          key={person}
                          type="button"
                          onClick={() => {
                            setRecipientName(person);
                            setPlacedOrder(null);
                            setError(null);
                          }}
                          className={`min-h-[34px] rounded-full px-3 py-1 text-[12px] font-medium transition-colors cursor-pointer ${
                            active
                              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                              : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)] hover:bg-[var(--primary-container)]'
                          }`}
                        >
                          {person}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}
              <OutlinedField
                label="کد تخفیف (اختیاری)"
                value={discountCode}
                onChange={(v) => {
                  setDiscountCode(v);
                  setPlacedOrder(null);
                  setError(null);
                }}
                dir="ltr"
                placeholder="FRIEND10"
                errorText={discountFieldError}
                supportingText={discountSupportingText}
              />

              <hr className="border-[var(--outline)]" />

              <div className="flex flex-col gap-1">
                <h3 className="text-[14px] font-bold text-[var(--on-surface)]">برآورد قیمت</h3>
                <p className="text-[12px] text-[var(--on-surface-variant)] tabular-nums">
                  جمع جزء: {toToman(subtotal)}
                </p>
                <p className="text-[12px] text-[var(--on-surface-variant)] tabular-nums">
                  تخفیف: {toPersianDigits(discountPercent)}٪ (-{toToman(discountAmount)})
                </p>
                <p className="text-[16px] font-bold text-[var(--primary)] tabular-nums pt-0.5">
                  جمع کل: {toToman(total)}
                </p>
              </div>

              {error && <StatusBanner variant="error" message={error} />}
              {placedOrder && (
                <StatusBanner
                  variant="success"
                  message={`سفارش برای ${placedOrder.recipientName} ثبت شد! جمع کل: ${toToman(orderTotals(placedOrder).total)}`}
                />
              )}

              <button
                type="submit"
                className="w-full min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
              >
                ثبت سفارش
              </button>
            </form>
          </AppCard>
        </div>
      </div>

      {/* User Order History (FR-13) */}
      <SectionHeader title={`سفارش‌های من (${toPersianDigits(orders.length)})`} />
      {orders.length === 0 ? (
        <EmptyState
          icon={ReceiptText}
          title="هنوز سفارشی ثبت نکرده‌اید"
          body="پس از انتخاب هدیه و ثبت سفارش، وضعیت پردازش و ارسال اینجا نمایش داده می‌شود."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {orders.map((order) => {
            const badge = statusBadgeStyle(order.status);
            const { total: orderTotal } = orderTotals(order);
            return (
              <AppCard key={order.id}>
                <div className="flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-[15px] font-bold text-[var(--on-surface)] truncate">
                      {order.gift.name} برای {order.recipientName}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)]">
                      تاریخ ثبت: {formatJalaliReadable(order.createdAt)}
                      {order.discountPercent > 0
                        ? ` · تخفیف ${toPersianDigits(order.discountPercent)}٪`
                        : ''}
                    </p>
                  </div>
                  <Pill
                    text={ORDER_STATUS_LABELS[order.status]}
                    bgColor={badge.bg}
                    textColor={badge.text}
                  />
                </div>
                <p className="text-[14px] font-bold text-[var(--primary)] tabular-nums">
                  {toToman(orderTotal)}
                </p>
              </AppCard>
            );
          })}
        </div>
      )}
    </div>
  );
}

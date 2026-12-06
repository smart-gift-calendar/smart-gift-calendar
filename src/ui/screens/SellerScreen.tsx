import React, { useState } from 'react';
import { Gift as GiftIcon } from 'lucide-react';
import {
  compactToman,
  fromPersianDigits,
  toPersianDigits,
  toToman,
} from '../../core/persianFormat';
import {
  Gift,
  GIFT_CATEGORIES,
  giftCategoryLabel,
  normalizeGiftCategoryKey,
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

interface SellerScreenProps {
  sellerId: number;
  sellerName: string;
  gifts: Gift[];
  onSaveGift: (
    id: string | null,
    name: string,
    description: string,
    price: number,
    category: string
  ) => void;
  onDeleteGift: (id: string) => void;
}

export function SellerScreen({
  sellerId,
  sellerName,
  gifts,
  onSaveGift,
  onDeleteGift,
}: SellerScreenProps) {
  const myGifts = gifts.filter((g) =>
    g.sellerId !== undefined
      ? g.sellerId === sellerId
      : g.sellerName.toLowerCase() === sellerName.toLowerCase()
  );
  const catalogueValue = myGifts.reduce((sum, g) => sum + g.price, 0);

  const [editingGift, setEditingGift] = useState<Gift | null>(null);
  const [pendingDeleteGift, setPendingDeleteGift] = useState<Gift | null>(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [priceText, setPriceText] = useState('');
  const [category, setCategory] = useState<string>('flowers');
  const [feedback, setFeedback] = useState<{ text: string; isError: boolean } | null>(null);

  const fillForm = (gift: Gift) => {
    setEditingGift(gift);
    setName(gift.name);
    setDescription(gift.description);
    setPriceText(String(gift.price));
    setCategory(normalizeGiftCategoryKey(gift.category));
    setFeedback(null);
  };

  const clearForm = () => {
    setEditingGift(null);
    setName('');
    setDescription('');
    setPriceText('');
    setCategory('flowers');
    setFeedback(null);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const digitsOnly = fromPersianDigits(priceText).replace(/\D/g, '');
    const price = digitsOnly ? Number(digitsOnly) : NaN;
    if (!name.trim() || !description.trim() || !Number.isFinite(price) || price <= 0) {
      setFeedback({
        text: 'نام، توضیحات، نام فروشنده و قیمت معتبر وارد کنید.',
        isError: true,
      });
      return;
    }

    const wasEditing = editingGift !== null;
    onSaveGift(
      editingGift?.id ?? null,
      name.trim(),
      description.trim(),
      price,
      category.trim()
    );
    clearForm();
    setFeedback({
      text: wasEditing ? 'هدیه شما به‌روزرسانی شد.' : 'هدیه شما در فروشگاه ثبت شد.',
      isError: false,
    });
  };

  return (
    <div className="w-full p-4 lg:p-6 flex flex-col gap-4">
      <ScreenIntro
        title="هدیه‌های من"
        subtitle="گل، شکلات یا هر هدیه دیگری را با قیمت ثبت کنید تا در فروشگاه نمایش داده شود."
      />

      {/* Summary Banner */}
      <AppCard style={{ backgroundColor: 'var(--joy-rose-container)' }}>
        <p
          className="text-[16px] font-bold tabular-nums"
          style={{ color: 'var(--joy-rose-ink)' }}
        >
          {toPersianDigits(myGifts.length)} هدیه ثبت‌شده · ارزش فهرست {compactToman(catalogueValue)}
        </p>
        <p className="text-[12px] leading-5" style={{ color: 'var(--joy-rose-ink)' }}>
          این بخش یک سرویس داخل حساب شماست؛ تعداد پنل‌های برنامه همان سه پنل کاربر، مدیر و سازمان است.
        </p>
      </AppCard>

      {/* Add / Edit Seller Gift Form */}
      <AppCard>
        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <h2 className="text-[16px] font-bold text-[var(--on-surface)]">
            {editingGift ? 'ویرایش هدیه من' : 'ثبت هدیه جدید'}
          </h2>
          <OutlinedField label="نام هدیه" value={name} onChange={setName} required />
          <OutlinedField
            label="توضیحات"
            value={description}
            onChange={setDescription}
            multiline
            required
          />
          <OutlinedField
            label="نام فروشنده"
            value={sellerName}
            readOnly
            supportingText="این بخش یک سرویس داخل حساب شماست؛ تعداد پنل‌های برنامه همان سه پنل کاربر، مدیر و سازمان است."
          />
          <OutlinedField
            label="قیمت (تومان)"
            value={priceText}
            onChange={setPriceText}
            dir="ltr"
            required
          />

          <div className="flex flex-col gap-1.5">
            <span className="text-[14px] font-medium text-[var(--on-surface)]">
              دستهٔ هدیه
            </span>
            <div className="flex items-center gap-1.5 overflow-x-auto pb-1">
              {GIFT_CATEGORIES.map((item) => {
                const selected =
                  item.key === category ||
                  (item.key === 'other' && !GIFT_CATEGORIES.some((c) => c.key === category));
                return (
                  <button
                    key={item.key}
                    type="button"
                    onClick={() => setCategory(item.key)}
                    className={`min-h-[40px] rounded-full px-4 py-2 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                      selected
                        ? 'bg-[var(--primary-container)] text-[var(--on-primary-container)] font-bold'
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
              {editingGift ? 'ذخیره تغییرات' : 'ثبت هدیه جدید'}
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

      <SectionHeader title="فهرست هدیه‌های من" />

      {myGifts.length === 0 ? (
        <AppCard>
          <EmptyState
            icon={GiftIcon}
            title="فهرست هدیه‌های من"
            body="هنوز هدیه‌ای ثبت نکرده‌ید. اولین گل یا هدیه خود را اضافه کنید."
          />
        </AppCard>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {myGifts.map((gift) => (
            <AppCard key={gift.id}>
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0 flex-1">
                  <p className="text-[16px] font-bold text-[var(--on-surface)] truncate">
                    {gift.name}
                  </p>
                  <p className="text-[12px] text-[var(--on-surface-variant)]">
                    {gift.description}
                  </p>
                  <p className="text-[12px] text-[var(--on-surface-variant)] pt-0.5">
                    فروشنده: {gift.sellerName}
                  </p>
                </div>
                <Pill
                  text={giftCategoryLabel(gift.category)}
                  bgColor="var(--joy-mint-container)"
                  textColor="var(--joy-mint-ink)"
                />
              </div>
              <p className="text-[14px] font-bold text-[var(--primary)] pt-1 tabular-nums">
                {toToman(gift.price)}
              </p>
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
            ? `«${pendingDeleteGift.name}» از فهرست شما و فروشگاه حذف شود؟`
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

import React, { useState } from 'react';
import {
  Building2,
  CalendarDays,
  CheckCircle2,
  FileSpreadsheet,
  Gift as GiftIcon,
  Pencil,
  ReceiptText,
  Trash2,
} from 'lucide-react';
import {
  formatJalaliNumeric,
  formatJalaliReadable,
  jalaliDay,
  jalaliMonthName,
  parseDateInput,
  todayIsoDate,
} from '../../core/jalaliDate';
import { daysUntil, nextOccurrence } from '../../core/occasionDates';
import { toPersianDigits, toToman } from '../../core/persianFormat';
import {
  COMPANY_EVENT_TYPE_LABELS,
  CompanyEvent,
  CompanyEventType,
  Gift,
  Order,
  ORDER_STATUS_LABELS,
  OrderStatus,
  orderTotals,
  SessionUser,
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

interface CompanyScreenProps {
  user: SessionUser;
  events: CompanyEvent[];
  gifts: Gift[];
  orders: Order[];
  onAddEvent: (
    employeeName: string,
    type: CompanyEventType,
    date: string,
    companyName: string
  ) => void;
  onUpdateEvent: (
    id: string,
    employeeName: string,
    type: CompanyEventType,
    date: string,
    companyName: string
  ) => void;
  onDeleteEvent: (id: string) => void;
  onBulkAddEvents: (
    events: Array<{
      employeeName: string;
      type: CompanyEventType;
      date: string;
      companyName: string;
    }>
  ) => void;
  onPlaceOrder: (companyName: string, giftId: string, recipientName: string) => Order | null;
}

const EVENT_TYPES: CompanyEventType[] = ['BIRTHDAY', 'ANNIVERSARY', 'OTHER'];

function parseBulkEventType(raw: string): CompanyEventType {
  const text = raw.trim().toLowerCase();
  if (text.includes('سالگرد') || text.includes('ازدواج') || text === 'anniversary') {
    return 'ANNIVERSARY';
  }
  if (text.includes('سایر') || text === 'other') {
    return 'OTHER';
  }
  return 'BIRTHDAY';
}

function orderStatusBadge(status: OrderStatus): { bg: string; text: string } {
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

export function CompanyScreen({
  user,
  events,
  gifts,
  orders,
  onAddEvent,
  onUpdateEvent,
  onDeleteEvent,
  onBulkAddEvents,
  onPlaceOrder,
}: CompanyScreenProps) {
  const today = todayIsoDate();
  const defaultCompany =
    events[0]?.companyName ||
    (user.name.trim().toLowerCase() === 'company' ? 'شرکت آفتاب' : user.name);

  const [companyName, setCompanyName] = useState(defaultCompany);
  const [employeeName, setEmployeeName] = useState('');
  const [dateText, setDateText] = useState('');
  const [eventType, setEventType] = useState<CompanyEventType>('BIRTHDAY');
  const [editingEvent, setEditingEvent] = useState<CompanyEvent | null>(null);
  const [pendingDelete, setPendingDelete] = useState<CompanyEvent | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const [showBulkImport, setShowBulkImport] = useState(false);
  const [bulkText, setBulkText] = useState('');
  const [bulkFeedback, setBulkFeedback] = useState<{ text: string; isError: boolean } | null>(null);

  const [selectedGiftId, setSelectedGiftId] = useState<string | null>(null);
  const [recipientName, setRecipientName] = useState('');
  const [orderError, setOrderError] = useState<string | null>(null);
  const [placedOrder, setPlacedOrder] = useState<Order | null>(null);

  const sortedEvents = [...events].sort(
    (a, b) => daysUntil(a.date, today) - daysUntil(b.date, today)
  );
  const soonCount = events.filter((e) => daysUntil(e.date, today) <= 30).length;
  const selectedGift = gifts.find((g) => g.id === selectedGiftId) ?? gifts[0] ?? null;

  const resetEventForm = () => {
    setEditingEvent(null);
    setEmployeeName('');
    setDateText('');
    setEventType('BIRTHDAY');
    setFormError(null);
  };

  const handleSaveEvent = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedDate = parseDateInput(dateText);
    if (!companyName.trim() || !employeeName.trim() || !parsedDate) {
      setFormError('نام شرکت، کارمند و تاریخ معتبر وارد کنید.');
      return;
    }
    if (editingEvent) {
      onUpdateEvent(
        editingEvent.id,
        employeeName.trim(),
        eventType,
        parsedDate,
        companyName.trim()
      );
    } else {
      onAddEvent(employeeName.trim(), eventType, parsedDate, companyName.trim());
    }
    resetEventForm();
  };

  const handleBulkSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!companyName.trim()) {
      setBulkFeedback({ text: 'ابتدا نام شرکت را مشخص کنید.', isError: true });
      return;
    }
    const lines = bulkText
      .split(/\r?\n/)
      .map((l) => l.trim())
      .filter(Boolean);
    if (lines.length === 0) {
      setBulkFeedback({ text: 'حداقل یک سطر وارد کنید.', isError: true });
      return;
    }

    const parsedEvents: Array<{
      employeeName: string;
      type: CompanyEventType;
      date: string;
      companyName: string;
    }> = [];

    for (let i = 0; i < lines.length; i++) {
      const parts = lines[i].split(/[،,|؛]/).map((p) => p.trim());
      if (parts.length < 2) {
        setBulkFeedback({
          text: `سطر ${toPersianDigits(i + 1)} معتبر نیست. قالب: نام کارمند، نوع (تولد/سالگرد)، تاریخ`,
          isError: true,
        });
        return;
      }
      const empName = parts[0];
      const rawType = parts.length >= 3 ? parts[1] : 'تولد';
      const rawDate = parts.length >= 3 ? parts[2] : parts[1];
      const isoDate = parseDateInput(rawDate);
      if (!empName || !isoDate) {
        setBulkFeedback({
          text: `تاریخ یا نام در سطر ${toPersianDigits(i + 1)} نامعتبر است.`,
          isError: true,
        });
        return;
      }
      parsedEvents.push({
        employeeName: empName,
        type: parseBulkEventType(rawType),
        date: isoDate,
        companyName: companyName.trim(),
      });
    }

    onBulkAddEvents(parsedEvents);
    setBulkText('');
    setBulkFeedback({
      text: `${toPersianDigits(parsedEvents.length)} رویداد با موفقیت ثبت شد.`,
      isError: false,
    });
  };

  const handlePlaceOrder = (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedGift || !recipientName.trim() || !companyName.trim()) {
      setPlacedOrder(null);
      setOrderError('هدیه را انتخاب کنید و گیرنده/شرکت را وارد کنید.');
      return;
    }
    const order = onPlaceOrder(companyName.trim(), selectedGift.id, recipientName.trim());
    if (!order) {
      setOrderError('هدیه را انتخاب کنید و گیرنده/شرکت را وارد کنید.');
      return;
    }
    setOrderError(null);
    setPlacedOrder(order);
    setRecipientName('');
  };

  const uniqueEmployees = Array.from(new Set(events.map((ev) => ev.employeeName))).slice(0, 8);

  return (
    <div className="w-full p-4 lg:p-6 flex flex-col gap-4">
      <ScreenIntro
        title="پنل سازمان"
        subtitle="مدیریت تولدها/سالگردهای کارکنان و سفارش هدیه."
      />

      {/* Company KPIs */}
      <div className="grid grid-cols-3 gap-2.5">
        <AppCard className="!p-3">
          <Building2 className="w-5 h-5 text-[var(--primary)]" />
          <span className="text-[16px] font-bold text-[var(--on-surface)] tabular-nums">
            {toPersianDigits(events.length)}
          </span>
          <span className="text-[11px] text-[var(--on-surface-variant)] truncate">
            رویدادهای کارکنان
          </span>
        </AppCard>
        <AppCard className="!p-3">
          <CalendarDays className="w-5 h-5 text-[var(--primary)]" />
          <span className="text-[16px] font-bold text-[var(--on-surface)] tabular-nums">
            {toPersianDigits(soonCount)}
          </span>
          <span className="text-[11px] text-[var(--on-surface-variant)] truncate">
            ۳۰ روز آینده
          </span>
        </AppCard>
        <AppCard className="!p-3">
          <ReceiptText className="w-5 h-5 text-[var(--primary)]" />
          <span className="text-[16px] font-bold text-[var(--on-surface)] tabular-nums">
            {toPersianDigits(orders.length)}
          </span>
          <span className="text-[11px] text-[var(--on-surface-variant)] truncate">
            سفارش‌های سازمان
          </span>
        </AppCard>
      </div>

      {/* Add / Edit Employee Event Form */}
      <AppCard>
        <form onSubmit={handleSaveEvent} className="flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2 flex-wrap">
            <h2 className="text-[16px] font-bold text-[var(--on-surface)]">
              {editingEvent ? 'ویرایش رویداد کارمند' : 'افزودن رویداد کارمند'}
            </h2>
            <button
              type="button"
              onClick={() => {
                setShowBulkImport((prev) => !prev);
                setBulkFeedback(null);
              }}
              className="min-h-[38px] inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-[12px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
            >
              <FileSpreadsheet className="w-4 h-4" />
              <span>{showBulkImport ? 'بستن ورود گروهی' : 'ثبت گروهی کارکنان'}</span>
            </button>
          </div>

          <OutlinedField
            label="نام شرکت"
            value={companyName}
            onChange={setCompanyName}
            required
          />
          <OutlinedField
            label="نام کارمند"
            value={employeeName}
            onChange={setEmployeeName}
            required
          />
          <div className="flex flex-col gap-1.5">
            <span className="text-[12px] font-medium text-[var(--on-surface-variant)]">
              نوع رویداد
            </span>
            <div className="flex flex-wrap gap-2">
              {EVENT_TYPES.map((type) => {
                const selected = eventType === type;
                return (
                  <button
                    key={type}
                    type="button"
                    onClick={() => setEventType(type)}
                    className={`min-h-[40px] rounded-full px-3.5 py-2 text-[12px] font-medium transition-colors cursor-pointer ${
                      selected
                        ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                        : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
                    }`}
                  >
                    {COMPANY_EVENT_TYPE_LABELS[type]}
                  </button>
                );
              })}
            </div>
          </div>
          <OutlinedField
            label="تاریخ (۱۴۰۵/۰۹/۱۲ یا 2026-12-03)"
            value={dateText}
            onChange={setDateText}
            dir="ltr"
            placeholder="1405/09/12"
            required
          />
          {formError && <StatusBanner variant="error" message={formError} />}
          <div className="flex items-center gap-2">
            <button
              type="submit"
              className="flex-1 min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
            >
              {editingEvent ? 'ذخیره تغییرات' : 'افزودن رویداد'}
            </button>
            {editingEvent && (
              <button
                type="button"
                onClick={resetEventForm}
                className="min-h-[44px] rounded-full px-4 py-2 text-[14px] font-medium text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
              >
                انصراف
              </button>
            )}
          </div>
        </form>
      </AppCard>

      {/* Bulk Employee Import (FR-18) */}
      {showBulkImport && (
        <AppCard style={{ backgroundColor: 'var(--surface-container-low)' }}>
          <form onSubmit={handleBulkSubmit} className="flex flex-col gap-3">
            <h3 className="text-[15px] font-bold text-[var(--on-surface)]">
              ثبت گروهی رویداد کارکنان
            </h3>
            <p className="text-[12px] text-[var(--on-surface-variant)]">
              در هر سطر به قالب <span className="font-bold">نام کارمند، نوع (تولد یا سالگرد)، تاریخ</span> وارد کنید.
            </p>
            <OutlinedField
              label="فهرست کارکنان"
              value={bulkText}
              onChange={(v) => {
                setBulkText(v);
                setBulkFeedback(null);
              }}
              multiline
              placeholder={'زهرا محمدی، تولد، ۱۴۰۵/۰۴/۱۵\nحسین رضایی، سالگرد، ۱۴۰۵/۰۷/۲۰'}
            />
            {bulkFeedback && (
              <StatusBanner
                variant={bulkFeedback.isError ? 'error' : 'success'}
                message={bulkFeedback.text}
              />
            )}
            <button
              type="submit"
              className="min-h-[44px] rounded-full bg-[var(--secondary)] text-[var(--on-secondary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
            >
              ثبت گروهی
            </button>
          </form>
        </AppCard>
      )}

      {/* Employee Events List */}
      <SectionHeader title="رویدادهای کارکنان" />

      {sortedEvents.length === 0 ? (
        <EmptyState
          icon={CalendarDays}
          title="هنوز مناسبتی ثبت نشده است"
          body="از فرم بالا رویداد کارمند اضافه کنید یا به صورت گروهی وارد کنید."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {sortedEvents.map((event) => {
            const upcomingIso = nextOccurrence(event.date, today);
            const days = daysUntil(event.date, today);
            const daysColor =
              days === 0
                ? 'var(--joy-rose-ink)'
                : days <= 3
                  ? 'var(--joy-amber-ink)'
                  : 'var(--joy-mint-ink)';
            return (
              <AppCard key={event.id}>
                <div className="flex items-center gap-2.5">
                  <div className="w-[50px] h-[50px] rounded-[16px] bg-[var(--primary-container)] text-[var(--on-primary-container)] flex flex-col items-center justify-center shrink-0">
                    <span className="text-[16px] font-bold leading-5 tabular-nums">
                      {jalaliDay(upcomingIso)}
                    </span>
                    <span className="text-[11px] leading-4">
                      {jalaliMonthName(upcomingIso)}
                    </span>
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className="text-[16px] font-bold text-[var(--on-surface)] truncate">
                      {event.employeeName}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)] truncate">
                      شرکت: {event.companyName}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)]">
                      {formatJalaliReadable(upcomingIso)}
                    </p>
                  </div>
                  <div className="flex flex-col items-end gap-1 shrink-0">
                    <Pill
                      text={COMPANY_EVENT_TYPE_LABELS[event.type]}
                      bgColor="var(--secondary-container)"
                      textColor="var(--on-secondary-container)"
                    />
                    <span className="text-[11px] font-medium" style={{ color: daysColor }}>
                      {days === 0 ? 'امروز!' : `${toPersianDigits(days)} روز دیگر`}
                    </span>
                  </div>
                </div>
                <hr className="border-[var(--outline)]" />
                <div className="flex items-center justify-between gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setRecipientName(event.employeeName);
                      setPlacedOrder(null);
                    }}
                    className="min-h-[38px] px-3 rounded-full text-[12px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
                  >
                    انتخاب برای سفارش هدیه
                  </button>
                  <div className="flex items-center gap-1">
                    <button
                      type="button"
                      onClick={() => {
                        setEditingEvent(event);
                        setCompanyName(event.companyName);
                        setEmployeeName(event.employeeName);
                        setEventType(event.type);
                        setDateText(formatJalaliNumeric(event.date));
                        setFormError(null);
                      }}
                      aria-label={`ویرایش ${event.employeeName}`}
                      className="w-10 h-10 rounded-full flex items-center justify-center text-[var(--on-surface-variant)] hover:text-[var(--primary)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
                    >
                      <Pencil className="w-4 h-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setPendingDelete(event)}
                      aria-label={`حذف ${event.employeeName}`}
                      className="w-10 h-10 rounded-full flex items-center justify-center text-[var(--on-surface-variant)] hover:text-[var(--error)] hover:bg-[var(--error-container)] transition-colors cursor-pointer"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              </AppCard>
            );
          })}
        </div>
      )}

      {/* Corporate Gift Ordering */}
      <SectionHeader title="سفارش هدیه برای رویداد شرکتی" />

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
        {gifts.map((gift) => {
          const selected = gift.id === selectedGift?.id;
          return (
            <button
              key={gift.id}
              type="button"
              onClick={() => {
                setSelectedGiftId(gift.id);
                setPlacedOrder(null);
                setOrderError(null);
              }}
              className={`w-full rounded-[16px] bg-[var(--surface)] p-3 flex items-center gap-2.5 text-right transition-colors cursor-pointer ${
                selected
                  ? 'border-2 border-[var(--primary)]'
                  : 'border border-[var(--outline)]'
              }`}
            >
              <div className="w-10 h-10 rounded-full bg-[var(--primary-container)] text-[var(--primary)] flex items-center justify-center shrink-0">
                <GiftIcon className="w-5 h-5" />
              </div>
              <div className="flex-1 min-w-0">
                <p className="text-[14px] font-bold text-[var(--on-surface)] truncate">
                  {gift.name}
                </p>
                <p className="text-[12px] text-[var(--primary)] tabular-nums">
                  {toToman(gift.price)}
                </p>
              </div>
              <CheckCircle2
                className="w-5 h-5 shrink-0"
                style={{ color: selected ? 'var(--primary)' : 'var(--outline)' }}
              />
            </button>
          );
        })}
      </div>

      <AppCard>
        <form onSubmit={handlePlaceOrder} className="flex flex-col gap-3">
          <OutlinedField
            label="کارمند گیرنده"
            value={recipientName}
            onChange={(v) => {
              setRecipientName(v);
              setPlacedOrder(null);
              setOrderError(null);
            }}
            required
          />
          {uniqueEmployees.length > 0 && (
            <div className="flex flex-wrap gap-1.5">
              {uniqueEmployees.map((emp) => (
                <button
                  key={emp}
                  type="button"
                  onClick={() => {
                    setRecipientName(emp);
                    setPlacedOrder(null);
                    setOrderError(null);
                  }}
                  className={`min-h-[34px] rounded-full px-3 py-1 text-[12px] font-medium transition-colors cursor-pointer ${
                    recipientName.trim() === emp
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)] hover:bg-[var(--primary-container)]'
                  }`}
                >
                  {emp}
                </button>
              ))}
            </div>
          )}
          {orderError && <StatusBanner variant="error" message={orderError} />}
          {placedOrder && (
            <StatusBanner
              variant="success"
              message={`سفارش شرکتی برای ${placedOrder.recipientName} ثبت شد! جمع کل: ${toToman(orderTotals(placedOrder).total)}`}
            />
          )}
          <button
            type="submit"
            className="w-full min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
          >
            ثبت سفارش شرکتی
          </button>
        </form>
      </AppCard>

      {/* Corporate Order History */}
      <SectionHeader title={`سفارش‌های سازمان (${toPersianDigits(orders.length)})`} />
      {orders.length === 0 ? (
        <EmptyState
          icon={ReceiptText}
          title="هنوز سفارش شرکتی ثبت نشده است"
          body="پس از ثبت سفارش برای کارکنان، وضعیت پیگیری سفارش اینجا نمایش داده می‌شود."
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {orders.map((order) => {
            const badge = orderStatusBadge(order.status);
            return (
              <AppCard key={order.id}>
                <div className="flex items-center justify-between gap-2">
                  <div className="min-w-0">
                    <p className="text-[15px] font-bold text-[var(--on-surface)] truncate">
                      {order.gift.name} برای {order.recipientName}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)]">
                      تاریخ ثبت: {formatJalaliReadable(order.createdAt)}
                    </p>
                  </div>
                  <Pill
                    text={ORDER_STATUS_LABELS[order.status]}
                    bgColor={badge.bg}
                    textColor={badge.text}
                  />
                </div>
                <p className="text-[14px] font-bold text-[var(--primary)] tabular-nums">
                  {toToman(orderTotals(order).total)}
                </p>
              </AppCard>
            );
          })}
        </div>
      )}

      <ConfirmDialog
        open={pendingDelete !== null}
        title="حذف رویداد کارمند"
        message={
          pendingDelete
            ? `رویداد «${pendingDelete.employeeName}» حذف شود؟`
            : ''
        }
        confirmLabel="حذف"
        destructive
        onConfirm={() => {
          if (pendingDelete) {
            if (editingEvent?.id === pendingDelete.id) {
              resetEventForm();
            }
            onDeleteEvent(pendingDelete.id);
          }
          setPendingDelete(null);
        }}
        onCancel={() => setPendingDelete(null)}
      />
    </div>
  );
}

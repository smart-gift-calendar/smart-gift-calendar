import React from 'react';
import {
  Cake,
  CalendarDays,
  CheckCircle2,
  Clock,
  Gift as GiftIcon,
  LogOut,
  ReceiptText,
  ShoppingBag,
  Sparkles,
  Tag,
  Truck,
  type LucideIcon,
} from 'lucide-react';
import {
  formatJalaliReadable,
  jalaliDay,
  jalaliMonthName,
  toJalali,
  todayIsoDate,
} from '../../core/jalaliDate';
import { daysUntil, nextOccurrence } from '../../core/occasionDates';
import { toPersianDigits, toToman } from '../../core/persianFormat';
import {
  BIRTHDAY_RELATION_LABELS,
  BirthdayEntry,
  COMPANY_EVENT_TYPE_LABELS,
  CompanyEvent,
  DiscountCode,
  Gift,
  isDiscountUsable,
  Order,
  ORDER_STATUS_LABELS,
  ORDER_STATUS_LIST,
  OrderStatus,
  orderTotals,
  SessionUser,
  USER_ROLE_META,
} from '../../data/models';
import {
  AppDestination,
  AppRoute,
  occasionsForRole,
  primaryActionForRole,
  shortcutsForRole,
} from '../AppDestinations';
import { AppCard, Pill, SectionHeader } from '../components/Common';

interface DashboardScreenProps {
  user: SessionUser;
  birthdays: BirthdayEntry[];
  companyEvents: CompanyEvent[];
  orders: Order[];
  gifts: Gift[];
  discountCodes: DiscountCode[];
  onNavigate: (route: AppRoute) => void;
  onOrderForRecipient: (recipientName: string) => void;
  onLogout: () => void;
}

interface OccasionItem {
  name: string;
  kindLabel: string;
  date: string;
}

interface ChartMonth {
  year: number;
  month: number;
  count: number;
}

function statusAccent(status: OrderStatus): { bg: string; text: string } {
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

function stepIcon(status: OrderStatus): LucideIcon {
  switch (status) {
    case 'PENDING':
      return Clock;
    case 'PROCESSING':
      return GiftIcon;
    case 'SHIPPED':
      return Truck;
    case 'DELIVERED':
      return CheckCircle2;
  }
}

function buildChart(
  today: string,
  offsets: number[],
  countFor: (year: number, month: number) => number
): ChartMonth[] {
  const current = toJalali(today);
  const base = current.year * 12 + (current.month - 1);
  return offsets.map((offset) => {
    const total = base + offset;
    const year = Math.floor(total / 12);
    const month = ((total % 12) + 12) % 12 + 1;
    return { year, month, count: countFor(year, month) };
  });
}

export function DashboardScreen({
  user,
  birthdays,
  companyEvents,
  orders,
  gifts,
  discountCodes,
  onNavigate,
  onOrderForRecipient,
  onLogout,
}: DashboardScreenProps) {
  const today = todayIsoDate();
  const role = user.role;

  const occasions: OccasionItem[] =
    role === 'USER'
      ? birthdays.map((b) => ({
          name: b.name,
          kindLabel: BIRTHDAY_RELATION_LABELS[b.relation],
          date: b.date,
        }))
      : role === 'COMPANY'
        ? companyEvents.map((e) => ({
            name: e.employeeName,
            kindLabel: COMPANY_EVENT_TYPE_LABELS[e.type],
            date: e.date,
          }))
        : [];

  const sorted = [...occasions].sort(
    (a, b) => daysUntil(a.date, today) - daysUntil(b.date, today)
  );
  const nextOccasion = sorted[0] ?? null;
  const upcoming = sorted.slice(1, 4);
  const latestOrder = orders[0] ?? null;
  const recentOrders = orders.slice(0, 3);

  // Use nextOccurrence(o.date, today) so past birth years map accurately to the upcoming 6 months
  const chart =
    role === 'ADMIN'
      ? buildChart(today, [-5, -4, -3, -2, -1, 0], (year, month) =>
          orders.filter((o) => {
            const j = toJalali(o.createdAt);
            return j.year === year && j.month === month;
          }).length
        )
      : buildChart(today, [0, 1, 2, 3, 4, 5], (year, month) =>
          occasions.filter((o) => {
            const upcomingIso = nextOccurrence(o.date, today);
            const j = toJalali(upcomingIso);
            return j.year === year && j.month === month;
          }).length
        );

  const occasionsCount = occasions.length;
  const soonCount = occasions.filter((o) => daysUntil(o.date, today) <= 30).length;
  const ordersCount = orders.length;
  const pendingCount = orders.filter((o) => o.status === 'PENDING').length;
  const activeDiscountCount = discountCodes.filter((d) => isDiscountUsable(d, today)).length;
  const giftCount = gifts.length;

  const shortcuts = shortcutsForRole(role);
  const heroDest = primaryActionForRole(role);
  const manageDest = occasionsForRole(role);

  const kpis =
    role === 'USER'
      ? [
          {
            icon: Cake,
            value: toPersianDigits(occasionsCount),
            label: 'مناسبت‌های ثبت‌شده',
            bg: 'var(--joy-rose-container)',
            ink: 'var(--joy-rose-ink)',
          },
          {
            icon: CalendarDays,
            value: toPersianDigits(soonCount),
            label: '۳۰ روز آینده',
            bg: 'var(--joy-mint-container)',
            ink: 'var(--joy-mint-ink)',
          },
          {
            icon: ReceiptText,
            value: toPersianDigits(ordersCount),
            label: 'سفارش‌های من',
            bg: 'var(--joy-sky-container)',
            ink: 'var(--joy-sky-ink)',
          },
          {
            icon: Tag,
            value: toPersianDigits(activeDiscountCount),
            label: 'کدهای تخفیف فعال',
            bg: 'var(--joy-lavender-container)',
            ink: 'var(--joy-lavender-ink)',
          },
        ]
      : role === 'COMPANY'
        ? [
            {
              icon: GiftIcon,
              value: toPersianDigits(occasionsCount),
              label: 'رویدادهای کارکنان',
              bg: 'var(--joy-rose-container)',
              ink: 'var(--joy-rose-ink)',
            },
            {
              icon: CalendarDays,
              value: toPersianDigits(soonCount),
              label: '۳۰ روز آینده',
              bg: 'var(--joy-mint-container)',
              ink: 'var(--joy-mint-ink)',
            },
            {
              icon: ReceiptText,
              value: toPersianDigits(ordersCount),
              label: 'سفارش‌های سازمان',
              bg: 'var(--joy-sky-container)',
              ink: 'var(--joy-sky-ink)',
            },
            {
              icon: Cake,
              value: toPersianDigits(giftCount),
              label: 'هدیه‌ها',
              bg: 'var(--joy-lavender-container)',
              ink: 'var(--joy-lavender-ink)',
            },
          ]
        : [
            {
              icon: ReceiptText,
              value: toPersianDigits(ordersCount),
              label: 'سفارش‌ها',
              bg: 'var(--joy-rose-container)',
              ink: 'var(--joy-rose-ink)',
            },
            {
              icon: Clock,
              value: toPersianDigits(pendingCount),
              label: 'در انتظار',
              bg: 'var(--joy-mint-container)',
              ink: 'var(--joy-mint-ink)',
            },
            {
              icon: GiftIcon,
              value: toPersianDigits(giftCount),
              label: 'هدیه‌ها',
              bg: 'var(--joy-sky-container)',
              ink: 'var(--joy-sky-ink)',
            },
            {
              icon: Tag,
              value: toPersianDigits(activeDiscountCount),
              label: 'کدهای تخفیف فعال',
              bg: 'var(--joy-lavender-container)',
              ink: 'var(--joy-lavender-ink)',
            },
          ];

  const maxChartCount = Math.max(1, ...chart.map((c) => c.count));
  const highlightIndex = role === 'ADMIN' ? chart.length - 1 : 0;

  return (
    <div
      className="w-full p-4 lg:p-6 flex flex-col gap-4"
      style={{
        background:
          'linear-gradient(180deg, var(--joy-cream-container) 0%, var(--bg) 320px)',
      }}
    >
      {/* Header */}
      <div className="w-full flex items-center justify-between gap-3">
        <div className="flex flex-col gap-0.5 min-w-0">
          <h1 className="text-[21px] font-bold leading-[30px] text-[var(--on-surface)] truncate">
            سلام، {user.name}
          </h1>
          <p className="text-[12px] leading-5 text-[var(--on-surface-variant)]">
            {formatJalaliReadable(today)}
          </p>
          <p className="text-[12px] font-medium text-[var(--primary)] pt-0.5">
            {USER_ROLE_META[role].panelTitle}
          </p>
        </div>
        <div className="w-[52px] h-[52px] rounded-full hero-gradient flex items-center justify-center shrink-0 text-white text-[19px] font-bold">
          {user.name.trim().charAt(0) || 'ک'}
        </div>
      </div>

      {/* Hero Card */}
      {role === 'ADMIN' ? (
        <HeroCard
          eyebrow="نیازمند بررسی"
          headline="سفارش‌های در انتظار"
          subline="سفارش‌های جدیدی که منتظر تغییر وضعیت هستند"
          bigValue={toPersianDigits(pendingCount)}
          bigLabel="سفارش"
          actionLabel="مدیریت سفارش‌ها"
          ActionIcon={heroDest.icon}
          onAction={() => onNavigate(heroDest.route)}
        />
      ) : nextOccasion ? (
        (() => {
          const upcomingIso = nextOccurrence(nextOccasion.date, today);
          const days = daysUntil(nextOccasion.date, today);
          return (
            <HeroCard
              eyebrow={role === 'COMPANY' ? 'رویداد بعدی کارمند' : 'مناسبت بعدی'}
              headline={nextOccasion.name}
              subline={`${nextOccasion.kindLabel} · ${formatJalaliReadable(upcomingIso)}`}
              bigValue={days === 0 ? 'امروز!' : toPersianDigits(days)}
              bigLabel={days === 0 ? '' : 'روز مانده'}
              actionLabel={
                role === 'COMPANY' ? 'مدیریت رویدادها' : `سفارش هدیه برای ${nextOccasion.name}`
              }
              ActionIcon={heroDest.icon}
              onAction={() =>
                role === 'USER'
                  ? onOrderForRecipient(nextOccasion.name)
                  : onNavigate(heroDest.route)
              }
            />
          );
        })()
      ) : (
        <AppCard style={{ backgroundColor: 'var(--joy-lavender-container)' }}>
          <div className="flex items-center gap-2">
            <Sparkles className="w-5 h-5" style={{ color: 'var(--joy-lavender-ink)' }} />
            <h2 className="text-[16px] font-bold text-[var(--on-surface)]">
              هنوز مناسبتی ثبت نشده است
            </h2>
          </div>
          <p className="text-[14px] text-[var(--on-surface-variant)]">
            {role === 'COMPANY'
              ? 'از پنل شرکت یک رویداد کارمند اضافه کنید.'
              : 'از بخش تقویم یک تولد یا رویداد اضافه کنید.'}
          </p>
          <div>
            <button
              type="button"
              onClick={() => onNavigate(manageDest.route)}
              className="min-h-[44px] rounded-full bg-[#5B5BD6] text-white px-5 py-2 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
            >
              {role === 'COMPANY' ? 'افزودن رویداد' : 'افزودن تولد'}
            </button>
          </div>
        </AppCard>
      )}

      {/* KPI Grid */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-2.5">
        {kpis.map((kpi) => {
          const Icon = kpi.icon;
          return (
            <div
              key={kpi.label}
              style={{ backgroundColor: kpi.bg }}
              className="rounded-[24px] border border-[var(--outline)] p-3.5 flex flex-col gap-2"
            >
              <div className="w-[34px] h-[34px] rounded-full bg-white/80 dark:bg-black/25 flex items-center justify-center">
                <Icon className="w-5 h-5" style={{ color: kpi.ink }} />
              </div>
              <span
                className="text-[24px] font-bold leading-[34px] tabular-nums"
                style={{ color: kpi.ink }}
              >
                {kpi.value}
              </span>
              <span className="text-[12px] leading-5 text-[var(--on-surface-variant)]">
                {kpi.label}
              </span>
            </div>
          );
        })}
      </div>

      {/* Upcoming or Recent Orders */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 items-start">
        {role !== 'ADMIN' && upcoming.length > 0 && (
          <div className="flex flex-col gap-2">
            <SectionHeader
              title="مناسبت‌های نزدیک"
              trailing={
                <button
                  type="button"
                  onClick={() => onNavigate(manageDest.route)}
                  className="text-[13px] font-medium text-[var(--primary)] hover:underline cursor-pointer"
                >
                  مشاهده همه
                </button>
              }
            />
            <div className="w-full rounded-[24px] border border-[var(--outline)] bg-[var(--surface)] py-2">
              {upcoming.map((occasion, idx) => {
                const upcomingIso = nextOccurrence(occasion.date, today);
                const days = daysUntil(occasion.date, today);
                const badge =
                  days === 0
                    ? { bg: 'var(--joy-rose-container)', text: 'var(--joy-rose-ink)' }
                    : days <= 3
                      ? { bg: 'var(--joy-amber-container)', text: 'var(--joy-amber-ink)' }
                      : { bg: 'var(--joy-mint-container)', text: 'var(--joy-mint-ink)' };
                return (
                  <React.Fragment key={`${occasion.name}-${occasion.date}-${idx}`}>
                    {idx > 0 && <hr className="mx-4 border-[var(--outline)]" />}
                    <div className="flex items-center gap-2.5 px-4 py-2.5">
                      <div className="w-12 h-12 rounded-[14px] bg-[var(--surface-variant)] flex flex-col items-center justify-center shrink-0">
                        <span className="text-[16px] font-bold leading-5 text-[var(--on-surface)] tabular-nums">
                          {jalaliDay(upcomingIso)}
                        </span>
                        <span className="text-[11px] leading-4 text-[var(--on-surface-variant)]">
                          {jalaliMonthName(upcomingIso)}
                        </span>
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="text-[14px] font-bold text-[var(--on-surface)] truncate">
                          {occasion.name}
                        </p>
                        <p className="text-[12px] text-[var(--on-surface-variant)] truncate">
                          {occasion.kindLabel} · {formatJalaliReadable(upcomingIso, false)}
                        </p>
                      </div>
                      <Pill
                        text={days === 0 ? 'امروز!' : `${toPersianDigits(days)} روز دیگر`}
                        bgColor={badge.bg}
                        textColor={badge.text}
                      />
                      {role === 'USER' && (
                        <button
                          type="button"
                          onClick={() => onOrderForRecipient(occasion.name)}
                          aria-label={`سفارش هدیه برای ${occasion.name}`}
                          className="w-10 h-10 rounded-full bg-[var(--primary-container)] text-[var(--primary)] flex items-center justify-center hover:opacity-90 transition-opacity cursor-pointer shrink-0"
                        >
                          <ShoppingBag className="w-4 h-4" />
                        </button>
                      )}
                    </div>
                  </React.Fragment>
                );
              })}
            </div>
          </div>
        )}

        {role === 'ADMIN' ? (
          <div className="flex flex-col gap-2">
            <SectionHeader
              title="سفارش‌های اخیر"
              trailing={
                <button
                  type="button"
                  onClick={() => onNavigate('admin')}
                  className="text-[13px] font-medium text-[var(--primary)] hover:underline cursor-pointer"
                >
                  مشاهده همه
                </button>
              }
            />
            <div className="w-full rounded-[24px] border border-[var(--outline)] bg-[var(--surface)] py-2">
              {recentOrders.length === 0 ? (
                <p className="px-4 py-3 text-[14px] text-[var(--on-surface-variant)]">
                  هنوز سفارشی ثبت نشده است.
                </p>
              ) : (
                recentOrders.map((order, idx) => {
                  const accent = statusAccent(order.status);
                  const { total } = orderTotals(order);
                  return (
                    <React.Fragment key={order.id}>
                      {idx > 0 && <hr className="mx-4 border-[var(--outline)]" />}
                      <div className="flex items-center gap-3 px-4 py-2.5">
                        <div className="flex-1 min-w-0">
                          <p className="text-[14px] font-bold text-[var(--on-surface)] truncate">
                            {order.gift.name} برای {order.recipientName}
                          </p>
                          <p className="text-[12px] text-[var(--on-surface-variant)] tabular-nums">
                            {toToman(total)}
                          </p>
                        </div>
                        <Pill
                          text={ORDER_STATUS_LABELS[order.status]}
                          bgColor={accent.bg}
                          textColor={accent.text}
                        />
                      </div>
                    </React.Fragment>
                  );
                })
              )}
            </div>
          </div>
        ) : (
          <div className="flex flex-col gap-2">
            <SectionHeader
              title="پیگیری سفارش"
              trailing={
                orders.length > 0 && (
                  <button
                    type="button"
                    onClick={() => onNavigate(role === 'COMPANY' ? 'company' : 'shop')}
                    className="text-[13px] font-medium text-[var(--primary)] hover:underline cursor-pointer"
                  >
                    تاریخچه ({toPersianDigits(orders.length)})
                  </button>
                )
              }
            />
            <AppCard>
              {!latestOrder ? (
                <div className="flex flex-col gap-2">
                  <p className="text-[14px] text-[var(--on-surface-variant)]">
                    هنوز سفارشی ثبت نشده است.
                  </p>
                  <div>
                    <button
                      type="button"
                      onClick={() => onNavigate(role === 'COMPANY' ? 'company' : 'shop')}
                      className="min-h-[40px] rounded-full bg-[var(--primary-container)] text-[var(--primary)] px-4 py-1.5 text-[13px] font-medium hover:opacity-90 transition-opacity cursor-pointer"
                    >
                      ثبت اولین سفارش
                    </button>
                  </div>
                </div>
              ) : (
                <OrderTrackingContent order={latestOrder} />
              )}
            </AppCard>
          </div>
        )}

        {/* Monthly Chart */}
        <AppCard className={role !== 'ADMIN' && upcoming.length > 0 ? 'lg:col-span-2' : ''}>
          <SectionHeader
            title={role === 'ADMIN' ? 'سفارش‌های ۶ ماه اخیر' : 'مناسبت‌های ۶ ماه آینده'}
          />
          <div className="w-full h-[150px] flex items-end gap-1 pt-4">
            {chart.map((item, idx) => {
              const barHeight =
                item.count === 0 ? 6 : Math.round(16 + (80 * item.count) / maxChartCount);
              const isHighlight = idx === highlightIndex;
              return (
                <div
                  key={`${item.year}-${item.month}`}
                  className="flex-1 flex flex-col items-center justify-end h-full"
                >
                  {item.count > 0 && (
                    <span className="text-[11px] font-medium text-[var(--on-surface-variant)] mb-1 tabular-nums">
                      {toPersianDigits(item.count)}
                    </span>
                  )}
                  <div
                    style={{ height: `${barHeight}px` }}
                    className={`w-[18px] rounded-[9px] transition-all ${
                      isHighlight ? 'gold-bar-gradient' : 'rose-bar-gradient'
                    }`}
                  />
                  <span className="mt-1.5 text-[11px] font-medium text-[var(--on-surface)] whitespace-nowrap">
                    {jalaliMonthName(item.month)}
                  </span>
                </div>
              );
            })}
          </div>
        </AppCard>
      </div>

      {/* Quick Access */}
      {shortcuts.length > 0 && (
        <div className="flex flex-col gap-2">
          <SectionHeader title="دسترسی سریع" />
          <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
            {shortcuts.map((dest: AppDestination) => {
              const Icon = dest.icon;
              return (
                <button
                  key={dest.route}
                  type="button"
                  onClick={() => onNavigate(dest.route)}
                  className="min-h-[56px] rounded-[16px] border border-[var(--outline)] bg-[var(--surface)] p-3 flex items-center gap-2.5 hover:border-[var(--primary)] transition-colors cursor-pointer text-right"
                >
                  <div className="w-[38px] h-[38px] rounded-full bg-[var(--primary-container)] text-[var(--primary)] flex items-center justify-center shrink-0">
                    <Icon className="w-5 h-5" />
                  </div>
                  <span className="text-[14px] font-bold text-[var(--on-surface)] truncate">
                    {dest.label}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      )}

      <button
        type="button"
        onClick={onLogout}
        className="w-full min-h-[44px] py-2.5 flex items-center justify-center gap-1.5 text-[14px] font-medium text-[var(--on-surface-variant)] hover:text-[var(--error)] transition-colors cursor-pointer"
      >
        <LogOut className="w-[18px] h-[18px]" />
        <span>خروج</span>
      </button>
    </div>
  );
}

interface HeroCardProps {
  eyebrow: string;
  headline: string;
  subline: string;
  bigValue: string;
  bigLabel: string;
  actionLabel: string;
  ActionIcon: LucideIcon;
  onAction: () => void;
}

function HeroCard({
  eyebrow,
  headline,
  subline,
  bigValue,
  bigLabel,
  actionLabel,
  ActionIcon,
  onAction,
}: HeroCardProps) {
  return (
    <div className="relative w-full rounded-[28px] overflow-hidden hero-gradient">
      <div
        aria-hidden="true"
        className="absolute -top-9 -right-9 w-[130px] h-[130px] rounded-full bg-white/12 pointer-events-none"
      />
      <div
        aria-hidden="true"
        className="absolute -bottom-9 -left-7 w-[110px] h-[110px] rounded-full bg-white/10 pointer-events-none"
      />
      <div
        aria-hidden="true"
        className="absolute inset-0 pointer-events-none"
        style={{
          background:
            'linear-gradient(135deg, rgba(59, 28, 52, 0.30) 0%, rgba(59, 28, 52, 0.45) 100%)',
        }}
      />

      <div className="relative z-10 p-[22px] flex items-center gap-4">
        <div className="flex-1 flex flex-col gap-1 min-w-0">
          <div className="flex items-center gap-1.5 text-white">
            <Sparkles className="w-4 h-4 shrink-0" />
            <span className="text-[12px] font-medium">{eyebrow}</span>
          </div>
          <h2 className="text-[19px] font-bold leading-7 text-white break-words">{headline}</h2>
          <p className="text-[12px] leading-5 text-white/95">{subline}</p>
          <div className="pt-2">
            <button
              type="button"
              onClick={onAction}
              className="min-h-[44px] inline-flex items-center gap-1.5 rounded-full bg-white text-[#8E1F49] px-4 py-2 text-[14px] font-medium hover:bg-white/95 transition-colors cursor-pointer"
            >
              <ActionIcon className="w-[18px] h-[18px] shrink-0" />
              <span>{actionLabel}</span>
            </button>
          </div>
        </div>

        <div
          className="rounded-[22px] px-4 py-3 flex flex-col items-center justify-center shrink-0 min-w-[82px]"
          style={{ backgroundColor: 'rgba(59, 28, 52, 0.32)' }}
        >
          <span className="text-[30px] font-bold leading-[42px] text-white tabular-nums">
            {bigValue}
          </span>
          {bigLabel && (
            <span className="text-[12px] font-medium text-white whitespace-nowrap">
              {bigLabel}
            </span>
          )}
        </div>
      </div>
    </div>
  );
}

function OrderTrackingContent({ order }: { order: Order }) {
  const accent = statusAccent(order.status);
  const { total } = orderTotals(order);
  const currentIndex = ORDER_STATUS_LIST.indexOf(order.status);

  return (
    <div className="flex flex-col gap-3">
      <div className="flex items-center justify-between gap-2">
        <div className="min-w-0">
          <p className="text-[14px] font-bold text-[var(--on-surface)] truncate">
            {order.gift.name} برای {order.recipientName}
          </p>
          <p className="text-[12px] text-[var(--on-surface-variant)] tabular-nums">
            {toToman(total)}
          </p>
        </div>
        <Pill
          text={ORDER_STATUS_LABELS[order.status]}
          bgColor={accent.bg}
          textColor={accent.text}
        />
      </div>

      {/* Four-step progress line */}
      <div className="w-full grid grid-cols-4 pt-1">
        {ORDER_STATUS_LIST.map((step, index) => {
          const reached = index <= currentIndex;
          const Icon = stepIcon(step);
          const stepColor = statusAccent(step).text;
          const startLineColor =
            index === 0
              ? 'transparent'
              : index <= currentIndex
                ? 'var(--joy-rose)'
                : 'var(--outline)';
          const endLineColor =
            index === ORDER_STATUS_LIST.length - 1
              ? 'transparent'
              : index < currentIndex
                ? 'var(--joy-rose)'
                : 'var(--outline)';

          return (
            <div key={step} className="flex flex-col items-center">
              <div className="w-full flex items-center">
                <div className="flex-1 h-[3px]" style={{ backgroundColor: startLineColor }} />
                <div
                  className="w-8 h-8 rounded-full flex items-center justify-center shrink-0 text-white"
                  style={{
                    backgroundColor: reached ? stepColor : 'var(--outline)',
                  }}
                >
                  <Icon className="w-[18px] h-[18px]" />
                </div>
                <div className="flex-1 h-[3px]" style={{ backgroundColor: endLineColor }} />
              </div>
              <span
                className={`mt-1.5 text-[11px] font-medium text-center whitespace-nowrap ${
                  reached ? 'text-[var(--on-surface)]' : 'text-[var(--on-surface-variant)]'
                }`}
              >
                {ORDER_STATUS_LABELS[step]}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
}

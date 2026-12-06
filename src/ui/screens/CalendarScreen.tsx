import React, { useState } from 'react';
import { BellRing, Cake, Pencil, Search, ShoppingBag, Trash2 } from 'lucide-react';
import {
  formatJalaliNumeric,
  formatJalaliReadable,
  jalaliDay,
  jalaliMonthName,
  parseDateInput,
  todayIsoDate,
} from '../../core/jalaliDate';
import { daysUntil, nextOccurrence, remindersForToday } from '../../core/occasionDates';
import { toPersianDigits } from '../../core/persianFormat';
import {
  BIRTHDAY_RELATION_LABELS,
  BirthdayEntry,
  BirthdayRelation,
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

interface CalendarScreenProps {
  birthdays: BirthdayEntry[];
  onAddBirthday: (name: string, relation: BirthdayRelation, date: string, note: string) => void;
  onUpdateBirthday: (
    id: string,
    name: string,
    relation: BirthdayRelation,
    date: string,
    note: string
  ) => void;
  onDeleteBirthday: (id: string) => void;
  onOrderGiftFor: (recipientName: string) => void;
}

const RELATIONS: BirthdayRelation[] = ['SELF', 'FAMILY', 'FRIEND'];

export function CalendarScreen({
  birthdays,
  onAddBirthday,
  onUpdateBirthday,
  onDeleteBirthday,
  onOrderGiftFor,
}: CalendarScreenProps) {
  const today = todayIsoDate();
  const [showForm, setShowForm] = useState(false);
  const [editingEntry, setEditingEntry] = useState<BirthdayEntry | null>(null);
  const [pendingDelete, setPendingDelete] = useState<BirthdayEntry | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [relationFilter, setRelationFilter] = useState<BirthdayRelation | null>(null);

  const [name, setName] = useState('');
  const [dateText, setDateText] = useState('');
  const [note, setNote] = useState('');
  const [relation, setRelation] = useState<BirthdayRelation>('FRIEND');
  const [error, setError] = useState<string | null>(null);

  const sortedBirthdays = [...birthdays].sort(
    (a, b) => daysUntil(a.date, today) - daysUntil(b.date, today)
  );
  const reminders = remindersForToday(birthdays, (b) => b.date, today);

  const query = searchQuery.trim().toLowerCase();
  const visibleUpcoming = sortedBirthdays.filter(
    (entry) =>
      (relationFilter === null || entry.relation === relationFilter) &&
      (!query ||
        entry.name.toLowerCase().includes(query) ||
        entry.note.toLowerCase().includes(query))
  );

  const resetForm = () => {
    setEditingEntry(null);
    setName('');
    setDateText('');
    setNote('');
    setRelation('FRIEND');
    setError(null);
  };

  const openAddForm = () => {
    resetForm();
    setShowForm(true);
  };

  const openEditForm = (entry: BirthdayEntry) => {
    setEditingEntry(entry);
    setName(entry.name);
    setDateText(formatJalaliNumeric(entry.date));
    setNote(entry.note);
    setRelation(entry.relation);
    setError(null);
    setShowForm(true);
  };

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedDate = parseDateInput(dateText);
    if (!name.trim()) {
      setError('نام الزامی است.');
      return;
    }
    if (!parsedDate) {
      setError('تاریخ را به شکل ۱۴۰۵/۰۹/۱۲ یا 2026-12-03 وارد کنید.');
      return;
    }
    if (editingEntry) {
      onUpdateBirthday(editingEntry.id, name.trim(), relation, parsedDate, note.trim());
    } else {
      onAddBirthday(name.trim(), relation, parsedDate, note.trim());
    }
    resetForm();
    setShowForm(false);
  };

  return (
    <div className="w-full p-4 lg:p-6 flex flex-col gap-4">
      <ScreenIntro
        title="تقویم هوشمند"
        subtitle="تولدها و یادآوری‌های پیش رو"
      />

      {reminders.length > 0 && (
        <AppCard
          style={{
            backgroundColor: 'var(--secondary-container)',
            color: 'var(--on-secondary-container)',
          }}
        >
          <div className="flex items-center gap-2">
            <BellRing className="w-5 h-5 shrink-0" />
            <h2 className="text-[16px] font-bold">یادآوری‌ها</h2>
          </div>
          <div className="flex flex-col gap-2">
            {reminders.map(({ item, days }) => {
              const text =
                days === 0
                  ? `امروز تولد ${item.name} است!`
                  : `یادآوری: ${toPersianDigits(days)} روز تا تولد ${item.name} باقی مانده است.`;
              return (
                <div
                  key={item.id}
                  className="flex items-center justify-between gap-2 flex-wrap pt-0.5"
                >
                  <p className="text-[13px] leading-5 font-medium">• {text}</p>
                  <button
                    type="button"
                    onClick={() => onOrderGiftFor(item.name)}
                    className="min-h-[36px] inline-flex items-center gap-1.5 rounded-full bg-[var(--secondary)] text-[var(--on-secondary)] px-3.5 py-1.5 text-[12px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
                  >
                    <ShoppingBag className="w-3.5 h-3.5" />
                    <span>سفارش هدیه</span>
                  </button>
                </div>
              );
            })}
          </div>
        </AppCard>
      )}

      <SectionHeader
        title="رویدادهای پیش رو"
        trailing={
          <button
            type="button"
            onClick={() => {
              if (showForm) {
                resetForm();
                setShowForm(false);
              } else {
                openAddForm();
              }
            }}
            className="min-h-[40px] px-3 rounded-full text-[14px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
          >
            {showForm ? 'بستن' : 'افزودن تولد'}
          </button>
        }
      />

      <OutlinedField
        label="جستجوی مناسبت"
        value={searchQuery}
        onChange={setSearchQuery}
        leadingIcon={Search}
        placeholder="نام شخص یا یادداشت..."
      />

      {/* Relation Filter Chips */}
      <div className="flex items-center gap-2 overflow-x-auto pb-1">
        <button
          type="button"
          onClick={() => setRelationFilter(null)}
          className={`min-h-[40px] rounded-full px-3.5 py-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
            relationFilter === null
              ? 'bg-[var(--primary)] text-[var(--on-primary)]'
              : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
          }`}
        >
          همه ({toPersianDigits(birthdays.length)})
        </button>
        {RELATIONS.map((rel) => {
          const active = relationFilter === rel;
          return (
            <button
              key={rel}
              type="button"
              onClick={() => setRelationFilter(rel)}
              className={`min-h-[40px] rounded-full px-3.5 py-1.5 text-[12px] font-medium whitespace-nowrap shrink-0 transition-colors cursor-pointer ${
                active
                  ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                  : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
              }`}
            >
              {BIRTHDAY_RELATION_LABELS[rel]}
            </button>
          );
        })}
      </div>

      {showForm && (
        <AppCard>
          <form onSubmit={handleSave} className="flex flex-col gap-3">
            <h3 className="text-[16px] font-bold text-[var(--on-surface)]">
              {editingEntry ? 'ویرایش تولد' : 'ثبت تولد'}
            </h3>
            <OutlinedField label="نام" value={name} onChange={setName} required />
            <div className="flex flex-col gap-1.5">
              <span className="text-[12px] font-medium text-[var(--on-surface-variant)]">
                نسبت
              </span>
              <div className="flex flex-wrap gap-2">
                {RELATIONS.map((opt) => {
                  const selected = relation === opt;
                  return (
                    <button
                      key={opt}
                      type="button"
                      onClick={() => setRelation(opt)}
                      className={`min-h-[40px] rounded-full px-3.5 py-2 text-[12px] font-medium transition-colors cursor-pointer ${
                        selected
                          ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                          : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
                      }`}
                    >
                      {BIRTHDAY_RELATION_LABELS[opt]}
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
            <OutlinedField label="یادداشت" value={note} onChange={setNote} multiline />

            {error && <StatusBanner variant="error" message={error} />}

            <div className="flex items-center gap-2">
              <button
                type="submit"
                className="flex-1 min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
              >
                {editingEntry ? 'به‌روزرسانی تولد' : 'ذخیره تولد'}
              </button>
              <button
                type="button"
                onClick={() => {
                  resetForm();
                  setShowForm(false);
                }}
                className="min-h-[44px] rounded-full px-4 py-2 text-[14px] font-medium text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
              >
                انصراف
              </button>
            </div>
          </form>
        </AppCard>
      )}

      {visibleUpcoming.length === 0 ? (
        <EmptyState
          icon={query || relationFilter ? Search : Cake}
          title={
            query || relationFilter
              ? 'مناسبتی با این مشخصات پیدا نشد.'
              : 'هنوز مناسبتی ثبت نشده است'
          }
          body={
            query || relationFilter
              ? 'عبارت جست‌وجو یا فیلتر نسبت را تغییر دهید.'
              : 'اولین تولد خود، خانواده یا دوستان را اضافه کنید تا یادآوری دریافت کنید.'
          }
          actionLabel={query || relationFilter ? 'پاک کردن فیلترها' : 'افزودن تولد'}
          onAction={() => {
            if (query || relationFilter) {
              setSearchQuery('');
              setRelationFilter(null);
            } else {
              openAddForm();
            }
          }}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          {visibleUpcoming.map((entry) => {
            const upcomingIso = nextOccurrence(entry.date, today);
            const days = daysUntil(entry.date, today);
            const badge =
              days === 0
                ? { bg: 'var(--joy-rose-container)', text: 'var(--joy-rose-ink)' }
                : days <= 3
                  ? { bg: 'var(--joy-amber-container)', text: 'var(--joy-amber-ink)' }
                  : { bg: 'var(--joy-mint-container)', text: 'var(--joy-mint-ink)' };
            return (
              <AppCard key={entry.id}>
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
                      {entry.name}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)]">
                      {formatJalaliReadable(upcomingIso)}
                    </p>
                  </div>
                  <Pill
                    text={days === 0 ? 'امروز!' : `${toPersianDigits(days)} روز دیگر`}
                    bgColor={badge.bg}
                    textColor={badge.text}
                  />
                </div>
                <div className="flex items-center justify-between gap-2 flex-wrap pt-1">
                  <div className="flex items-center gap-2 flex-wrap min-w-0">
                    <Pill
                      text={BIRTHDAY_RELATION_LABELS[entry.relation]}
                      bgColor="var(--surface-variant)"
                      textColor="var(--on-surface-variant)"
                    />
                    {entry.note && (
                      <span className="text-[12px] text-[var(--on-surface-variant)] truncate">
                        {entry.note}
                      </span>
                    )}
                  </div>
                  <div className="flex items-center gap-1 shrink-0">
                    <button
                      type="button"
                      onClick={() => onOrderGiftFor(entry.name)}
                      aria-label={`سفارش هدیه برای ${entry.name}`}
                      className="min-h-[40px] inline-flex items-center gap-1 px-2.5 rounded-full text-[12px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer"
                    >
                      <ShoppingBag className="w-4 h-4" />
                      <span>هدیه</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => openEditForm(entry)}
                      aria-label={`ویرایش ${entry.name}`}
                      className="w-10 h-10 rounded-full flex items-center justify-center text-[var(--on-surface-variant)] hover:text-[var(--primary)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
                    >
                      <Pencil className="w-[17px] h-[17px]" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setPendingDelete(entry)}
                      aria-label={`حذف ${entry.name}`}
                      className="w-10 h-10 rounded-full flex items-center justify-center text-[var(--on-surface-variant)] hover:text-[var(--error)] hover:bg-[var(--error-container)] transition-colors cursor-pointer"
                    >
                      <Trash2 className="w-[17px] h-[17px]" />
                    </button>
                  </div>
                </div>
              </AppCard>
            );
          })}
        </div>
      )}

      <ConfirmDialog
        open={pendingDelete !== null}
        title="حذف مناسبت"
        message={pendingDelete ? `«${pendingDelete.name}» از تقویم حذف شود؟` : ''}
        confirmLabel="حذف"
        destructive
        onConfirm={() => {
          if (pendingDelete) {
            if (editingEntry?.id === pendingDelete.id) {
              resetForm();
              setShowForm(false);
            }
            onDeleteBirthday(pendingDelete.id);
          }
          setPendingDelete(null);
        }}
        onCancel={() => setPendingDelete(null)}
      />
    </div>
  );
}

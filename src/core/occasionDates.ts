import {
  daysBetweenIso,
  jalaliToGregorian,
  parseIsoDateParts,
  toJalali,
  todayIsoDate,
} from './jalaliDate';

export const REMINDER_DAYS = 3;
const REMINDER_OFFSETS = new Set([0, REMINDER_DAYS]);

function jalaliOccurrenceInYear(jMonth: number, jDay: number, jalaliYear: number): string | null {
  const direct = jalaliToGregorian(jalaliYear, jMonth, jDay);
  if (direct) return direct;
  // Clamp Esfand 30 to Esfand 29 on non-leap Jalali years
  if (jMonth === 12 && jDay === 30) {
    return jalaliToGregorian(jalaliYear, 12, 29);
  }
  return null;
}

export function nextOccurrence(iso: string, today: string = todayIsoDate()): string {
  if (!parseIsoDateParts(iso) || !parseIsoDateParts(today)) return iso;
  const jEvent = toJalali(iso);
  const jToday = toJalali(today);
  const thisYear = jalaliOccurrenceInYear(jEvent.month, jEvent.day, jToday.year);
  if (!thisYear) return iso;
  if (thisYear < today) {
    return jalaliOccurrenceInYear(jEvent.month, jEvent.day, jToday.year + 1) ?? thisYear;
  }
  return thisYear;
}

export function daysUntil(iso: string, today: string = todayIsoDate()): number {
  return daysBetweenIso(today, nextOccurrence(iso, today));
}

export function reminderDaysLeft(iso: string, today: string = todayIsoDate()): number | null {
  const days = daysUntil(iso, today);
  return REMINDER_OFFSETS.has(days) ? days : null;
}

export function remindersForToday<T>(
  items: T[],
  dateOf: (item: T) => string,
  today: string = todayIsoDate()
): Array<{ item: T; days: number }> {
  const result: Array<{ item: T; days: number }> = [];
  for (const item of items) {
    const days = reminderDaysLeft(dateOf(item), today);
    if (days !== null) {
      result.push({ item, days });
    }
  }
  return result;
}

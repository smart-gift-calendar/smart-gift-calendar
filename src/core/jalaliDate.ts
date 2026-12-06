import { fromPersianDigits, toPersianDigits } from './persianFormat';

export const JALALI_MONTHS = [
  'فروردین',
  'اردیبهشت',
  'خرداد',
  'تیر',
  'مرداد',
  'شهریور',
  'مهر',
  'آبان',
  'آذر',
  'دی',
  'بهمن',
  'اسفند',
] as const;

export interface JalaliDate {
  year: number;
  month: number;
  day: number;
}

export function parseIsoDateParts(iso: string): { year: number; month: number; day: number } | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso.trim());
  if (!match) return null;
  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);
  if (!isValidGregorianDate(year, month, day)) return null;
  return { year, month, day };
}

export function formatIsoDate(year: number, month: number, day: number): string {
  const y = String(year).padStart(4, '0');
  const m = String(month).padStart(2, '0');
  const d = String(day).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function isValidGregorianDate(year: number, month: number, day: number): boolean {
  if (!Number.isInteger(year) || !Number.isInteger(month) || !Number.isInteger(day)) return false;
  if (month < 1 || month > 12 || day < 1 || day > 31) return false;
  const dt = new Date(Date.UTC(year, month - 1, day));
  return (
    dt.getUTCFullYear() === year &&
    dt.getUTCMonth() === month - 1 &&
    dt.getUTCDate() === day
  );
}

export function todayIsoDate(): string {
  const now = new Date();
  return formatIsoDate(now.getFullYear(), now.getMonth() + 1, now.getDate());
}

export function addDaysIso(iso: string, days: number): string {
  const parts = parseIsoDateParts(iso);
  if (!parts) return iso;
  const dt = new Date(Date.UTC(parts.year, parts.month - 1, parts.day + days));
  return formatIsoDate(dt.getUTCFullYear(), dt.getUTCMonth() + 1, dt.getUTCDate());
}

export function addMonthsIso(iso: string, months: number): string {
  const parts = parseIsoDateParts(iso);
  if (!parts) return iso;
  const targetMonthIndex = parts.month - 1 + months;
  const targetYear = parts.year + Math.floor(targetMonthIndex / 12);
  const targetMonth = ((targetMonthIndex % 12) + 12) % 12 + 1;
  const maxDay = daysInGregorianMonth(targetYear, targetMonth);
  return formatIsoDate(targetYear, targetMonth, Math.min(parts.day, maxDay));
}

export function daysInGregorianMonth(year: number, month: number): number {
  return new Date(Date.UTC(year, month, 0)).getUTCDate();
}

export function daysBetweenIso(startIso: string, endIso: string): number {
  const s = parseIsoDateParts(startIso);
  const e = parseIsoDateParts(endIso);
  if (!s || !e) return 0;
  const msPerDay = 86_400_000;
  const t1 = Date.UTC(s.year, s.month - 1, s.day);
  const t2 = Date.UTC(e.year, e.month - 1, e.day);
  return Math.round((t2 - t1) / msPerDay);
}

/** Converts a Gregorian ISO date ("YYYY-MM-DD") to the Solar Hijri (Jalali) calendar. */
export function toJalali(iso: string): JalaliDate {
  const parts = parseIsoDateParts(iso);
  if (!parts) {
    return { year: 1405, month: 1, day: 1 };
  }
  const { year, month: monthValue, day: dayOfMonth } = parts;
  const daysInMonth = [0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334];
  const adjustedYear = monthValue > 2 ? year + 1 : year;
  let days =
    355666 +
    365 * year +
    Math.trunc((adjustedYear + 3) / 4) -
    Math.trunc((adjustedYear + 99) / 100) +
    Math.trunc((adjustedYear + 399) / 400) +
    dayOfMonth +
    daysInMonth[monthValue - 1];

  let jalaliYear = -1595 + 33 * Math.trunc(days / 12053);
  days %= 12053;
  jalaliYear += 4 * Math.trunc(days / 1461);
  days %= 1461;
  if (days > 365) {
    jalaliYear += Math.trunc((days - 1) / 365);
    days = (days - 1) % 365;
  }

  if (days < 186) {
    return {
      year: jalaliYear,
      month: 1 + Math.trunc(days / 31),
      day: 1 + (days % 31),
    };
  }
  return {
    year: jalaliYear,
    month: 7 + Math.trunc((days - 186) / 30),
    day: 1 + ((days - 186) % 30),
  };
}

/** Converts a Jalali date back to Gregorian ISO ("YYYY-MM-DD"); returns null for impossible dates. */
export function jalaliToGregorian(year: number, month: number, day: number): string | null {
  if (month < 1 || month > 12 || day < 1 || day > 31) return null;

  const jalaliYear = year + 1595;
  let days =
    -355668 +
    365 * jalaliYear +
    Math.trunc(jalaliYear / 33) * 8 +
    Math.trunc(((jalaliYear % 33) + 3) / 4) +
    day +
    (month < 7 ? (month - 1) * 31 : (month - 7) * 30 + 186);

  let gregorianYear = 400 * Math.trunc(days / 146097);
  days %= 146097;
  if (days > 36524) {
    days -= 1;
    gregorianYear += 100 * Math.trunc(days / 36524);
    days %= 36524;
    if (days >= 365) days += 1;
  }
  gregorianYear += 4 * Math.trunc(days / 1461);
  days %= 1461;
  if (days > 365) {
    gregorianYear += Math.trunc((days - 1) / 365);
    days = (days - 1) % 365;
  }

  let gregorianDay = days + 1;
  const isLeap =
    (gregorianYear % 4 === 0 && gregorianYear % 100 !== 0) || gregorianYear % 400 === 0;
  const monthLengths = [0, 31, isLeap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  let gregorianMonth = 0;
  while (gregorianMonth < 13 && gregorianDay > monthLengths[gregorianMonth]) {
    gregorianDay -= monthLengths[gregorianMonth];
    gregorianMonth += 1;
  }

  if (!isValidGregorianDate(gregorianYear, gregorianMonth, gregorianDay)) return null;
  // Verify round-trip so e.g. Esfand 30 on non-leap years is rejected cleanly
  const iso = formatIsoDate(gregorianYear, gregorianMonth, gregorianDay);
  const check = toJalali(iso);
  if (check.year !== year || check.month !== month || check.day !== day) return null;
  return iso;
}

export function formatJalaliNumeric(iso: string): string {
  const j = toJalali(iso);
  return `${toPersianDigits(j.year)}/${toPersianDigits(String(j.month).padStart(2, '0'))}/${toPersianDigits(String(j.day).padStart(2, '0'))}`;
}

export function formatJalaliReadable(iso: string, includeYear = true): string {
  const j = toJalali(iso);
  const monthName = JALALI_MONTHS[j.month - 1] ?? String(j.month);
  const dayAndMonth = `${toPersianDigits(j.day)} ${monthName}`;
  return includeYear ? `${dayAndMonth} ${toPersianDigits(j.year)}` : dayAndMonth;
}

export function jalaliMonthName(monthOrIso: number | string): string {
  const month = typeof monthOrIso === 'number' ? monthOrIso : toJalali(monthOrIso).month;
  return JALALI_MONTHS[month - 1] ?? '';
}

export function jalaliDay(iso: string): string {
  return toPersianDigits(toJalali(iso).day);
}

/** Reads a typed date in either calendar: ۱۴۰۴/۰۹/۱۲ is Jalali, 2026-12-03 is Gregorian. */
export function parseDateInput(raw: string): string | null {
  const normalized = fromPersianDigits(raw).trim().replace(/[-.]/g, '/');
  const parts = normalized.split('/');
  if (parts.length !== 3) return null;

  const yearStr = parts[0].trim();
  const monthStr = parts[1].trim();
  const dayStr = parts[2].trim();
  if (!/^\d+$/.test(yearStr) || !/^\d+$/.test(monthStr) || !/^\d+$/.test(dayStr)) {
    return null;
  }

  const year = Number(yearStr);
  const month = Number(monthStr);
  const day = Number(dayStr);

  if (year >= 1200 && year <= 1700) {
    return jalaliToGregorian(year, month, day);
  }
  if (!isValidGregorianDate(year, month, day)) return null;
  return formatIsoDate(year, month, day);
}

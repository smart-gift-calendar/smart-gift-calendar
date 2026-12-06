const PERSIAN_ZERO = 0x06f0;
const ARABIC_ZERO = 0x0660;
const THOUSANDS_SEPARATOR = '\u066C';

export function toPersianDigits(input: string | number): string {
  const str = String(input);
  let out = '';
  for (let i = 0; i < str.length; i++) {
    const code = str.charCodeAt(i);
    if (code >= 48 && code <= 57) {
      out += String.fromCharCode(PERSIAN_ZERO + (code - 48));
    } else {
      out += str[i];
    }
  }
  return out;
}

export function fromPersianDigits(input: string): string {
  let out = '';
  for (let i = 0; i < input.length; i++) {
    const code = input.charCodeAt(i);
    if (code >= PERSIAN_ZERO && code <= 0x06f9) {
      out += String.fromCharCode(48 + (code - PERSIAN_ZERO));
    } else if (code >= ARABIC_ZERO && code <= 0x0669) {
      out += String.fromCharCode(48 + (code - ARABIC_ZERO));
    } else {
      out += input[i];
    }
  }
  return out;
}

export function tomanAmount(amount: number): string {
  const safe = Math.trunc(amount);
  const str = String(Math.abs(safe));
  const groups: string[] = [];
  for (let i = str.length; i > 0; i -= 3) {
    groups.push(str.slice(Math.max(0, i - 3), i));
  }
  const formatted = (safe < 0 ? '-' : '') + groups.reverse().join(THOUSANDS_SEPARATOR);
  return toPersianDigits(formatted);
}

export function toToman(amount: number): string {
  return `${tomanAmount(amount)} تومان`;
}

export function compactToman(amount: number): string {
  if (amount >= 1_000_000) {
    const millions = Math.trunc(amount / 100_000) / 10;
    const text = Number.isInteger(millions) ? String(Math.trunc(millions)) : String(millions);
    return `${toPersianDigits(text).replace('.', '٫')} میلیون`;
  }
  return tomanAmount(amount);
}

import { todayIsoDate } from '../core/jalaliDate';

export type UserRole = 'USER' | 'ADMIN' | 'COMPANY';

export const USER_ROLE_META: Record<
  UserRole,
  { label: string; panelTitle: string; panelSubtitle: string }
> = {
  USER: {
    label: 'کاربر عادی',
    panelTitle: 'پنل کاربری',
    panelSubtitle: 'تقویم مناسبت‌ها، دعوت دوستان و سفارش هدیه',
  },
  ADMIN: {
    label: 'مدیر فروشگاه',
    panelTitle: 'پنل مدیریت فروشگاه',
    panelSubtitle: 'مدیریت سفارش‌ها، هدیه‌ها و کدهای تخفیف',
  },
  COMPANY: {
    label: 'مدیر شرکت',
    panelTitle: 'پنل سازمان',
    panelSubtitle: 'ثبت مناسبت کارکنان و سفارش هدیه سازمانی',
  },
};

export type BirthdayRelation = 'SELF' | 'FAMILY' | 'FRIEND';

export const BIRTHDAY_RELATION_LABELS: Record<BirthdayRelation, string> = {
  SELF: 'خودم',
  FAMILY: 'خانواده',
  FRIEND: 'دوست',
};

export type CompanyEventType = 'BIRTHDAY' | 'ANNIVERSARY' | 'OTHER';

export const COMPANY_EVENT_TYPE_LABELS: Record<CompanyEventType, string> = {
  BIRTHDAY: 'تولد',
  ANNIVERSARY: 'سالگرد',
  OTHER: 'سایر مناسبت‌ها',
};

export const DEFAULT_SELLER_NAME = 'فروشگاه هوشمند';

export type GiftCategoryKey =
  | 'flowers'
  | 'sweets'
  | 'electronics'
  | 'books'
  | 'beauty'
  | 'voucher'
  | 'other';

export const GIFT_CATEGORIES: Array<{ key: GiftCategoryKey; label: string }> = [
  { key: 'flowers', label: 'گل و گیاه' },
  { key: 'sweets', label: 'شکلات و شیرینی' },
  { key: 'electronics', label: 'لوازم الکترونیکی' },
  { key: 'books', label: 'کتاب' },
  { key: 'beauty', label: 'عطر و زیبایی' },
  { key: 'voucher', label: 'کارت هدیه' },
  { key: 'other', label: 'سایر هدیه‌ها' },
];

export function normalizeGiftCategoryKey(key: string): GiftCategoryKey {
  const normalized = key.trim().toLowerCase();
  const match = GIFT_CATEGORIES.find((c) => c.key === normalized);
  return match ? match.key : 'other';
}

export function giftCategoryLabel(key: string): string {
  const normalized = normalizeGiftCategoryKey(key);
  return GIFT_CATEGORIES.find((c) => c.key === normalized)?.label ?? 'سایر هدیه‌ها';
}

export type OrderStatus = 'PENDING' | 'PROCESSING' | 'SHIPPED' | 'DELIVERED';

export const ORDER_STATUS_LIST: OrderStatus[] = [
  'PENDING',
  'PROCESSING',
  'SHIPPED',
  'DELIVERED',
];

export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  PENDING: 'در انتظار',
  PROCESSING: 'در حال پردازش',
  SHIPPED: 'ارسال شده',
  DELIVERED: 'تحویل شده',
};

export interface BirthdayEntry {
  id: string;
  ownerId?: number;
  name: string;
  relation: BirthdayRelation;
  date: string; // ISO YYYY-MM-DD
  note: string;
}

export interface Gift {
  id: string;
  name: string;
  description: string;
  price: number;
  category: string;
  sellerName: string;
  sellerId?: number;
}

export interface Order {
  id: string;
  userId?: number;
  customerRole?: UserRole;
  customerName: string;
  gift: Gift;
  recipientName: string;
  discountCode?: string;
  discountPercent: number;
  createdAt: string; // ISO YYYY-MM-DD
  status: OrderStatus;
}

export function orderTotals(order: Order): {
  subtotal: number;
  discountAmount: number;
  total: number;
} {
  const subtotal = order.gift.price;
  const discountAmount = Math.trunc((subtotal * order.discountPercent) / 100);
  return {
    subtotal,
    discountAmount,
    total: subtotal - discountAmount,
  };
}

export interface DiscountCode {
  code: string;
  percent: number;
  createdBy: string;
  active: boolean;
  expiryDate: string; // ISO YYYY-MM-DD
}

export function isDiscountUsable(
  discount: DiscountCode,
  today: string = todayIsoDate()
): boolean {
  return discount.active && discount.expiryDate >= today;
}

export interface CompanyEvent {
  id: string;
  ownerId?: number;
  employeeName: string;
  type: CompanyEventType;
  date: string; // ISO YYYY-MM-DD
  companyName: string;
}

export interface InviteRegistration {
  ownerId?: number;
  name: string;
  code: string;
}

export interface UserProfile {
  name: string;
  inviteCode: string;
  hasInviteDiscount: boolean;
}

export interface AppState {
  profile: UserProfile;
  userProfiles?: Record<number, UserProfile>;
  birthdays: BirthdayEntry[];
  gifts: Gift[];
  orders: Order[];
  discountCodes: DiscountCode[];
  companyEvents: CompanyEvent[];
  inviteRegistrations: InviteRegistration[];
}

export interface SessionUser {
  id: number;
  name: string;
  role: UserRole;
}

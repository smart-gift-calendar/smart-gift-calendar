import {
  Building2,
  CalendarDays,
  Gift,
  Home,
  Link2,
  ShieldCheck,
  ShoppingBag,
  type LucideIcon,
} from 'lucide-react';
import { UserRole } from '../data/models';

export type AppRoute =
  | 'dashboard'
  | 'calendar'
  | 'shop'
  | 'invite'
  | 'seller'
  | 'admin'
  | 'company';

export interface AppDestination {
  route: AppRoute;
  label: string;
  actionLabel: string;
  icon: LucideIcon;
}

export const APP_DESTINATIONS: Record<AppRoute, AppDestination> = {
  dashboard: {
    route: 'dashboard',
    label: 'داشبورد',
    actionLabel: 'داشبورد',
    icon: Home,
  },
  calendar: {
    route: 'calendar',
    label: 'تقویم',
    actionLabel: 'تقویم',
    icon: CalendarDays,
  },
  invite: {
    route: 'invite',
    label: 'لینک دعوت',
    actionLabel: 'لینک دعوت',
    icon: Link2,
  },
  shop: {
    route: 'shop',
    label: 'فروشگاه',
    actionLabel: 'سفارش هدیه',
    icon: ShoppingBag,
  },
  seller: {
    route: 'seller',
    label: 'ثبت هدیه توسط فروشنده',
    actionLabel: 'ثبت هدیه توسط فروشنده',
    icon: Gift,
  },
  admin: {
    route: 'admin',
    label: 'پنل مدیریت',
    actionLabel: 'پنل مدیریت',
    icon: ShieldCheck,
  },
  company: {
    route: 'company',
    label: 'پنل سازمان',
    actionLabel: 'پنل سازمان',
    icon: Building2,
  },
};

export function tabsForRole(role: UserRole): AppDestination[] {
  switch (role) {
    case 'USER':
      return [
        APP_DESTINATIONS.dashboard,
        APP_DESTINATIONS.calendar,
        APP_DESTINATIONS.shop,
        APP_DESTINATIONS.invite,
      ];
    case 'ADMIN':
      return [APP_DESTINATIONS.dashboard, APP_DESTINATIONS.admin];
    case 'COMPANY':
      return [APP_DESTINATIONS.dashboard, APP_DESTINATIONS.company];
  }
}

export function shortcutsForRole(role: UserRole): AppDestination[] {
  return tabsForRole(role).slice(1);
}

export function isTabForRole(role: UserRole, route: AppRoute): boolean {
  return tabsForRole(role).some((tab) => tab.route === route);
}

/**
 * Seller service is available to every signed-in account as a shared service
 * opened from the account menu, keeping the three role panels intact.
 */
export function canOpenSeller(role: UserRole): boolean {
  return role === 'USER' || role === 'ADMIN' || role === 'COMPANY';
}

export function primaryActionForRole(role: UserRole): AppDestination {
  switch (role) {
    case 'USER':
      return APP_DESTINATIONS.shop;
    case 'ADMIN':
      return APP_DESTINATIONS.admin;
    case 'COMPANY':
      return APP_DESTINATIONS.company;
  }
}

export function occasionsForRole(role: UserRole): AppDestination {
  return role === 'COMPANY' ? APP_DESTINATIONS.company : APP_DESTINATIONS.calendar;
}

import { useCallback, useEffect, useState } from 'react';
import { todayIsoDate } from '../core/jalaliDate';
import { createInitialDemoState } from './demoData';
import {
  AppState,
  BirthdayEntry,
  BirthdayRelation,
  CompanyEvent,
  CompanyEventType,
  DEFAULT_SELLER_NAME,
  DiscountCode,
  Gift,
  Order,
  OrderStatus,
  SessionUser,
  UserProfile,
} from './models';

const STATE_STORAGE_KEY = 'smart_gift_state_v1';

function createId(prefix: string): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return `${prefix}-${crypto.randomUUID()}`;
  }
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`;
}

function loadPersistedState(): AppState {
  try {
    const raw = localStorage.getItem(STATE_STORAGE_KEY);
    if (raw) {
      const parsed = JSON.parse(raw) as Partial<AppState>;
      if (parsed && parsed.profile && Array.isArray(parsed.gifts)) {
        return {
          profile: parsed.profile,
          userProfiles: parsed.userProfiles ?? {},
          birthdays: Array.isArray(parsed.birthdays)
            ? parsed.birthdays.map((b) => ({ ...b, ownerId: b.ownerId ?? 2 }))
            : [],
          gifts: parsed.gifts.map((g) => ({
            ...g,
            sellerName: g.sellerName || DEFAULT_SELLER_NAME,
            category: g.category || '',
          })),
          orders: Array.isArray(parsed.orders) ? parsed.orders : [],
          discountCodes: Array.isArray(parsed.discountCodes) ? parsed.discountCodes : [],
          companyEvents: Array.isArray(parsed.companyEvents)
            ? parsed.companyEvents.map((e) => ({ ...e, ownerId: e.ownerId ?? 3 }))
            : [],
          inviteRegistrations: Array.isArray(parsed.inviteRegistrations)
            ? parsed.inviteRegistrations
            : [],
        };
      }
    }
  } catch {
    // Fall back to demo state
  }
  return createInitialDemoState(todayIsoDate());
}

function persistState(state: AppState): void {
  try {
    localStorage.setItem(STATE_STORAGE_KEY, JSON.stringify(state));
  } catch {
    // Ignore storage errors
  }
}

export function getUserProfile(state: AppState, user: SessionUser | null): UserProfile {
  if (!user) return state.profile;
  if (user.id === 2) {
    return state.userProfiles?.[2] ?? state.profile;
  }
  return (
    state.userProfiles?.[user.id] ?? {
      name: user.name,
      inviteCode: `GIFT${user.id}26`,
      hasInviteDiscount: false,
    }
  );
}

export function getUserBirthdays(state: AppState, user: SessionUser | null): BirthdayEntry[] {
  if (!user) return [];
  return state.birthdays.filter((b) => (b.ownerId ?? 2) === user.id);
}

export function getUserCompanyEvents(state: AppState, user: SessionUser | null): CompanyEvent[] {
  if (!user) return [];
  return state.companyEvents.filter((e) => (e.ownerId ?? 3) === user.id);
}

export function getVisibleOrders(state: AppState, user: SessionUser | null): Order[] {
  if (!user) return [];
  if (user.role === 'ADMIN') return state.orders;
  return state.orders.filter((o) => {
    if (o.userId !== undefined) {
      return o.userId === user.id;
    }
    if (user.role === 'USER' && user.id === 2) {
      return (o.customerRole ?? 'USER') === 'USER';
    }
    if (user.role === 'COMPANY' && user.id === 3) {
      return o.customerRole === 'COMPANY';
    }
    return false;
  });
}

export function getInviteRegistrationsForUser(
  state: AppState,
  user: SessionUser | null
) {
  if (!user) return [];
  return state.inviteRegistrations.filter((r) => (r.ownerId ?? 2) === user.id);
}

export type PlaceOrderResult =
  | { ok: true; order: Order }
  | { ok: false; error: string };

export interface AppActions {
  addBirthday: (
    ownerId: number,
    name: string,
    relation: BirthdayRelation,
    date: string,
    note: string
  ) => void;
  updateBirthday: (
    id: string,
    name: string,
    relation: BirthdayRelation,
    date: string,
    note: string
  ) => void;
  deleteBirthday: (id: string) => void;
  addCompanyEvent: (
    ownerId: number,
    employeeName: string,
    type: CompanyEventType,
    date: string,
    companyName: string
  ) => void;
  updateCompanyEvent: (
    id: string,
    employeeName: string,
    type: CompanyEventType,
    date: string,
    companyName: string
  ) => void;
  deleteCompanyEvent: (id: string) => void;
  bulkAddCompanyEvents: (
    ownerId: number,
    events: Array<{
      employeeName: string;
      type: CompanyEventType;
      date: string;
      companyName: string;
    }>
  ) => void;
  placeOrder: (
    user: SessionUser,
    customerName: string,
    giftId: string,
    recipientName: string,
    discountCode: string
  ) => PlaceOrderResult;
  placeCompanyOrder: (
    user: SessionUser,
    companyName: string,
    giftId: string,
    recipientName: string
  ) => Order | null;
  registerThroughInvite: (
    user: SessionUser,
    name: string,
    inviteCode: string,
    birthday: string
  ) => boolean;
  addGift: (
    name: string,
    description: string,
    price: number,
    category?: string,
    sellerName?: string,
    sellerId?: number
  ) => void;
  updateGift: (
    id: string,
    name: string,
    description: string,
    price: number,
    category?: string,
    sellerName?: string
  ) => void;
  deleteGift: (id: string) => void;
  addDiscountCode: (code: string, percent: number, expiryDate: string) => boolean;
  toggleDiscountActive: (code: string) => void;
  deleteDiscountCode: (code: string) => void;
  updateOrderStatus: (orderId: string, status: OrderStatus) => void;
  resetDemoData: () => void;
}

export function useAppRepository(): { state: AppState; actions: AppActions } {
  const [state, setState] = useState<AppState>(() => loadPersistedState());

  useEffect(() => {
    persistState(state);
  }, [state]);

  const addBirthday = useCallback(
    (
      ownerId: number,
      name: string,
      relation: BirthdayRelation,
      date: string,
      note: string
    ) => {
      const entry: BirthdayEntry = {
        id: createId('birthday'),
        ownerId,
        name: name.trim(),
        relation,
        date,
        note: note.trim(),
      };
      setState((prev) => ({
        ...prev,
        birthdays: [...prev.birthdays, entry],
      }));
    },
    []
  );

  const updateBirthday = useCallback(
    (id: string, name: string, relation: BirthdayRelation, date: string, note: string) => {
      setState((prev) => ({
        ...prev,
        birthdays: prev.birthdays.map((b) =>
          b.id === id
            ? {
                ...b,
                name: name.trim(),
                relation,
                date,
                note: note.trim(),
              }
            : b
        ),
      }));
    },
    []
  );

  const deleteBirthday = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      birthdays: prev.birthdays.filter((b) => b.id !== id),
    }));
  }, []);

  const addCompanyEvent = useCallback(
    (
      ownerId: number,
      employeeName: string,
      type: CompanyEventType,
      date: string,
      companyName: string
    ) => {
      const event: CompanyEvent = {
        id: createId('event'),
        ownerId,
        employeeName: employeeName.trim(),
        type,
        date,
        companyName: companyName.trim(),
      };
      setState((prev) => ({
        ...prev,
        companyEvents: [...prev.companyEvents, event],
      }));
    },
    []
  );

  const updateCompanyEvent = useCallback(
    (
      id: string,
      employeeName: string,
      type: CompanyEventType,
      date: string,
      companyName: string
    ) => {
      setState((prev) => ({
        ...prev,
        companyEvents: prev.companyEvents.map((ev) =>
          ev.id === id
            ? {
                ...ev,
                employeeName: employeeName.trim(),
                type,
                date,
                companyName: companyName.trim(),
              }
            : ev
        ),
      }));
    },
    []
  );

  const deleteCompanyEvent = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      companyEvents: prev.companyEvents.filter((ev) => ev.id !== id),
    }));
  }, []);

  const bulkAddCompanyEvents = useCallback(
    (
      ownerId: number,
      events: Array<{
        employeeName: string;
        type: CompanyEventType;
        date: string;
        companyName: string;
      }>
    ) => {
      const newEvents: CompanyEvent[] = events.map((ev) => ({
        id: createId('event'),
        ownerId,
        employeeName: ev.employeeName.trim(),
        type: ev.type,
        date: ev.date,
        companyName: ev.companyName.trim(),
      }));
      setState((prev) => ({
        ...prev,
        companyEvents: [...prev.companyEvents, ...newEvents],
      }));
    },
    []
  );

  const placeOrder = useCallback(
    (
      user: SessionUser,
      customerName: string,
      giftId: string,
      recipientName: string,
      discountCode: string
    ): PlaceOrderResult => {
      const gift = state.gifts.find((g) => g.id === giftId);
      if (!gift) {
        return { ok: false, error: 'هدیه انتخاب‌شده پیدا نشد.' };
      }

      const today = todayIsoDate();
      const trimmedCode = discountCode.trim();
      let appliedDiscount: DiscountCode | undefined;

      if (trimmedCode) {
        const match = state.discountCodes.find(
          (c) => c.code.toLowerCase() === trimmedCode.toLowerCase()
        );
        if (!match) {
          return { ok: false, error: 'کد تخفیف وارد شده معتبر نیست.' };
        }
        if (!match.active) {
          return { ok: false, error: 'این کد تخفیف غیرفعال شده است.' };
        }
        if (match.expiryDate < today) {
          return { ok: false, error: 'مهلت استفاده از این کد تخفیف به پایان رسیده است.' };
        }
        appliedDiscount = match;
      }

      const order: Order = {
        id: createId('order'),
        userId: user.id,
        customerRole: user.role,
        customerName: customerName.trim(),
        gift,
        recipientName: recipientName.trim(),
        discountCode: appliedDiscount?.code,
        discountPercent: appliedDiscount ? appliedDiscount.percent : 0,
        createdAt: today,
        status: 'PENDING',
      };

      setState((prev) => ({
        ...prev,
        orders: [order, ...prev.orders],
      }));
      return { ok: true, order };
    },
    [state.gifts, state.discountCodes]
  );

  const placeCompanyOrder = useCallback(
    (
      user: SessionUser,
      companyName: string,
      giftId: string,
      recipientName: string
    ): Order | null => {
      const gift = state.gifts.find((g) => g.id === giftId);
      if (!gift) return null;
      const order: Order = {
        id: createId('order'),
        userId: user.id,
        customerRole: 'COMPANY',
        customerName: companyName.trim(),
        gift,
        recipientName: recipientName.trim(),
        discountPercent: 0,
        createdAt: todayIsoDate(),
        status: 'PENDING',
      };
      setState((prev) => ({
        ...prev,
        orders: [order, ...prev.orders],
      }));
      return order;
    },
    [state.gifts]
  );

  const registerThroughInvite = useCallback(
    (user: SessionUser, name: string, inviteCode: string, birthday: string): boolean => {
      const profile = getUserProfile(state, user);
      const normalized = inviteCode.trim().toUpperCase();
      if (!normalized || normalized !== profile.inviteCode.toUpperCase()) {
        return false;
      }

      const trimmedName = name.trim();
      const userRegs = getInviteRegistrationsForUser(state, user);
      const userBirthdays = getUserBirthdays(state, user);

      const alreadyRegistered = userRegs.some(
        (reg) =>
          reg.name.toLowerCase() === trimmedName.toLowerCase() &&
          reg.code.toUpperCase() === normalized
      );
      const alreadyInCalendar = userBirthdays.some(
        (b) =>
          b.name.toLowerCase() === trimmedName.toLowerCase() &&
          b.date === birthday &&
          b.relation === 'FRIEND'
      );

      setState((prev) => {
        const currentProfile = getUserProfile(prev, user);
        const updatedProfile: UserProfile = {
          ...currentProfile,
          hasInviteDiscount: true,
        };
        return {
          ...prev,
          birthdays:
            alreadyRegistered || alreadyInCalendar
              ? prev.birthdays
              : [
                  ...prev.birthdays,
                  {
                    id: createId('birthday'),
                    ownerId: user.id,
                    name: trimmedName,
                    relation: 'FRIEND',
                    date: birthday,
                    note: '',
                  },
                ],
          inviteRegistrations: alreadyRegistered
            ? prev.inviteRegistrations
            : [
                ...prev.inviteRegistrations,
                { ownerId: user.id, name: trimmedName, code: normalized },
              ],
          profile: user.id === 2 ? updatedProfile : prev.profile,
          userProfiles: {
            ...(prev.userProfiles ?? {}),
            [user.id]: updatedProfile,
          },
        };
      });
      return true;
    },
    [state]
  );

  const addGift = useCallback(
    (
      name: string,
      description: string,
      price: number,
      category = '',
      sellerName: string = DEFAULT_SELLER_NAME,
      sellerId?: number
    ) => {
      const gift: Gift = {
        id: createId('gift'),
        name: name.trim(),
        description: description.trim(),
        price,
        category: category.trim(),
        sellerName: sellerName.trim() || DEFAULT_SELLER_NAME,
        sellerId,
      };
      setState((prev) => ({
        ...prev,
        gifts: [...prev.gifts, gift],
      }));
    },
    []
  );

  const updateGift = useCallback(
    (
      id: string,
      name: string,
      description: string,
      price: number,
      category = '',
      sellerName: string = DEFAULT_SELLER_NAME
    ) => {
      setState((prev) => ({
        ...prev,
        gifts: prev.gifts.map((g) =>
          g.id === id
            ? {
                ...g,
                name: name.trim(),
                description: description.trim(),
                price,
                category: category.trim(),
                sellerName: sellerName.trim() || DEFAULT_SELLER_NAME,
              }
            : g
        ),
      }));
    },
    []
  );

  const deleteGift = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      gifts: prev.gifts.filter((g) => g.id !== id),
    }));
  }, []);

  const addDiscountCode = useCallback(
    (code: string, percent: number, expiryDate: string): boolean => {
      const normalized = code.trim().toUpperCase();
      if (!normalized || percent < 1 || percent > 100) return false;
      if (state.discountCodes.some((c) => c.code.toUpperCase() === normalized)) {
        return false;
      }
      const discount: DiscountCode = {
        code: normalized,
        percent,
        createdBy: 'مدیر',
        active: true,
        expiryDate,
      };
      setState((prev) => ({
        ...prev,
        discountCodes: [...prev.discountCodes, discount],
      }));
      return true;
    },
    [state.discountCodes]
  );

  const toggleDiscountActive = useCallback((code: string) => {
    setState((prev) => ({
      ...prev,
      discountCodes: prev.discountCodes.map((d) =>
        d.code === code ? { ...d, active: !d.active } : d
      ),
    }));
  }, []);

  const deleteDiscountCode = useCallback((code: string) => {
    setState((prev) => ({
      ...prev,
      discountCodes: prev.discountCodes.filter((d) => d.code !== code),
    }));
  }, []);

  const updateOrderStatus = useCallback((orderId: string, status: OrderStatus) => {
    setState((prev) => ({
      ...prev,
      orders: prev.orders.map((o) => (o.id === orderId ? { ...o, status } : o)),
    }));
  }, []);

  const resetDemoData = useCallback(() => {
    setState(createInitialDemoState(todayIsoDate()));
  }, []);

  return {
    state,
    actions: {
      addBirthday,
      updateBirthday,
      deleteBirthday,
      addCompanyEvent,
      updateCompanyEvent,
      deleteCompanyEvent,
      bulkAddCompanyEvents,
      placeOrder,
      placeCompanyOrder,
      registerThroughInvite,
      addGift,
      updateGift,
      deleteGift,
      addDiscountCode,
      toggleDiscountActive,
      deleteDiscountCode,
      updateOrderStatus,
      resetDemoData,
    },
  };
}

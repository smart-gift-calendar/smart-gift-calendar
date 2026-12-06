import { addDaysIso, addMonthsIso, todayIsoDate } from '../core/jalaliDate';
import { AppState, DEFAULT_SELLER_NAME, Gift } from './models';

export function createInitialDemoState(today: string = todayIsoDate()): AppState {
  const flowers: Gift = {
    id: 'gift-flowers',
    name: 'دسته گل رز',
    description: 'گل تازه فصلی، دسته‌شده با روبان',
    price: 3_500_000,
    category: 'flowers',
    sellerName: 'گلستان بهار',
  };
  const chocolates: Gift = {
    id: 'gift-chocolates',
    name: 'جعبه شکلات',
    description: 'شکلات‌های ممتاز با طعم‌های متنوع',
    price: 2_400_000,
    category: 'sweets',
    sellerName: DEFAULT_SELLER_NAME,
  };
  const watch: Gift = {
    id: 'gift-watch',
    name: 'ساعت هوشمند',
    description: 'پیگیری فعالیت روزانه و اعلان‌ها',
    price: 12_000_000,
    category: 'electronics',
    sellerName: DEFAULT_SELLER_NAME,
  };
  const books: Gift = {
    id: 'gift-books',
    name: 'ست کتاب',
    description: 'مجموعه‌ای از رمان‌های پرفروش',
    price: 4_500_000,
    category: 'books',
    sellerName: DEFAULT_SELLER_NAME,
  };
  const perfume: Gift = {
    id: 'gift-perfume',
    name: 'ست عطر',
    description: 'ادوپرفیوم همراه با لوسیون هم‌خانواده',
    price: 6_800_000,
    category: 'beauty',
    sellerName: DEFAULT_SELLER_NAME,
  };
  const giftCard: Gift = {
    id: 'gift-voucher',
    name: 'کارت هدیه',
    description: 'تا خودش هدیه دلخواهش را انتخاب کند',
    price: 5_000_000,
    category: 'voucher',
    sellerName: DEFAULT_SELLER_NAME,
  };

  return {
    profile: {
      name: 'کاربر مهمان',
      inviteCode: 'GIFT2026',
      hasInviteDiscount: false,
    },
    userProfiles: {
      2: {
        name: 'user',
        inviteCode: 'GIFT2026',
        hasInviteDiscount: false,
      },
    },
    birthdays: [
      {
        id: 'birthday-sarah',
        ownerId: 2,
        name: 'سارا',
        relation: 'FRIEND',
        date: addDaysIso(today, 1),
        note: 'عاشق قهوه و کتاب',
      },
      {
        id: 'birthday-mother',
        ownerId: 2,
        name: 'مادر',
        relation: 'FAMILY',
        date: addDaysIso(today, 10),
        note: 'گل و شکلات را دوست دارد',
      },
      {
        id: 'birthday-self',
        ownerId: 2,
        name: 'خودم',
        relation: 'SELF',
        date: addDaysIso(today, 3),
        note: 'تولد خودم',
      },
      {
        id: 'birthday-ali',
        ownerId: 2,
        name: 'علی',
        relation: 'FRIEND',
        date: addDaysIso(today, 25),
        note: 'کتاب‌خوان و علاقه‌مند به فناوری',
      },
    ],
    gifts: [flowers, chocolates, watch, books, perfume, giftCard],
    orders: [
      {
        id: 'order-demo-1',
        userId: 2,
        customerRole: 'USER',
        customerName: 'سارا',
        gift: flowers,
        recipientName: 'مادر',
        discountPercent: 0,
        createdAt: addDaysIso(today, -2),
        status: 'PROCESSING',
      },
    ],
    discountCodes: [
      {
        code: 'FRIEND10',
        percent: 10,
        createdBy: 'دعوت دوستان',
        active: true,
        expiryDate: addMonthsIso(today, 6),
      },
      {
        code: 'WELCOME5',
        percent: 5,
        createdBy: 'سیستم',
        active: true,
        expiryDate: addMonthsIso(today, 3),
      },
      {
        code: 'SPRING15',
        percent: 15,
        createdBy: 'مدیر',
        active: true,
        expiryDate: addMonthsIso(today, 1),
      },
    ],
    companyEvents: [
      {
        id: 'event-nazanin',
        ownerId: 3,
        employeeName: 'نازنین رضایی',
        type: 'BIRTHDAY',
        date: addDaysIso(today, 7),
        companyName: 'شرکت آفتاب',
      },
      {
        id: 'event-amir',
        ownerId: 3,
        employeeName: 'امیر کریمی',
        type: 'ANNIVERSARY',
        date: addDaysIso(today, 14),
        companyName: 'شرکت آفتاب',
      },
      {
        id: 'event-maryam',
        ownerId: 3,
        employeeName: 'مریم احمدی',
        type: 'OTHER',
        date: addDaysIso(today, 21),
        companyName: 'شرکت آفتاب',
      },
    ],
    inviteRegistrations: [],
  };
}

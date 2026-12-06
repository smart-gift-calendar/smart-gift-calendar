import { useEffect, useState } from 'react';
import { clearSession, getSavedSession } from './data/auth';
import { SessionUser } from './data/models';
import {
  getInviteRegistrationsForUser,
  getUserBirthdays,
  getUserCompanyEvents,
  getUserProfile,
  getVisibleOrders,
  useAppRepository,
} from './data/repository';
import { AppRoute, canOpenSeller } from './ui/AppDestinations';
import { MainScaffold } from './ui/MainScaffold';
import { AdminScreen } from './ui/screens/AdminScreen';
import { CalendarScreen } from './ui/screens/CalendarScreen';
import { CompanyScreen } from './ui/screens/CompanyScreen';
import { DashboardScreen } from './ui/screens/DashboardScreen';
import { InviteScreen } from './ui/screens/InviteScreen';
import { LoginScreen } from './ui/screens/LoginScreen';
import { SellerScreen } from './ui/screens/SellerScreen';
import { ShopScreen } from './ui/screens/ShopScreen';
import { SignUpScreen } from './ui/screens/SignUpScreen';

const THEME_STORAGE_KEY = 'smart_gift_theme_v1';

function getInitialDarkPreference(): boolean {
  try {
    const saved = localStorage.getItem(THEME_STORAGE_KEY);
    if (saved === 'dark') return true;
    if (saved === 'light') return false;
  } catch {
    // Ignore storage access errors
  }
  return typeof window !== 'undefined'
    ? window.matchMedia('(prefers-color-scheme: dark)').matches
    : false;
}

export function App() {
  const [session, setSession] = useState<SessionUser | null>(() => getSavedSession());
  const [authScreen, setAuthScreen] = useState<'login' | 'signup'>('login');
  const [route, setRoute] = useState<AppRoute>('dashboard');
  const [shopPrefillRecipient, setShopPrefillRecipient] = useState<string>('');
  const [isDark, setIsDark] = useState<boolean>(() => getInitialDarkPreference());

  const { state, actions } = useAppRepository();

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDark);
    try {
      localStorage.setItem(THEME_STORAGE_KEY, isDark ? 'dark' : 'light');
    } catch {
      // Ignore storage errors
    }
  }, [isDark]);

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'auto' });
  }, [route, session]);

  const handleAuthSuccess = (user: SessionUser) => {
    setSession(user);
    setShopPrefillRecipient('');
    setRoute('dashboard');
  };

  const handleLogout = () => {
    clearSession();
    setSession(null);
    setAuthScreen('login');
    setShopPrefillRecipient('');
    setRoute('dashboard');
  };

  const handleOrderForRecipient = (recipientName: string) => {
    setShopPrefillRecipient(recipientName);
    setRoute('shop');
  };

  if (!session) {
    if (authScreen === 'signup') {
      return (
        <SignUpScreen
          onSuccess={handleAuthSuccess}
          onNavigateToLogin={() => setAuthScreen('login')}
        />
      );
    }
    return (
      <LoginScreen
        onSuccess={handleAuthSuccess}
        onNavigateToSignUp={() => setAuthScreen('signup')}
      />
    );
  }

  const userProfile = getUserProfile(state, session);
  const userBirthdays = getUserBirthdays(state, session);
  const userCompanyEvents = getUserCompanyEvents(state, session);
  const visibleOrders = getVisibleOrders(state, session);
  const userInviteRegistrations = getInviteRegistrationsForUser(state, session);

  return (
    <MainScaffold
      user={session}
      selectedRoute={route}
      isDark={isDark}
      onToggleTheme={() => setIsDark((prev) => !prev)}
      onNavigate={(nextRoute) => {
        if (nextRoute !== 'shop') setShopPrefillRecipient('');
        setRoute(nextRoute);
      }}
      onLogout={handleLogout}
      onResetData={actions.resetDemoData}
    >
      {route === 'dashboard' && (
        <DashboardScreen
          user={session}
          birthdays={userBirthdays}
          companyEvents={userCompanyEvents}
          orders={visibleOrders}
          gifts={state.gifts}
          discountCodes={state.discountCodes}
          onNavigate={setRoute}
          onOrderForRecipient={handleOrderForRecipient}
          onLogout={handleLogout}
        />
      )}

      {route === 'calendar' && (
        <CalendarScreen
          birthdays={userBirthdays}
          onAddBirthday={(name, relation, date, note) =>
            actions.addBirthday(session.id, name, relation, date, note)
          }
          onUpdateBirthday={actions.updateBirthday}
          onDeleteBirthday={actions.deleteBirthday}
          onOrderGiftFor={handleOrderForRecipient}
        />
      )}

      {route === 'shop' && (
        <ShopScreen
          user={session}
          gifts={state.gifts}
          birthdays={userBirthdays}
          orders={visibleOrders}
          discountCodes={state.discountCodes}
          hasInviteDiscount={userProfile.hasInviteDiscount}
          initialRecipient={shopPrefillRecipient}
          onPlaceOrder={(customerName, giftId, recipientName, discountCode) =>
            actions.placeOrder(session, customerName, giftId, recipientName, discountCode)
          }
        />
      )}

      {route === 'invite' && (
        <InviteScreen
          inviteCode={userProfile.inviteCode}
          hasDiscount={userProfile.hasInviteDiscount}
          registrations={userInviteRegistrations}
          onRegisterFriend={(name, code, birthday) =>
            actions.registerThroughInvite(session, name, code, birthday)
          }
        />
      )}

      {route === 'seller' &&
        (canOpenSeller(session.role) ? (
          <SellerScreen
            sellerId={session.id}
            sellerName={session.name}
            gifts={state.gifts}
            onSaveGift={(id, name, description, price, category) => {
              if (id === null) {
                actions.addGift(name, description, price, category, session.name, session.id);
              } else {
                actions.updateGift(id, name, description, price, category, session.name);
              }
            }}
            onDeleteGift={actions.deleteGift}
          />
        ) : (
          <p className="p-4 text-[14px] text-[var(--error)]">دسترسی غیرمجاز است.</p>
        ))}

      {route === 'admin' &&
        (session.role === 'ADMIN' ? (
          <AdminScreen
            orders={state.orders}
            gifts={state.gifts}
            discounts={state.discountCodes}
            onUpdateStatus={actions.updateOrderStatus}
            onSaveGift={(id, name, description, price, category, sellerName) => {
              if (id === null) {
                actions.addGift(name, description, price, category, sellerName);
              } else {
                actions.updateGift(id, name, description, price, category, sellerName);
              }
            }}
            onDeleteGift={actions.deleteGift}
            onCreateDiscount={actions.addDiscountCode}
            onToggleDiscount={actions.toggleDiscountActive}
            onDeleteDiscount={actions.deleteDiscountCode}
          />
        ) : (
          <p className="p-4 text-[14px] text-[var(--error)]">دسترسی غیرمجاز است.</p>
        ))}

      {route === 'company' &&
        (session.role === 'COMPANY' ? (
          <CompanyScreen
            user={session}
            events={userCompanyEvents}
            gifts={state.gifts}
            orders={visibleOrders}
            onAddEvent={(employeeName, type, date, companyName) =>
              actions.addCompanyEvent(session.id, employeeName, type, date, companyName)
            }
            onUpdateEvent={actions.updateCompanyEvent}
            onDeleteEvent={actions.deleteCompanyEvent}
            onBulkAddEvents={(events) => actions.bulkAddCompanyEvents(session.id, events)}
            onPlaceOrder={(companyName, giftId, recipientName) =>
              actions.placeCompanyOrder(session, companyName, giftId, recipientName)
            }
          />
        ) : (
          <p className="p-4 text-[14px] text-[var(--error)]">دسترسی غیرمجاز است.</p>
        ))}
    </MainScaffold>
  );
}

export default App;

import React, { useEffect, useRef, useState } from 'react';
import { Gift, LogOut, Moon, MoreVertical, RotateCcw, Sun } from 'lucide-react';
import { SessionUser, USER_ROLE_META } from '../data/models';
import {
  APP_DESTINATIONS,
  AppRoute,
  canOpenSeller,
  isTabForRole,
  tabsForRole,
} from './AppDestinations';
import { ConfirmDialog } from './components/Common';

interface MainScaffoldProps {
  user: SessionUser;
  selectedRoute: AppRoute;
  isDark: boolean;
  onToggleTheme: () => void;
  onNavigate: (route: AppRoute) => void;
  onLogout: () => void;
  onResetData: () => void;
  children: React.ReactNode;
}

export function MainScaffold({
  user,
  selectedRoute,
  isDark,
  onToggleTheme,
  onNavigate,
  onLogout,
  onResetData,
  children,
}: MainScaffoldProps) {
  const [menuOpen, setMenuOpen] = useState(false);
  const [confirmResetOpen, setConfirmResetOpen] = useState(false);
  const menuRef = useRef<HTMLDivElement>(null);

  const tabs = tabsForRole(user.role);
  const roleMeta = USER_ROLE_META[user.role];
  const currentDest = APP_DESTINATIONS[selectedRoute] ?? APP_DESTINATIONS.dashboard;

  useEffect(() => {
    if (!menuOpen) return;
    const handleClickOutside = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setMenuOpen(false);
      }
    };
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setMenuOpen(false);
    };
    document.addEventListener('mousedown', handleClickOutside);
    window.addEventListener('keydown', handleKey);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      window.removeEventListener('keydown', handleKey);
    };
  }, [menuOpen]);

  const handleTabClick = (route: AppRoute) => {
    if (!isTabForRole(user.role, route)) return;
    onNavigate(route);
  };

  const handleOpenSeller = () => {
    setMenuOpen(false);
    if (canOpenSeller(user.role)) {
      onNavigate('seller');
    }
  };

  return (
    <div className="min-h-screen w-full bg-[var(--bg)] flex flex-col lg:flex-row">
      {/* Desktop RTL side rail (hidden on mobile) */}
      <aside className="hidden lg:flex lg:flex-col lg:w-64 lg:shrink-0 border-l border-[var(--outline)] bg-[var(--surface)] p-4 justify-between sticky top-0 h-screen">
        <div className="flex flex-col gap-6">
          <div className="flex items-center gap-3 px-2 pt-1">
            <div className="w-10 h-10 rounded-[14px] hero-gradient flex items-center justify-center shrink-0">
              <Gift className="w-5 h-5 text-white" />
            </div>
            <div className="min-w-0">
              <p className="text-[15px] font-bold text-[var(--on-surface)] truncate">
                تقویم هوشمند هدیه
              </p>
              <p className="text-[11px] text-[var(--on-surface-variant)] truncate">
                {roleMeta.panelTitle}
              </p>
            </div>
          </div>

          <nav className="flex flex-col gap-1" aria-label="ناوبری اصلی">
            {tabs.map((tab) => {
              const Icon = tab.icon;
              const selected = tab.route === selectedRoute;
              return (
                <button
                  key={tab.route}
                  type="button"
                  onClick={() => handleTabClick(tab.route)}
                  aria-current={selected ? 'page' : undefined}
                  className={`w-full min-h-[44px] flex items-center gap-3 rounded-full px-4 py-2.5 text-[14px] font-medium transition-colors cursor-pointer ${
                    selected
                      ? 'bg-[var(--primary-container)] text-[var(--primary)] font-bold'
                      : 'text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)]'
                  }`}
                >
                  <Icon className="w-5 h-5 shrink-0" />
                  <span className="truncate">{tab.label}</span>
                </button>
              );
            })}
          </nav>
        </div>

        <div className="flex flex-col gap-1.5 border-t border-[var(--outline)] pt-4">
          <div className="px-2 pb-1">
            <p className="text-[14px] font-bold text-[var(--on-surface)] truncate">
              {user.name}
            </p>
            <p className="text-[12px] text-[var(--on-surface-variant)]">{roleMeta.label}</p>
          </div>
          <button
            type="button"
            onClick={handleOpenSeller}
            className={`w-full min-h-[44px] flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium transition-colors cursor-pointer ${
              selectedRoute === 'seller'
                ? 'bg-[var(--primary-container)] text-[var(--primary)] font-bold'
                : 'text-[var(--on-surface)] hover:bg-[var(--surface-variant)]'
            }`}
          >
            <Gift className="w-4 h-4 shrink-0" />
            <span className="truncate">ثبت هدیه توسط فروشنده</span>
          </button>
          <button
            type="button"
            onClick={onToggleTheme}
            className="w-full min-h-[44px] flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
          >
            {isDark ? <Sun className="w-4 h-4 shrink-0" /> : <Moon className="w-4 h-4 shrink-0" />}
            <span className="truncate">{isDark ? 'نمای روشن' : 'نمای تاریک'}</span>
          </button>
          <button
            type="button"
            onClick={() => setConfirmResetOpen(true)}
            className="w-full min-h-[44px] flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
          >
            <RotateCcw className="w-4 h-4 shrink-0" />
            <span className="truncate">بازنشانی داده‌های نمایشی</span>
          </button>
          <button
            type="button"
            onClick={onLogout}
            className="w-full min-h-[44px] flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium text-[var(--error)] hover:bg-[var(--error-container)] transition-colors cursor-pointer"
          >
            <LogOut className="w-4 h-4 shrink-0" />
            <span className="truncate">خروج</span>
          </button>
        </div>
      </aside>

      {/* Main Column */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top App Bar */}
        <header className="sticky top-0 z-30 bg-[var(--surface)]/95 backdrop-blur-sm border-b border-[var(--outline)] px-4 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex flex-col min-w-0">
            <span className="text-[16px] font-bold leading-6 text-[var(--on-surface)] truncate">
              {currentDest.label}
            </span>
            <span className="text-[11px] font-medium leading-4 text-[var(--on-surface-variant)] truncate">
              {roleMeta.panelTitle}
            </span>
          </div>

          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={onToggleTheme}
              aria-label={isDark ? 'تغییر به نمای روشن' : 'تغییر به نمای تاریک'}
              className="w-11 h-11 rounded-full flex items-center justify-center text-[var(--on-surface)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
            >
              {isDark ? <Sun className="w-5 h-5" /> : <Moon className="w-5 h-5" />}
            </button>

            <div className="relative" ref={menuRef}>
              <button
                type="button"
                onClick={() => setMenuOpen((prev) => !prev)}
                aria-label="منوی حساب کاربری"
                aria-expanded={menuOpen}
                aria-haspopup="menu"
                className="w-11 h-11 rounded-full flex items-center justify-center text-[var(--on-surface)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
              >
                <MoreVertical className="w-5 h-5" />
              </button>

              {menuOpen && (
                <div
                  role="menu"
                  className="absolute left-0 top-12 z-40 w-64 rounded-[16px] border border-[var(--outline)] bg-[var(--surface)] shadow-lg py-1.5 overflow-hidden"
                >
                  <div className="px-4 py-2.5">
                    <p className="text-[15px] font-bold text-[var(--on-surface)] truncate">
                      {user.name}
                    </p>
                    <p className="text-[12px] text-[var(--on-surface-variant)]">{roleMeta.label}</p>
                  </div>
                  <hr className="border-[var(--outline)]" />
                  <button
                    type="button"
                    role="menuitem"
                    onClick={handleOpenSeller}
                    className="w-full min-h-[44px] flex items-center gap-3 px-4 py-2.5 text-[14px] text-[var(--on-surface)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer text-right"
                  >
                    <Gift className="w-[18px] h-[18px] text-[var(--on-surface-variant)] shrink-0" />
                    <span>ثبت هدیه توسط فروشنده</span>
                  </button>
                  <hr className="border-[var(--outline)]" />
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      setMenuOpen(false);
                      onLogout();
                    }}
                    className="w-full min-h-[44px] flex items-center gap-3 px-4 py-2.5 text-[14px] text-[var(--on-surface)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer text-right"
                  >
                    <LogOut className="w-[18px] h-[18px] text-[var(--on-surface-variant)] shrink-0" />
                    <span>خروج</span>
                  </button>
                  <hr className="border-[var(--outline)]" />
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() => {
                      setMenuOpen(false);
                      setConfirmResetOpen(true);
                    }}
                    className="w-full min-h-[44px] flex items-center gap-3 px-4 py-2.5 text-[14px] text-[var(--on-surface)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer text-right"
                  >
                    <RotateCcw className="w-[18px] h-[18px] text-[var(--on-surface-variant)] shrink-0" />
                    <span>بازنشانی داده‌های نمایشی</span>
                  </button>
                </div>
              )}
            </div>
          </div>
        </header>

        {/* Main Content */}
        <main className="flex-1 pb-24 lg:pb-8">
          <div className="w-full max-w-4xl mx-auto">{children}</div>
        </main>

        {/* Bottom Navigation Bar (Mobile / Tablet) */}
        <nav
          aria-label="ناوبری پایین"
          className="lg:hidden fixed bottom-0 inset-x-0 z-30 bg-[var(--surface)]/95 backdrop-blur-sm border-t border-[var(--outline)] h-[68px] flex items-center justify-around px-2"
        >
          {tabs.map((tab) => {
            const Icon = tab.icon;
            const selected = tab.route === selectedRoute;
            return (
              <button
                key={tab.route}
                type="button"
                onClick={() => handleTabClick(tab.route)}
                aria-current={selected ? 'page' : undefined}
                className="flex flex-col items-center justify-center gap-1 flex-1 min-h-[48px] py-1 cursor-pointer"
              >
                <span
                  className={`px-4 py-1 rounded-full transition-colors ${
                    selected
                      ? 'bg-[var(--primary-container)] text-[var(--primary)]'
                      : 'text-[var(--on-surface-variant)]'
                  }`}
                >
                  <Icon className="w-5 h-5" />
                </span>
                <span
                  className={`text-[11px] font-medium leading-4 whitespace-nowrap ${
                    selected
                      ? 'text-[var(--primary)] font-bold'
                      : 'text-[var(--on-surface-variant)]'
                  }`}
                >
                  {tab.label}
                </span>
              </button>
            );
          })}
        </nav>
      </div>

      <ConfirmDialog
        open={confirmResetOpen}
        title="بازنشانی داده‌ها"
        message="همهٔ تغییرهای ذخیره‌شده پاک و داده‌های نمونه بازگردانی می‌شوند. ادامه می‌دهید؟"
        confirmLabel="بازنشانی"
        destructive
        onConfirm={() => {
          onResetData();
          setConfirmResetOpen(false);
        }}
        onCancel={() => setConfirmResetOpen(false)}
      />
    </div>
  );
}

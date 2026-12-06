import React, { useState } from 'react';
import { Gift } from 'lucide-react';
import { loginUser } from '../../data/auth';
import { SessionUser } from '../../data/models';
import { AppCard, OutlinedField, StatusBanner } from '../components/Common';

interface LoginScreenProps {
  onSuccess: (user: SessionUser) => void;
  onNavigateToSignUp: () => void;
}

export function LoginScreen({ onSuccess, onNavigateToSignUp }: LoginScreenProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const result = loginUser(email, password);
    if (result.ok) {
      setError(null);
      onSuccess(result.user);
    } else {
      setError(result.error);
    }
  };

  const fillDemo = (demoEmail: string, demoPassword: string) => {
    setEmail(demoEmail);
    setPassword(demoPassword);
    setError(null);
  };

  return (
    <div className="min-h-screen w-full bg-[var(--bg)] flex flex-col items-center justify-center p-6">
      <div className="w-full max-w-md flex flex-col items-center">
        <div className="w-[68px] h-[68px] rounded-[24px] hero-gradient flex items-center justify-center shadow-sm">
          <Gift className="w-[34px] h-[34px] text-white" />
        </div>

        <h1 className="mt-3 text-[24px] font-bold leading-[34px] text-[var(--on-surface)] text-center">
          تقویم هوشمند هدیه
        </h1>
        <p className="text-[14px] leading-[23px] text-[var(--on-surface-variant)] text-center mb-6">
          برای مدیریت مناسبت‌ها و سفارش هدیه وارد شوید
        </p>

        <AppCard>
          <form onSubmit={handleSubmit} className="flex flex-col gap-3">
            <OutlinedField
              label="ایمیل"
              value={email}
              onChange={(val) => {
                setEmail(val);
                setError(null);
              }}
              type="email"
              dir="ltr"
              placeholder="name@example.com"
              required
            />
            <OutlinedField
              label="رمز عبور"
              value={password}
              onChange={(val) => {
                setPassword(val);
                setError(null);
              }}
              type="password"
              dir="ltr"
              required
            />

            {error && <StatusBanner variant="error" message={error} />}

            <button
              type="submit"
              className="w-full min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
            >
              ورود
            </button>
          </form>

          <button
            type="button"
            onClick={onNavigateToSignUp}
            className="w-full min-h-[44px] py-2 text-[14px] font-medium text-[var(--primary)] hover:underline cursor-pointer"
          >
            حساب کاربری ندارید؟ ثبت‌نام کنید
          </button>

          <hr className="border-[var(--outline)] my-1" />

          <div className="flex flex-col gap-1">
            <h2 className="text-[14px] font-bold text-[var(--on-surface)]">
              ورود سریع نمایشی
            </h2>
            <p className="text-[12px] leading-5 text-[var(--on-surface-variant)]">
              یکی از سه پنل را انتخاب کنید تا اطلاعات ورود پر شود.
            </p>
          </div>

          <div className="grid grid-cols-3 gap-2 pt-1">
            <button
              type="button"
              onClick={() => fillDemo('user@smartgift.app', '1234')}
              className="min-h-[44px] rounded-full border border-[var(--outline)] py-2 px-2 text-[12px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer whitespace-nowrap"
            >
              کاربر
            </button>
            <button
              type="button"
              onClick={() => fillDemo('admin@smartgift.app', 'admin123')}
              className="min-h-[44px] rounded-full border border-[var(--outline)] py-2 px-2 text-[12px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer whitespace-nowrap"
            >
              مدیر
            </button>
            <button
              type="button"
              onClick={() => fillDemo('company@smartgift.app', '1234')}
              className="min-h-[44px] rounded-full border border-[var(--outline)] py-2 px-2 text-[12px] font-medium text-[var(--primary)] hover:bg-[var(--primary-container)] transition-colors cursor-pointer whitespace-nowrap"
            >
              سازمان
            </button>
          </div>
        </AppCard>
      </div>
    </div>
  );
}

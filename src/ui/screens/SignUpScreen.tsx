import React, { useState } from 'react';
import { Building2, Gift, User } from 'lucide-react';
import { MIN_PASSWORD_LENGTH, registerUser } from '../../data/auth';
import { SessionUser } from '../../data/models';
import { toPersianDigits } from '../../core/persianFormat';
import { AppCard, OutlinedField, StatusBanner } from '../components/Common';

interface SignUpScreenProps {
  onSuccess: (user: SessionUser) => void;
  onNavigateToLogin: () => void;
}

export function SignUpScreen({ onSuccess, onNavigateToLogin }: SignUpScreenProps) {
  const [accountType, setAccountType] = useState<'USER' | 'COMPANY'>('USER');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const result = registerUser(name, email, password, confirmPassword, accountType);
    if (result.ok) {
      setError(null);
      onSuccess(result.user);
    } else {
      setError(result.error);
    }
  };

  return (
    <div className="min-h-screen w-full bg-[var(--bg)] flex flex-col items-center justify-center p-6">
      <div className="w-full max-w-md flex flex-col items-center">
        <div className="w-[68px] h-[68px] rounded-[24px] hero-gradient flex items-center justify-center shadow-sm">
          <Gift className="w-[34px] h-[34px] text-white" />
        </div>

        <h1 className="mt-3 text-[24px] font-bold leading-[34px] text-[var(--on-surface)] text-center">
          ساخت حساب کاربری
        </h1>
        <p className="text-[14px] leading-[23px] text-[var(--on-surface-variant)] text-center mb-6">
          برای استفاده از تقویم هوشمند هدیه ثبت‌نام کنید
        </p>

        <AppCard>
          <form onSubmit={handleSubmit} className="flex flex-col gap-3">
            <div className="flex flex-col gap-1.5">
              <span className="text-[12px] font-medium text-[var(--on-surface-variant)] px-1">
                نوع حساب
              </span>
              <div className="grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setAccountType('USER');
                    setError(null);
                  }}
                  className={`min-h-[44px] rounded-full px-3 py-2 text-[13px] font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                    accountType === 'USER'
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
                  }`}
                >
                  <User className="w-4 h-4" />
                  <span>کاربر عادی</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setAccountType('COMPANY');
                    setError(null);
                  }}
                  className={`min-h-[44px] rounded-full px-3 py-2 text-[13px] font-medium flex items-center justify-center gap-1.5 transition-colors cursor-pointer ${
                    accountType === 'COMPANY'
                      ? 'bg-[var(--primary)] text-[var(--on-primary)]'
                      : 'bg-[var(--surface-variant)] text-[var(--on-surface-variant)]'
                  }`}
                >
                  <Building2 className="w-4 h-4" />
                  <span>حساب سازمانی</span>
                </button>
              </div>
            </div>

            <OutlinedField
              label={accountType === 'COMPANY' ? 'نام سازمان یا شرکت' : 'نام'}
              value={name}
              onChange={(val) => {
                setName(val);
                setError(null);
              }}
              required
            />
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
              supportingText={`حداقل ${toPersianDigits(MIN_PASSWORD_LENGTH)} کاراکتر`}
              required
            />
            <OutlinedField
              label="تکرار رمز عبور"
              value={confirmPassword}
              onChange={(val) => {
                setConfirmPassword(val);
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
              ثبت‌نام
            </button>
          </form>

          <button
            type="button"
            onClick={onNavigateToLogin}
            className="w-full min-h-[44px] py-2 text-[14px] font-medium text-[var(--primary)] hover:underline cursor-pointer"
          >
            قبلاً ثبت‌نام کرده‌اید؟ وارد شوید
          </button>
        </AppCard>
      </div>
    </div>
  );
}

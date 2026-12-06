import React, { useEffect, useState } from 'react';
import { Check, Copy, Gift, Tag, User } from 'lucide-react';
import { parseDateInput } from '../../core/jalaliDate';
import { InviteRegistration } from '../../data/models';
import {
  AppCard,
  EmptyState,
  OutlinedField,
  SectionHeader,
  StatusBanner,
} from '../components/Common';

interface InviteScreenProps {
  inviteCode: string;
  hasDiscount: boolean;
  registrations: InviteRegistration[];
  onRegisterFriend: (name: string, code: string, birthday: string) => boolean;
}

export function InviteScreen({
  inviteCode: ownerInviteCode,
  hasDiscount,
  registrations,
  onRegisterFriend,
}: InviteScreenProps) {
  const [inviteCode, setInviteCode] = useState(ownerInviteCode);
  const [friendName, setFriendName] = useState('');
  const [birthdayText, setBirthdayText] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [registeredName, setRegisteredName] = useState<string | null>(null);
  const [copiedType, setCopiedType] = useState<'code' | 'link' | null>(null);

  useEffect(() => {
    setInviteCode(ownerInviteCode);
  }, [ownerInviteCode]);

  const inviteLink = `https://smartgiftcalendar.app/invite/${ownerInviteCode}`;

  const copyText = async (value: string, kind: 'code' | 'link') => {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(value);
      }
      setCopiedType(kind);
      window.setTimeout(() => setCopiedType(null), 2000);
    } catch {
      // Fallback: ignore if clipboard is blocked
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedDate = parseDateInput(birthdayText);
    if (!friendName.trim()) {
      setRegisteredName(null);
      setError('نام دوست الزامی است.');
      return;
    }
    if (!parsedDate) {
      setRegisteredName(null);
      setError('تاریخ را به شکل ۱۴۰۵/۰۹/۱۲ یا 2026-12-03 وارد کنید.');
      return;
    }
    const ok = onRegisterFriend(friendName.trim(), inviteCode, parsedDate);
    if (ok) {
      setRegisteredName(friendName.trim());
      setError(null);
      setFriendName('');
      setBirthdayText('');
    } else {
      setRegisteredName(null);
      setError('کد دعوت نامعتبر است.');
    }
  };

  return (
    <div className="w-full p-4 lg:p-6 flex flex-col gap-4">
      {/* Hero Banner */}
      <div className="relative w-full rounded-[28px] overflow-hidden hero-gradient p-[22px] flex flex-col gap-2">
        <div
          aria-hidden="true"
          className="absolute top-4 left-4 w-24 h-24 rounded-full bg-white/10 pointer-events-none"
        />
        <div className="relative z-10 flex items-center gap-2 text-white">
          <Tag className="w-5 h-5 shrink-0" />
          <h1 className="text-[19px] font-bold leading-7">دعوت از دوستان</h1>
        </div>
        <p className="relative z-10 text-[12px] leading-5 text-white/95">
          لینک دعوت شخصی خود را به اشتراک بگذارید. دوستانی که عضو شوند کد تخفیف ۱۰٪ دریافت می‌کنند.
        </p>
        <div className="relative z-10 flex items-center gap-2.5 pt-1 flex-wrap">
          <button
            type="button"
            onClick={() => copyText(ownerInviteCode, 'code')}
            className="min-h-[40px] inline-flex items-center gap-1.5 rounded-full bg-white text-[#8E1F49] px-3.5 py-2 text-[14px] font-bold hover:bg-white/95 transition-colors cursor-pointer"
          >
            <span>{ownerInviteCode}</span>
            {copiedType === 'code' ? (
              <Check className="w-4 h-4 text-[#0F7C6B]" />
            ) : (
              <Copy className="w-3.5 h-3.5 opacity-80" />
            )}
          </button>
          <button
            type="button"
            onClick={() => copyText(inviteLink, 'link')}
            className="min-h-[40px] inline-flex items-center gap-1.5 rounded-full bg-white/15 hover:bg-white/25 text-white px-3.5 py-2 text-[12px] font-medium transition-colors cursor-pointer"
          >
            {copiedType === 'link' ? (
              <>
                <Check className="w-3.5 h-3.5" />
                <span>لینک کپی شد!</span>
              </>
            ) : (
              <>
                <Copy className="w-3.5 h-3.5" />
                <span>کپی لینک دعوت</span>
              </>
            )}
          </button>
        </div>
        <p className="relative z-10 text-[11px] text-white/85 truncate" dir="ltr">
          {inviteLink}
        </p>
        {hasDiscount && (
          <p className="relative z-10 text-[12px] font-medium text-white pt-1">
            شما برای ثبت‌نام از طریق دعوت، تخفیف FRIEND10 دریافت کردید.
          </p>
        )}
      </div>

      {/* Registration Form */}
      <AppCard>
        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <h2 className="text-[16px] font-bold text-[var(--on-surface)]">
            دوست از طریق لینک ثبت‌نام می‌کند
          </h2>
          <OutlinedField
            label="کد دعوت"
            value={inviteCode}
            onChange={(v) => {
              setInviteCode(v);
              setError(null);
            }}
            dir="ltr"
            required
          />
          <OutlinedField
            label="نام دوست"
            value={friendName}
            onChange={(v) => {
              setFriendName(v);
              setError(null);
            }}
            required
          />
          <OutlinedField
            label="تولد دوست (۱۴۰۵/۰۹/۱۲ یا 2026-12-03)"
            value={birthdayText}
            onChange={(v) => {
              setBirthdayText(v);
              setError(null);
            }}
            dir="ltr"
            placeholder="1405/09/12"
            required
          />

          {error && <StatusBanner variant="error" message={error} />}
          {registeredName && (
            <StatusBanner
              variant="success"
              message={`ثبت شد! ${registeredName} به تقویم اضافه شد و تخفیف FRIEND10 فعال است.`}
            />
          )}

          <button
            type="submit"
            className="w-full min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] py-2.5 px-4 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
          >
            ثبت دوست
          </button>
        </form>
      </AppCard>

      <SectionHeader title="ثبت‌نام‌های اخیر دعوت" />

      {registrations.length === 0 ? (
        <EmptyState
          icon={User}
          title="هنوز ثبت‌نامی انجام نشده است."
          body="لینک دعوت شخصی خود را به اشتراک بگذارید. دوستانی که عضو شوند کد تخفیف ۱۰٪ دریافت می‌کنند."
        />
      ) : (
        <div className="flex flex-col gap-2.5">
          {registrations.map((reg, idx) => (
            <AppCard key={`${reg.name}-${reg.code}-${idx}`}>
              <div className="flex items-center gap-2.5">
                <div
                  className="w-[38px] h-[38px] rounded-full flex items-center justify-center shrink-0"
                  style={{
                    backgroundColor: 'var(--joy-mint-container)',
                    color: 'var(--joy-mint-ink)',
                  }}
                >
                  <Gift className="w-5 h-5" />
                </div>
                <p className="text-[14px] text-[var(--on-surface)]">
                  {reg.name} با کد {reg.code} ثبت‌نام کرد
                </p>
              </div>
            </AppCard>
          ))}
        </div>
      )}
    </div>
  );
}

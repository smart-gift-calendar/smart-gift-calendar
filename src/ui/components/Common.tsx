import React, { useEffect, useRef, useState } from 'react';
import { AlertCircle, CheckCircle2, Eye, EyeOff, type LucideIcon } from 'lucide-react';

interface AppCardProps {
  children: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
}

export function AppCard({ children, className = '', style }: AppCardProps) {
  return (
    <div
      style={style}
      className={`w-full rounded-[24px] border border-[var(--outline)] bg-[var(--surface)] p-4 flex flex-col gap-2 ${className}`}
    >
      {children}
    </div>
  );
}

interface SectionHeaderProps {
  title: string;
  trailing?: React.ReactNode;
  className?: string;
}

export function SectionHeader({ title, trailing, className = '' }: SectionHeaderProps) {
  return (
    <div className={`w-full flex items-center gap-2 ${className}`}>
      <span
        aria-hidden="true"
        className="w-1 h-[18px] rounded-full shrink-0 bg-gradient-to-b from-[#C0336A] to-[#F2A33C]"
      />
      <h2 className="text-[16px] font-bold leading-6 text-[var(--on-surface)] flex-1">
        {title}
      </h2>
      {trailing}
    </div>
  );
}

interface PillProps {
  text: string;
  bgColor: string;
  textColor: string;
  className?: string;
}

export function Pill({ text, bgColor, textColor, className = '' }: PillProps) {
  return (
    <span
      style={{ backgroundColor: bgColor, color: textColor }}
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-[12px] font-medium leading-[18px] whitespace-nowrap shrink-0 ${className}`}
    >
      {text}
    </span>
  );
}

interface ScreenIntroProps {
  title: string;
  subtitle: string;
}

export function ScreenIntro({ title, subtitle }: ScreenIntroProps) {
  return (
    <div className="w-full flex flex-col gap-0.5">
      <h1 className="text-[24px] font-bold leading-[34px] text-[var(--on-surface)]">
        {title}
      </h1>
      <p className="text-[14px] leading-[23px] text-[var(--on-surface-variant)]">
        {subtitle}
      </p>
    </div>
  );
}

interface EmptyStateProps {
  icon: LucideIcon;
  title: string;
  body: string;
  actionLabel?: string;
  onAction?: () => void;
}

export function EmptyState({ icon: Icon, title, body, actionLabel, onAction }: EmptyStateProps) {
  return (
    <div className="w-full py-6 flex flex-col items-center text-center gap-2">
      <div className="w-14 h-14 rounded-full bg-[var(--primary-container)] text-[var(--primary)] flex items-center justify-center">
        <Icon className="w-6 h-6" />
      </div>
      <h3 className="text-[16px] font-bold leading-6 text-[var(--on-surface)]">{title}</h3>
      <p className="text-[12px] leading-5 text-[var(--on-surface-variant)] max-w-sm">{body}</p>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="mt-1 min-h-[44px] rounded-full bg-[var(--primary)] text-[var(--on-primary)] px-5 py-2.5 text-[14px] font-medium hover:opacity-95 transition-opacity cursor-pointer"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}

interface StatusBannerProps {
  variant: 'error' | 'success';
  message: string;
}

export function StatusBanner({ variant, message }: StatusBannerProps) {
  const isError = variant === 'error';
  return (
    <div
      role={isError ? 'alert' : 'status'}
      className="w-full rounded-[14px] px-3.5 py-2.5 flex items-center gap-2 text-[13px] font-medium"
      style={{
        backgroundColor: isError ? 'var(--error-container)' : 'var(--joy-mint-container)',
        color: isError ? 'var(--on-error-container)' : 'var(--joy-mint-ink)',
      }}
    >
      {isError ? (
        <AlertCircle className="w-4 h-4 shrink-0" />
      ) : (
        <CheckCircle2 className="w-4 h-4 shrink-0" />
      )}
      <span>{message}</span>
    </div>
  );
}

interface ConfirmDialogProps {
  open: boolean;
  title: string;
  message: string;
  confirmLabel: string;
  cancelLabel?: string;
  destructive?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

export function ConfirmDialog({
  open,
  title,
  message,
  confirmLabel,
  cancelLabel = 'انصراف',
  destructive = false,
  onConfirm,
  onCancel,
}: ConfirmDialogProps) {
  const cancelBtnRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!open) return;
    cancelBtnRef.current?.focus();
    const handleKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onCancel();
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [open, onCancel]);

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/45 p-4 backdrop-blur-[2px]"
      onClick={onCancel}
      role="dialog"
      aria-modal="true"
      aria-labelledby="confirm-dialog-title"
    >
      <div
        className="w-full max-w-sm rounded-[24px] border border-[var(--outline)] bg-[var(--surface)] p-6 flex flex-col gap-3 shadow-xl"
        onClick={(e) => e.stopPropagation()}
      >
        <h3
          id="confirm-dialog-title"
          className="text-[19px] font-bold leading-7 text-[var(--on-surface)]"
        >
          {title}
        </h3>
        <p className="text-[14px] leading-[23px] text-[var(--on-surface-variant)]">{message}</p>
        <div className="flex items-center justify-end gap-2 pt-2">
          <button
            ref={cancelBtnRef}
            type="button"
            onClick={onCancel}
            className="min-h-[44px] rounded-full px-4 py-2 text-[14px] font-medium text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            onClick={onConfirm}
            className={`min-h-[44px] rounded-full px-5 py-2 text-[14px] font-medium transition-opacity hover:opacity-90 cursor-pointer ${
              destructive
                ? 'bg-[var(--error)] text-white dark:text-[#2c0907]'
                : 'bg-[var(--primary)] text-[var(--on-primary)]'
            }`}
          >
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}

interface OutlinedFieldProps {
  label: string;
  value: string;
  onChange?: (val: string) => void;
  type?: string;
  readOnly?: boolean;
  multiline?: boolean;
  supportingText?: string;
  errorText?: string;
  leadingIcon?: LucideIcon;
  dir?: 'rtl' | 'ltr';
  placeholder?: string;
  required?: boolean;
}

export function OutlinedField({
  label,
  value,
  onChange,
  type = 'text',
  readOnly = false,
  multiline = false,
  supportingText,
  errorText,
  leadingIcon: LeadingIcon,
  dir,
  placeholder,
  required = false,
}: OutlinedFieldProps) {
  const [showPassword, setShowPassword] = useState(false);
  const isPassword = type === 'password';
  const effectiveType = isPassword ? (showPassword ? 'text' : 'password') : type;

  return (
    <label className="w-full flex flex-col gap-1">
      <span className="text-[12px] font-medium text-[var(--on-surface-variant)] px-1 flex items-center gap-1">
        <span>{label}</span>
        {required && (
          <span className="text-[var(--error)]" aria-hidden="true">
            *
          </span>
        )}
      </span>
      <div className="relative flex items-center">
        {LeadingIcon && (
          <LeadingIcon className="w-[18px] h-[18px] text-[var(--on-surface-variant)] absolute right-3.5 pointer-events-none" />
        )}
        {multiline ? (
          <textarea
            value={value}
            onChange={(e) => onChange?.(e.target.value)}
            readOnly={readOnly}
            rows={2}
            dir={dir}
            placeholder={placeholder}
            aria-invalid={errorText ? true : undefined}
            className={`w-full rounded-[12px] border bg-[var(--surface)] px-3.5 py-2.5 text-[14px] text-[var(--on-surface)] focus:outline-none focus:ring-1 transition-colors ${
              errorText
                ? 'border-[var(--error)] focus:border-[var(--error)] focus:ring-[var(--error)]'
                : 'border-[var(--outline)] focus:border-[var(--primary)] focus:ring-[var(--primary)]'
            } ${LeadingIcon ? 'pr-10' : ''} ${
              readOnly ? 'opacity-75 bg-[var(--surface-container-low)]' : ''
            }`}
          />
        ) : (
          <input
            type={effectiveType}
            value={value}
            onChange={(e) => onChange?.(e.target.value)}
            readOnly={readOnly}
            dir={dir}
            placeholder={placeholder}
            aria-invalid={errorText ? true : undefined}
            className={`w-full min-h-[44px] rounded-[12px] border bg-[var(--surface)] px-3.5 py-2.5 text-[14px] text-[var(--on-surface)] focus:outline-none focus:ring-1 transition-colors ${
              errorText
                ? 'border-[var(--error)] focus:border-[var(--error)] focus:ring-[var(--error)]'
                : 'border-[var(--outline)] focus:border-[var(--primary)] focus:ring-[var(--primary)]'
            } ${LeadingIcon ? 'pr-10' : ''} ${isPassword ? 'pl-11' : ''} ${
              readOnly ? 'opacity-75 bg-[var(--surface-container-low)]' : ''
            }`}
          />
        )}
        {isPassword && (
          <button
            type="button"
            onClick={() => setShowPassword((prev) => !prev)}
            aria-label={showPassword ? 'پنهان کردن رمز عبور' : 'نمایش رمز عبور'}
            className="absolute left-1 w-10 h-10 rounded-full flex items-center justify-center text-[var(--on-surface-variant)] hover:bg-[var(--surface-variant)] transition-colors cursor-pointer"
          >
            {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
          </button>
        )}
      </div>
      {errorText ? (
        <span className="text-[11px] leading-4 text-[var(--error)] px-1">{errorText}</span>
      ) : (
        supportingText && (
          <span className="text-[11px] leading-4 text-[var(--on-surface-variant)] px-1">
            {supportingText}
          </span>
        )
      )}
    </label>
  );
}

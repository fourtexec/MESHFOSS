import React, { useState } from 'react';
import { Check, QrCode, UserCheck, X } from 'lucide-react';
import { LiquidGlassSurface } from '../liquid/LiquidGlassSurface';
import type { DesignStyle, MeshThemePalette } from '../../lib/meshCore';
import type { LiquidOpticsConfig } from '../../lib/liquidGlassMath';
import type { Translations } from '../../lib/i18n';
import type { MeshAccount } from '../../data/meshSeedData';

interface AccountsAuthModalProps {
  open: boolean;
  onClose: () => void;
  accounts: MeshAccount[];
  activeAccountId: string;
  onSelectAccount: (id: string) => void;
  designStyle: DesignStyle;
  optics: LiquidOpticsConfig;
  theme: MeshThemePalette;
  tr: Translations;
}

export const AccountsAuthModal: React.FC<AccountsAuthModalProps> = ({
  open,
  onClose,
  accounts,
  activeAccountId,
  onSelectAccount,
  designStyle,
  optics,
  theme,
  tr,
}) => {
  const [tab, setTab] = useState<'accounts' | 'qr'>('accounts');
  if (!open) return null;

  const textPrimary = theme.isLight ? 'text-slate-900' : 'text-slate-50';
  const textMuted = theme.isLight ? 'text-slate-600' : 'text-slate-300/80';
  const dividerClass = theme.isLight ? 'border-slate-900/10' : 'border-white/10';

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 p-4 backdrop-blur-md"
      role="dialog"
      aria-modal="true"
      aria-label={tr.accounts}
    >
      <LiquidGlassSurface
        cornerRadius={30}
        designStyle={designStyle}
        optics={optics}
        isLight={theme.isLight}
        className="w-full max-w-lg p-6"
      >
        <div className="flex items-center justify-between gap-4">
          <h2 className={`font-display text-lg font-bold ${textPrimary}`}>
            {tr.accounts} · {tr.demoMode}
          </h2>
          <button
            type="button"
            onClick={onClose}
            aria-label={tr.close}
            className={`flex h-10 w-10 items-center justify-center rounded-full ${
              theme.isLight ? 'hover:bg-slate-900/10' : 'hover:bg-white/10'
            }`}
          >
            <X className={`h-5 w-5 ${textPrimary}`} />
          </button>
        </div>

        {/* Mode switch */}
        <div className="mt-4 grid grid-cols-2 gap-1.5">
          {(
            [
              ['accounts', tr.accounts, <UserCheck key="u" className="h-3.5 w-3.5" />],
              ['qr', 'QR-код', <QrCode key="q" className="h-3.5 w-3.5" />],
            ] as const
          ).map(([key, label, icon]) => (
            <button
              key={key}
              type="button"
              onClick={() => setTab(key)}
              className={`flex min-h-[40px] items-center justify-center gap-1.5 rounded-2xl px-3 py-2 text-xs font-semibold transition-colors whitespace-nowrap ${
                tab === key
                  ? theme.isLight
                    ? 'bg-white text-slate-950 shadow-sm'
                    : 'bg-white/20 text-white'
                  : `${textMuted} hover:bg-white/10`
              }`}
            >
              {icon}
              <span>{label}</span>
            </button>
          ))}
        </div>

        {tab === 'accounts' && (
          <div className={`mt-5 divide-y ${dividerClass}`}>
            {accounts.map((acc) => {
              const active = acc.id === activeAccountId;
              return (
                <button
                  key={acc.id}
                  type="button"
                  onClick={() => {
                    onSelectAccount(acc.id);
                    onClose();
                  }}
                  className={`flex w-full items-center justify-between gap-3 py-3.5 text-left transition-colors ${
                    theme.isLight ? 'hover:bg-slate-900/5' : 'hover:bg-white/6'
                  }`}
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <div
                      className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl font-display text-sm font-bold text-white"
                      style={{ backgroundColor: theme.primary }}
                    >
                      {acc.initials}
                    </div>
                    <div className="min-w-0">
                      <p className={`truncate font-display text-sm font-semibold ${textPrimary}`}>
                        {acc.name}
                      </p>
                      <p className={`truncate text-xs ${textMuted}`}>
                        {acc.className} · {acc.school}
                      </p>
                    </div>
                  </div>
                  {active && <Check className="h-5 w-5 shrink-0 text-emerald-400" />}
                </button>
              );
            })}
          </div>
        )}

        {tab === 'qr' && (
          <div className="mt-5 flex flex-col items-center gap-4 text-center">
            <p className={`max-w-sm text-sm leading-relaxed ${textMuted}`}>{tr.qrPortalHelp}</p>
            <a href="https://school.mos.ru/" target="_blank" rel="noopener noreferrer"
              className="inline-flex min-h-[42px] items-center gap-2 rounded-2xl px-5 py-2 text-sm font-semibold text-white"
              style={{ backgroundColor: theme.primary }}>
              <QrCode className="h-4 w-4" aria-hidden="true" />
              {tr.openSchoolPortal}
            </a>
          </div>
        )}
      </LiquidGlassSurface>
    </div>
  );
};

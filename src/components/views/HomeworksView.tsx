import React, { useMemo, useState } from 'react';
import { CheckCircle2, Circle, Search } from 'lucide-react';
import { LiquidGlassSurface } from '../liquid/LiquidGlassSurface';
import type { DesignStyle, MeshThemePalette } from '../../lib/meshCore';
import type { LiquidOpticsConfig } from '../../lib/liquidGlassMath';
import type { Translations } from '../../lib/i18n';
import type { HomeworkItem } from '../../data/meshSeedData';

interface HomeworksViewProps {
  homeworks: HomeworkItem[];
  focusedHomeworkId?: string | null;
  onToggleDone: (id: string) => void;
  designStyle: DesignStyle;
  optics: LiquidOpticsConfig;
  theme: MeshThemePalette;
  tr: Translations;
}

type FilterMode = 'all' | 'pending' | 'done' | 'cdz';

export const HomeworksView: React.FC<HomeworksViewProps> = ({
  homeworks,
  focusedHomeworkId,
  onToggleDone,
  designStyle,
  optics,
  theme,
  tr,
}) => {
  const [filter, setFilter] = useState<FilterMode>('all');
  const [search, setSearch] = useState('');
  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return homeworks.filter((hw) => {
      if (filter === 'pending' && hw.done) return false;
      if (filter === 'done' && !hw.done) return false;
      if (filter === 'cdz' && !hw.cdz) return false;
      if (q && !hw.subject.toLowerCase().includes(q) && !hw.description.toLowerCase().includes(q)) {
        return false;
      }
      return true;
    });
  }, [homeworks, filter, search]);

  const pendingCount = useMemo(() => homeworks.filter((h) => !h.done).length, [homeworks]);
  const doneCount = homeworks.length - pendingCount;

  const textPrimary = theme.isLight ? 'text-slate-900' : 'text-slate-50';
  const textMuted = theme.isLight ? 'text-slate-600' : 'text-slate-300/80';
  const dividerClass = theme.isLight ? 'border-slate-900/10' : 'border-white/10';

  return (
    <div className="space-y-6">
      {/* Search & segmented filter bar */}
      <LiquidGlassSurface
        cornerRadius={24}
        designStyle={designStyle}
        optics={optics}
        isLight={theme.isLight}
        className="p-4"
      >
        <div className="flex flex-col gap-3 md:flex-row md:items-center md:justify-between">
          <div className="relative flex-1">
            <Search className={`pointer-events-none absolute top-1/2 left-3.5 h-4 w-4 -translate-y-1/2 ${textMuted}`} aria-hidden="true" />
            <input
              type="search"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder={tr.searchPlaceholder}
              aria-label={tr.searchPlaceholder}
              className={`min-h-[42px] w-full rounded-2xl border py-2 pr-4 pl-10 text-sm outline-none transition-colors focus:border-sky-400 ${
                theme.isLight
                  ? 'border-slate-900/12 bg-white/70 text-slate-900 placeholder:text-slate-500'
                  : 'border-white/12 bg-white/6 text-white placeholder:text-slate-400'
              }`}
            />
          </div>

          <div className="flex flex-wrap items-center gap-1" role="tablist" aria-label={tr.homeworks}>
            {(
              [
                ['all', `${tr.all} (${homeworks.length})`],
                ['pending', `${tr.pending} (${pendingCount})`],
                ['done', `${tr.done} (${doneCount})`],
                ['cdz', tr.cdzOnly],
              ] as const
            ).map(([key, label]) => (
              <button
                key={key}
                type="button"
                role="tab"
                aria-selected={filter === key}
                onClick={() => setFilter(key)}
                className={`min-h-[40px] rounded-xl px-3.5 py-1.5 text-xs font-semibold transition-colors whitespace-nowrap shrink-0 ${
                  filter === key
                    ? theme.isLight
                      ? 'bg-white text-slate-950 shadow-sm'
                      : 'bg-white/20 text-white'
                    : `${textMuted} hover:bg-white/10`
                }`}
              >
                {label}
              </button>
            ))}
          </div>
        </div>
      </LiquidGlassSurface>

      {/* Homework list */}
      <LiquidGlassSurface
        as="section"
        ariaLabel={tr.homeworks}
        cornerRadius={28}
        designStyle={designStyle}
        optics={optics}
        isLight={theme.isLight}
      >
        {filtered.length === 0 ? (
          <div className="px-6 py-12 text-center">
            <p className={`text-sm ${textMuted}`}>{tr.emptyHomework}</p>
          </div>
        ) : (
          filtered.map((hw, idx) => {
            const focused = focusedHomeworkId === hw.id;
            return (
              <div
                key={hw.id}
                className={`flex items-start gap-4 px-5 py-4 sm:px-6 ${
                  idx > 0 ? `border-t ${dividerClass}` : ''
                } ${focused ? (theme.isLight ? 'bg-sky-500/10' : 'bg-white/8') : ''}`}
              >
                <button
                  type="button"
                  disabled={Boolean(hw.cdz)}
                  onClick={() => onToggleDone(hw.id)}
                  aria-label={`${hw.done ? tr.done : tr.pending}: ${hw.subject}`}
                  aria-pressed={hw.done}
                  className="mt-0.5 flex h-10 w-10 shrink-0 items-center justify-center rounded-xl transition-colors hover:bg-white/10 focus-visible:outline-2 focus-visible:outline-sky-400"
                >
                  {hw.done ? (
                    <CheckCircle2 className="h-5 w-5 text-emerald-400" />
                  ) : (
                    <Circle className={`h-5 w-5 ${textMuted}`} />
                  )}
                </button>

                <div className="min-w-0 flex-1 space-y-1.5">
                  <div className="flex flex-wrap items-baseline justify-between gap-2">
                    <h3
                      className={`font-display text-base font-semibold ${
                        hw.done ? `line-through opacity-60 ${textPrimary}` : textPrimary
                      }`}
                    >
                      {hw.subject}
                    </h3>
                    <span className={`text-xs tabular-nums ${textMuted}`}>{hw.dueLabel}</span>
                  </div>

                  <p className={`text-sm leading-relaxed ${hw.done ? 'opacity-60' : ''} ${textMuted}`}>
                    {hw.description}
                  </p>

                  {hw.cdz && (
                    <div className="pt-2 flex flex-wrap items-center justify-between gap-3">
                      <div className={`text-xs ${textMuted}`}>
                        <span className={`font-semibold ${textPrimary}`}>{hw.cdz.title}</span>
                        <span aria-hidden="true"> · </span>
                        <span>{hw.cdz.publisher}</span>
                        <span> · {hw.cdz.status === 'completed' ? tr.done : hw.cdz.status === 'in_progress' ? tr.cdzInProgress : tr.cdzNotStarted}</span>
                        {typeof hw.cdz.scorePercent === 'number' && (
                          <>
                            <span aria-hidden="true"> · </span>
                            <span className="font-mono font-semibold text-emerald-400 tabular-nums">
                              LRS {hw.cdz.scorePercent}%
                            </span>
                          </>
                        )}
                      </div>

                    </div>
                  )}
                </div>
              </div>
            );
          })
        )}
      </LiquidGlassSurface>

    </div>
  );
};

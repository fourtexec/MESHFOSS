import type { HomeworkItem } from '../data/meshSeedData';

/** Migrate personal checkmarks. A saved desktop checkbox cannot establish a CDZ result. */
export function restoreHomeworkCompletion(
  catalogue: HomeworkItem[],
  saved: unknown,
  legacy: unknown,
): HomeworkItem[] {
  const done = new Map<string, boolean>();
  if (Array.isArray(legacy)) {
    for (const row of legacy) {
      if (row && typeof row.id === 'string' && typeof row.done === 'boolean') done.set(row.id, row.done);
    }
  }
  if (saved && typeof saved === 'object' && !Array.isArray(saved)) {
    for (const [id, value] of Object.entries(saved)) {
      if (typeof value === 'boolean') done.set(id, value);
    }
  }
  return catalogue.map(hw => hw.cdz ? hw : { ...hw, done: done.get(hw.id) ?? hw.done });
}

import test from 'node:test';
import assert from 'node:assert/strict';
import { restoreHomeworkCompletion } from './homeworkCompletion';
import type { HomeworkItem } from '../data/meshSeedData';

const ordinary: HomeworkItem = { id: 'regular', subject: '', dueDate: '', dueLabel: '', description: '', done: true };
const digital: HomeworkItem = { ...ordinary, id: 'digital', done: false,
  cdz: { id: 'result', title: '', publisher: '', status: 'in_progress', scorePercent: 40 } };

test('legacy homework data preserves ordinary checkmarks and the supplied digital result', () => {
  const legacy = [{ ...digital, done: true, cdz: { status: 'completed', scorePercent: 100 } }, { id: ordinary.id, done: false }];
  const [homework, result] = restoreHomeworkCompletion([ordinary, digital], null, legacy);
  assert.equal(homework.done, false);
  assert.equal(result, digital);
});

test('new checkmarks take precedence and malformed storage falls back to catalogue data', () => {
  const rows = restoreHomeworkCompletion([ordinary, digital], { regular: true, digital: true }, [{ id: 'regular', done: false }]);
  assert.deepEqual(rows, [ordinary, digital]);
  assert.deepEqual(restoreHomeworkCompletion([ordinary], [], [null, 'bad']), [ordinary]);
});

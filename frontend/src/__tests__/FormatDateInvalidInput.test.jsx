import { describe, expect, it } from 'vitest';
import { formatDate } from '../utils/format';
describe('formatDate invalid input', () => { it('preserves invalid date strings for diagnosis', () => { expect(formatDate('not-a-calendar-date')).toBe('not-a-calendar-date'); }); });
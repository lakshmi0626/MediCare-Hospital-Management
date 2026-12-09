import { describe, expect, it } from 'vitest';
import { formatDate } from '../utils/format';
describe('formatDate empty input', () => { it('uses the em dash placeholder for empty values', () => { expect(formatDate('')).toBe('—'); expect(formatDate(null)).toBe('—'); }); });
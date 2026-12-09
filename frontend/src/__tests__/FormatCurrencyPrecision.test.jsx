import { describe, expect, it } from 'vitest';
import { formatCurrency } from '../utils/format';
describe('formatCurrency precision', () => { it('rounds values to two fractional digits', () => { expect(formatCurrency(1234.5)).toBe('₹1,234.50'); expect(formatCurrency(1234.567,'USD')).toBe('USD 1,234.57'); }); });
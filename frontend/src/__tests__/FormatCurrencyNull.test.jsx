import { describe, expect, it } from 'vitest';
import { formatCurrency } from '../utils/format';
describe('formatCurrency null values', () => { it('treats null and undefined as zero', () => { expect(formatCurrency(null)).toBe('₹0.00'); expect(formatCurrency(undefined)).toBe('₹0.00'); }); });
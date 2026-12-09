import { describe, expect, it } from 'vitest';
import { extractErrorMessage } from '../utils/format';
describe('extractErrorMessage plain text', () => { it('trims plain text API response bodies', () => { expect(extractErrorMessage({response:{data:'  Service unavailable  '}})).toBe('Service unavailable'); }); });
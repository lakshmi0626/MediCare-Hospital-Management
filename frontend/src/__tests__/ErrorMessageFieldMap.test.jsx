import { describe, expect, it } from 'vitest';
import { extractErrorMessage } from '../utils/format';
describe('extractErrorMessage field map', () => { it('formats object validation errors with their field names', () => { expect(extractErrorMessage({response:{data:{errors:{email:'invalid',phone:'required'}}}})).toBe('email: invalid | phone: required'); }); });
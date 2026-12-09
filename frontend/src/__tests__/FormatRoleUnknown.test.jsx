import { describe, expect, it } from 'vitest';
import { formatRoleLabel } from '../utils/format';
describe('formatRoleLabel unknown roles', () => { it('converts unknown underscore-separated role codes to readable labels', () => { expect(formatRoleLabel('WARD_COORDINATOR')).toBe('WARD COORDINATOR'); }); });
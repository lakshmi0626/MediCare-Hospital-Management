import { describe, expect, it } from 'vitest';
import { sanitizeDownloadFilename } from '../services/api';

describe('sanitizeDownloadFilename RFC 5987 handling', () => {
  it('decodes UTF-8 filename* values before applying the safe basename', () => {
    expect(sanitizeDownloadFilename(
      "attachment; filename*=UTF-8''patient%20report%20%E2%9C%93.pdf",
      'download.pdf'
    )).toBe('patient report ✓.pdf');
  });

  it('prefers filename* over the legacy filename parameter', () => {
    expect(sanitizeDownloadFilename(
      "attachment; filename=\"fallback.txt\"; filename*=UTF-8''final%20report.pdf",
      'download.pdf'
    )).toBe('final report.pdf');
  });

  it('falls back when an extended filename contains invalid percent encoding', () => {
    expect(sanitizeDownloadFilename(
      "attachment; filename*=UTF-8''bad%ZZname.pdf",
      'safe-fallback.pdf'
    )).toBe('safe-fallback.pdf');
  });

  it('removes path components and control characters from legacy filenames', () => {
    expect(sanitizeDownloadFilename(
      'attachment; filename="../../reports/summary\u0000.pdf"',
      'download.pdf'
    )).toBe('summary.pdf');
  });
});

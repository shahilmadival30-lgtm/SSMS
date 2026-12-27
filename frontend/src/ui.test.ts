import { describe, it, expect } from 'vitest';
import { statusBadgeVariant } from './components/ui';

describe('UI status badge mapping', () => {
  it('maps positive statuses to success', () => {
    expect(statusBadgeVariant('ACTIVE')).toBe('success');
    expect(statusBadgeVariant('PAID')).toBe('success');
    expect(statusBadgeVariant('PASS')).toBe('success');
    expect(statusBadgeVariant('PUBLISHED')).toBe('success');
  });

  it('maps warning statuses to warning', () => {
    expect(statusBadgeVariant('PENDING')).toBe('warning');
    expect(statusBadgeVariant('PARTIAL')).toBe('warning');
    expect(statusBadgeVariant('LATE')).toBe('warning');
  });

  it('maps negative statuses to danger', () => {
    expect(statusBadgeVariant('ABSENT')).toBe('danger');
    expect(statusBadgeVariant('FAIL')).toBe('danger');
    expect(statusBadgeVariant('SUSPENDED')).toBe('danger');
  });
});

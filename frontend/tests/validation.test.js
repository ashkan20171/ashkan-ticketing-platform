import test from 'node:test';
import assert from 'node:assert/strict';
import { validateTicketInput } from '../src/utils/validation.js';

test('accepts a valid ticket payload', () => {
  assert.deepEqual(validateTicketInput({ title: 'مشکل ورود', description: 'هنگام ورود به سامانه خطا دریافت می‌کنم.' }), {});
});

test('rejects short title and description', () => {
  const errors = validateTicketInput({ title: 'خطا', description: 'مشکل دارم' });
  assert.ok(errors.title);
  assert.ok(errors.description);
});

test('trims whitespace before validating', () => {
  const errors = validateTicketInput({ title: '     ', description: '               ' });
  assert.ok(errors.title);
  assert.ok(errors.description);
});

test('enforces maximum lengths', () => {
  const errors = validateTicketInput({ title: 'x'.repeat(101), description: 'x'.repeat(2001) });
  assert.match(errors.title, /۱۰۰/);
  assert.match(errors.description, /۲۰۰۰/);
});

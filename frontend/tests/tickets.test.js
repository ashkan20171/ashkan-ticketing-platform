import test from 'node:test';
import assert from 'node:assert/strict';
import { normalizeTicket, normalizeTickets, createTicketId } from '../src/utils/tickets.js';

test('migrates legacy owner into requester and assignee without losing ticket data', () => {
  const [ticket] = normalizeTickets([{ id: 'TKT-2026-001', title: 'نمونه', owner: 'علی رضایی', status: 'جدید' }]);
  assert.equal(ticket.requester, 'کاربر نمونه');
  assert.equal(ticket.assignee, 'علی رضایی');
  assert.equal(ticket.title, 'نمونه');
  assert.equal('owner' in ticket, false);
});
test('keeps customer-created tickets visible after assignment', () => {
  const ticket = normalizeTicket({ id: 'TKT-2026-002', owner: 'من', assignee: 'سارا محمدی' });
  assert.equal(ticket.requester, 'من');
  assert.equal(ticket.assignee, 'سارا محمدی');
});
test('does not assign legacy unassigned tickets', () => {
  const ticket = normalizeTicket({ id: 'TKT-2026-003', owner: '—' });
  assert.equal(ticket.assignee, null);
});
test('generates the next ID from the maximum existing sequence, not array length', () => {
  assert.equal(createTicketId([{ id: 'TKT-2026-009' }, { id: 'TKT-2026-002' }], 2026), 'TKT-2026-010');
});
test('supports an empty ticket collection', () => {
  assert.equal(createTicketId([], 2026), 'TKT-2026-001');
});

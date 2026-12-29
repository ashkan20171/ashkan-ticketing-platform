const LEGACY_UNASSIGNED = ['—', 'بدون مسئول', '', null, undefined];

export function normalizeTicket(ticket) {
  const legacyOwner = ticket.owner;
  const requester = ticket.requester || (legacyOwner === 'من' ? 'من' : 'کاربر نمونه');
  const assignee = Object.hasOwn(ticket, 'assignee')
    ? (LEGACY_UNASSIGNED.includes(ticket.assignee) ? null : ticket.assignee)
    : (LEGACY_UNASSIGNED.includes(legacyOwner) || legacyOwner === 'من' ? null : legacyOwner);
  const normalized = { ...ticket, requester, assignee };
  delete normalized.owner;
  return normalized;
}

export function normalizeTickets(tickets) {
  return tickets.map(normalizeTicket);
}

export function createTicketId(tickets, year = new Date().getFullYear()) {
  const prefix = `TKT-${year}-`;
  const maxSequence = tickets.reduce((max, ticket) => {
    const match = String(ticket.id || '').match(/^TKT-\d{4}-(\d+)$/);
    return match ? Math.max(max, Number(match[1])) : max;
  }, 0);
  return `${prefix}${String(maxSequence + 1).padStart(3, '0')}`;
}

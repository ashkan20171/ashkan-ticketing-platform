export const ROLE_LABELS = Object.freeze({ ADMIN: 'مدیر کل', AGENT: 'کارشناس', CUSTOMER: 'مشتری' });
export const canManageUsers = user => user?.role === 'ADMIN';
export const canWorkTickets = user => user?.role === 'ADMIN' || user?.role === 'AGENT';
export const visibleNavigation = (items,user) => items.filter(item => item.id !== 'users' || canManageUsers(user));

import { useEffect, useMemo, useState } from 'react';
import { Client } from '@stomp/stompjs';
import { validateTicketInput } from './utils/validation.js';
import { normalizeTickets } from './utils/tickets.js';
import { api, tokenStore } from './api/client.js';
import { fromApiTicket, toApiTicketInput, toApiStatus, toApiPriority } from './api/mappers.js';
import {
  Activity, Bell, ChartNoAxesCombined, Check, CheckCheck, ChevronDown, CircleHelp, Monitor, Smartphone,
  Clock3, FileText, Filter, Headphones, LayoutDashboard, ListChecks, LogOut,
  Menu, MessageSquare, MoreHorizontal, Plus, Search, Settings, ShieldCheck,
  Ticket, User, Users, X, Zap, ArrowUpLeft, Paperclip, Send, CalendarDays,
  CircleUserRound, SlidersHorizontal, Tag, Inbox, CircleCheck, AlertCircle,
  BookOpen, BellRing, Timer, Download, ChevronLeft, Sun, Moon, ShieldAlert, Home, RefreshCw
} from 'lucide-react';

const initialTickets = [
  { id: 'TKT-2026-001', title: 'عدم دسترسی به سامانه حضور و غیاب', category: 'فنی', status: 'در حال بررسی', priority: 'بالا', owner: 'علی رضایی', date: '۱۴۰۵/۱۰/۰۳', updated: '۱۰ دقیقه پیش', description: 'هنگام ورود به سامانه حضور و غیاب با پیام خطای دسترسی مواجه می‌شوم. لطفاً بررسی شود.', messages: 3 },
  { id: 'TKT-2026-002', title: 'درخواست ایجاد دسترسی برای کاربر جدید', category: 'اداری', status: 'جدید', priority: 'متوسط', owner: 'سارا محمدی', date: '۱۴۰۵/۱۰/۰۳', updated: '۲۵ دقیقه پیش', description: 'برای همکار جدید واحد مالی نیاز به ایجاد حساب کاربری و دسترسی‌های پایه داریم.', messages: 1 },
  { id: 'TKT-2026-003', title: 'کندی شبکه در طبقه سوم', category: 'فنی', status: 'در انتظار پاسخ', priority: 'بالا', owner: '—', date: '۱۴۰۵/۱۰/۰۲', updated: '۱ ساعت پیش', description: 'اتصال شبکه در چند ساعت اخیر با افت سرعت همراه است.', messages: 5 },
  { id: 'TKT-2026-004', title: 'درخواست مرخصی ساعتی', category: 'منابع انسانی', status: 'حل شده', priority: 'پایین', owner: 'مریم احمدی', date: '۱۴۰۵/۱۰/۰۲', updated: '۳ ساعت پیش', description: 'ثبت درخواست مرخصی ساعتی برای روز آینده.', messages: 2 },
  { id: 'TKT-2026-005', title: 'مشکل چاپگر واحد پشتیبانی', category: 'پشتیبانی', status: 'در حال بررسی', priority: 'متوسط', owner: 'محمد کریمی', date: '۱۴۰۵/۱۰/۰۱', updated: 'دیروز', description: 'چاپگر شبکه‌ای کاغذ را به‌درستی تغذیه نمی‌کند.', messages: 4 },
];

const navItems = [
  { id: 'dashboard', label: 'داشبورد', icon: LayoutDashboard },
  { id: 'my', label: 'تیکت‌های من', icon: Ticket },
  { id: 'all', label: 'تمام تیکت‌ها', icon: ListChecks },
  { id: 'assigned', label: 'ارجاع‌شده به من', icon: Users },
  { id: 'reports', label: 'گزارش‌ها', icon: ChartNoAxesCombined },
  { id: 'users', label: 'مدیریت کاربران', icon: CircleUserRound },
  { id: 'settings', label: 'تنظیمات سامانه', icon: Settings },
  { id: 'profile', label: 'پروفایل من', icon: User },
  { id: 'security', label: 'امنیت حساب', icon: ShieldCheck },
  { id: 'security-admin', label: 'پایش امنیتی', icon: ShieldAlert },
  { id: 'knowledge', label: 'مرکز راهنما', icon: BookOpen },
  { id: 'notifications', label: 'اعلان‌ها', icon: BellRing },
  { id: 'sla', label: 'پایش SLA', icon: Timer },
  { id: 'workflow', label: 'گردش کار هوشمند', icon: Zap },
  { id: 'agent', label: 'میز کارشناس', icon: Headphones },
  { id: 'portal', label: 'پرتال مشتری', icon: CircleUserRound },
];

const statusClass = (s) => ({
  'جدید': 'new', 'باز': 'progress', 'در حال بررسی': 'progress', 'در انتظار پاسخ': 'waiting', 'حل شده': 'resolved', 'بسته شده': 'closed'
}[s] || 'new');


function exportTickets(rows) {
  const headers=['شناسه','عنوان','دسته‌بندی','وضعیت','اولویت','مسئول','تاریخ'];
  const values=rows.map(t=>[t.id,t.title,t.category,t.status,t.priority,t.assignee || 'بدون مسئول',t.date]);
  const csv='\uFEFF'+[headers,...values].map(row=>row.map(v=>`"${String(v??'').replaceAll('"','""')}"`).join(',')).join('\n');
  const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8;'}));
  const link=document.createElement('a'); link.href=url; link.download='ashkan-tickets.csv'; link.click(); URL.revokeObjectURL(url);
}

function App() {
  const [tickets, setTickets] = useState([]);
  const [currentUser, setCurrentUser] = useState(null);
  const [authChecking, setAuthChecking] = useState(true);
  const [agents, setAgents] = useState([]);
  const [dashboardData, setDashboardData] = useState(null);
  const [notifications, setNotifications] = useState([]);
  const [unreadNotifications, setUnreadNotifications] = useState(0);
  const [liveConnection, setLiveConnection] = useState('connecting');
  const [loadingTickets, setLoadingTickets] = useState(false);
  const [apiError, setApiError] = useState('');
  const [page, setPage] = useState('dashboard');
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('همه وضعیت‌ها');
  const [categoryFilter, setCategoryFilter] = useState('همه دسته‌ها');
  const [showCreate, setShowCreate] = useState(false);
  const [selected, setSelected] = useState(null);
  const [mobileNav, setMobileNav] = useState(false);
  const [toast, setToast] = useState('');
  const [profileMenu, setProfileMenu] = useState(false);
  const [priorityFilter, setPriorityFilter] = useState('همه اولویت‌ها');
  const [sortOrder, setSortOrder] = useState('newest');
  const [selectedIds, setSelectedIds] = useState([]);
  const [theme, setTheme] = useState(() => localStorage.getItem('ashkan-theme') || 'light');

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    localStorage.setItem('ashkan-theme', theme);
  }, [theme]);

  useEffect(() => {
    const handleShortcuts = (event) => {
      const target = event.target;
      const isTyping = target instanceof HTMLElement && (target.isContentEditable || ['INPUT','TEXTAREA','SELECT'].includes(target.tagName));
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') { event.preventDefault(); document.querySelector('.searchbox input')?.focus(); }
      if (event.key === 'Escape') { setSelected(null); setShowCreate(false); setMobileNav(false); setProfileMenu(false); }
      if (!isTyping && event.key.toLowerCase() === 'n') { event.preventDefault(); setShowCreate(true); }
    };
    window.addEventListener('keydown', handleShortcuts);
    return () => window.removeEventListener('keydown', handleShortcuts);
  }, []);

  const loadTickets = async () => {
    setLoadingTickets(true); setApiError('');
    try {
      const result = await api.tickets({page:0,size:100,sort:'createdAt,desc'});
      setTickets((result || []).map(fromApiTicket));
    } catch (error) { setApiError(error.message); }
    finally { setLoadingTickets(false); }
  };
  useEffect(() => {
    let active = true;
    const onUnauthorized = () => { tokenStore.clear(); setCurrentUser(null); setTickets([]); };
    window.addEventListener('ashkan:unauthorized', onUnauthorized);
    (async () => {
      try {
        if (!tokenStore.getAccess()) await api.bootstrapAuth();
        if (tokenStore.getAccess()) {
          const user = await api.me();
          if (!active) return;
          setCurrentUser(user);
          await loadTickets();
          api.users().then(setAgents).catch(() => {});
          const now = new Date(); const from = new Date(now); from.setDate(now.getDate() - 30);
          api.dashboard(from.toISOString(), now.toISOString()).then(setDashboardData).catch(() => {});
        }
      } catch {
        tokenStore.clear();
        if (active) setCurrentUser(null);
      } finally {
        if (active) setAuthChecking(false);
      }
    })();
    return () => { active = false; window.removeEventListener('ashkan:unauthorized', onUnauthorized); };
  }, []);

  const loadNotifications = async () => {
    try {
      const [pageResult, countResult] = await Promise.all([api.notifications({page:0,size:30}), api.unreadCount()]);
      setNotifications(pageResult?.content || []);
      setUnreadNotifications(countResult?.count || 0);
    } catch { /* Notification panel remains usable when the API is temporarily unavailable. */ }
  };

  useEffect(() => {
    if (!currentUser || !tokenStore.getAccess()) return;
    let active = true;
    loadNotifications();
    const client = new Client({
      brokerURL: `${(import.meta.env.VITE_WS_BASE_URL || (window.location.protocol === 'https:' ? 'wss://' : 'ws://') + window.location.host).replace(/\/$/, '')}/ws`,
      connectHeaders: { Authorization: `Bearer ${tokenStore.getAccess()}` },
      reconnectDelay: 5000,
      heartbeatIncoming: 10000, heartbeatOutgoing: 10000,
      onConnect: () => { if (active) setLiveConnection('connected'); client.subscribe('/user/queue/notifications', frame => {
        try { const incoming = JSON.parse(frame.body); setNotifications(rows => [incoming, ...rows.filter(row => row.id !== incoming.id)].slice(0,30)); setUnreadNotifications(count => count + 1); } catch { /* Ignore malformed event payloads. */ }
      }); },
      onWebSocketClose: () => { if (active) setLiveConnection('disconnected'); },
      onStompError: () => { if (active) setLiveConnection('disconnected'); }
    });
    client.activate();
    return () => { active = false; client.deactivate(); };
  }, [currentUser?.id]);
  const persist = (next) => setTickets(next);
  const notify = (message) => { setToast(message); window.setTimeout(() => setToast(''), 2600); };

  const filtered = useMemo(() => tickets.filter(t => {
    const matchesQuery = `${t.id} ${t.title} ${t.assignee || ''} ${t.requester || ''} ${t.category}`.toLowerCase().includes(query.toLowerCase());
    const matchesStatus = statusFilter === 'همه وضعیت‌ها' || t.status === statusFilter;
    const matchesCategory = categoryFilter === 'همه دسته‌ها' || t.category === categoryFilter;
    const matchesPriority = priorityFilter === 'همه اولویت‌ها' || t.priority === priorityFilter;
    const matchesPage = page === 'my' || page === 'portal' ? t.requester === currentUser?.fullName : page === 'assigned' ? t.assignee === currentUser?.fullName : true;
    return matchesQuery && matchesStatus && matchesCategory && matchesPriority && matchesPage;
  }).sort((a,b) => sortOrder === 'priority'
    ? ({'بالا':0,'متوسط':1,'پایین':2}[a.priority] - {'بالا':0,'متوسط':1,'پایین':2}[b.priority])
    : sortOrder === 'oldest' ? a.id.localeCompare(b.id) : b.id.localeCompare(a.id)), [tickets, query, statusFilter, categoryFilter, priorityFilter, sortOrder, page, currentUser]);

  const stats = [
    { label: 'کل تیکت‌ها', value: tickets.length, icon: Ticket, tone: 'blue', note: 'تمام درخواست‌های ثبت‌شده' },
    { label: 'تیکت‌های باز', value: tickets.filter(t => !['حل شده', 'بسته شده'].includes(t.status)).length, icon: Clock3, tone: 'amber', note: 'نیازمند پیگیری' },
    { label: 'تیکت‌های حل‌شده', value: tickets.filter(t => t.status === 'حل شده').length, icon: CircleCheck, tone: 'green', note: 'با موفقیت تکمیل‌شده' },
    { label: 'نرخ حل درخواست', value: `${Math.round(tickets.filter(t => t.status === 'حل شده').length / Math.max(tickets.length, 1) * 100)}٪`, icon: Activity, tone: 'violet', note: 'نسبت تیکت‌های حل‌شده' },
  ];

  const toggleTicketSelection = (id) => setSelectedIds(current => current.includes(id) ? current.filter(x=>x!==id) : [...current,id]);
  const selectAllVisible = () => setSelectedIds(current => filtered.every(t=>current.includes(t.id)) ? current.filter(id=>!filtered.some(t=>t.id===id)) : [...new Set([...current,...filtered.map(t=>t.id)])]);
  const bulkUpdateStatus = async (status) => {
    if (!selectedIds.length) return;
    try { await Promise.all(selectedIds.map(id=>api.updateTicket(id,{status:toApiStatus(status)}))); await loadTickets(); setSelectedIds([]); notify(`${selectedIds.length} تیکت به‌روزرسانی شد.`); }
    catch(error){notify(error.message);}
  };

  const createTicket = async (data) => {
    try {
      const created=await api.createTicket(toApiTicketInput(data));
      for (const file of (data.files || [])) await api.upload(created.id,file);
      await loadTickets(); setShowCreate(false); setPage('all'); notify('تیکت با موفقیت در سرور ثبت شد.');
    } catch(error){notify(error.message);}
  };

  const addReply = async (id, body) => {
    try { await api.addMessage(id,body); const messages=await api.messages(id); setTickets(rows=>rows.map(t=>t.id===id?{...t,messages:messages.length,conversation:messages.map(m=>({author:m.sender.fullName,body:m.body,time:new Intl.DateTimeFormat('fa-IR',{dateStyle:'short',timeStyle:'short'}).format(new Date(m.createdAt))}))}:t)); notify('پاسخ در سرور ثبت شد.'); }
    catch(error){notify(error.message);}
  };

  const updateStatus = async (id, status) => {
    try { const updated=await api.updateTicket(id,{status:toApiStatus(status)}); setTickets(rows=>rows.map(t=>t.id===id?fromApiTicket(updated):t)); setSelected(fromApiTicket(updated)); notify('وضعیت تیکت به‌روزرسانی شد.'); }
    catch(error){notify(error.message);}
  };

  const pageTitle = navItems.find(n => n.id === page)?.label || (page === 'reports' ? 'گزارش‌ها' : 'داشبورد');

  if (authChecking) return <div className="login-page"><div className="login-card">در حال بررسی نشست کاربری…</div></div>;
  if (!currentUser) return <Login onLogin={(tokens) => { tokenStore.save(tokens); window.location.reload(); }} />;

  return (
    <div className="app-shell">
      {apiError && <div className="api-alert" role="alert">ارتباط با سرور برقرار نشد: {apiError} <button onClick={loadTickets}>تلاش مجدد</button></div>}
      {loadingTickets && <div className="api-loading">در حال دریافت اطلاعات از سرور…</div>}
      <a className="skip-link" href="#main-content">رفتن به محتوای اصلی</a>
      {mobileNav && <button className="scrim" onClick={() => setMobileNav(false)} aria-label="بستن منو" />}
      <aside className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
        <div className="brand">
          <div className="brand-mark"><Headphones size={23} /></div>
          <div><strong>Ashkan</strong><span>Ticketing</span></div>
          <button className="mobile-close icon-btn" onClick={() => setMobileNav(false)}><X size={18}/></button>
        </div>
        <div className="workspace">
          <div className="workspace-avatar">AS</div>
          <div className="workspace-copy"><strong>سازمان اشکان</strong><span>فضای کاری اصلی</span></div>
          <ChevronDown size={15} />
        </div>
        <div className="nav-caption">فضای کاری</div>
        <nav className="nav-list">
          {navItems.filter(item => (item.id !== 'users' && item.id !== 'security-admin') || currentUser?.role === 'ADMIN').map(({ id, label, icon: Icon }) => (
            <button key={id} className={`nav-item ${page === id ? 'active' : ''}`} onClick={() => { setPage(id); setMobileNav(false); }}>
              <Icon size={18} strokeWidth={1.8}/><span>{label}</span>
              {id === 'all' && <small>{tickets.length}</small>}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="help-card"><div className="help-icon"><CircleHelp size={18}/></div><strong>به راهنمایی نیاز دارید؟</strong><p>پاسخ پرسش‌های پرتکرار را پیدا کنید.</p><button onClick={() => notify('بخش راهنما به‌زودی فعال می‌شود.')}>مشاهده راهنما <ArrowUpLeft size={14}/></button></div>
          <button className="nav-item logout" onClick={async () => { try { await api.logout(); } finally { window.location.reload(); } }}><LogOut size={18}/><span>خروج از حساب</span></button>
        </div>
      </aside>

      <main className="main-area" id="main-content" tabIndex="-1">
        <header className="topbar">
          <div className="topbar-start">
            <button className="icon-btn menu-trigger" onClick={() => setMobileNav(true)}><Menu size={21}/></button>
            <div className="breadcrumb"><span>فضای کاری</span><b>/</b><strong>{pageTitle}</strong></div>
          </div>
          <div className="topbar-actions">
            <div className="searchbox"><Search size={17}/><input value={query} onChange={e => setQuery(e.target.value)} placeholder="جستجو در تیکت‌ها..." /><kbd>⌘ K</kbd></div>
            <button className="icon-btn theme-toggle" onClick={() => setTheme(current => current === 'light' ? 'dark' : 'light')} aria-label={theme === 'light' ? 'فعال‌سازی تم تاریک' : 'فعال‌سازی تم روشن'} title={theme === 'light' ? 'تم تاریک' : 'تم روشن'}>{theme === 'light' ? <Moon size={18}/> : <Sun size={18}/>}</button>
            <button className="icon-btn notification" onClick={() => { setPage('notifications'); loadNotifications(); }} aria-label={`اعلان‌ها، ${unreadNotifications} خوانده‌نشده`}><Bell size={19}/>{unreadNotifications>0&&<i className="notification-count">{unreadNotifications>99?'99+':unreadNotifications}</i>}</button>
            <div className="profile-wrap">
              <button className="profile-button" onClick={() => setProfileMenu(!profileMenu)}><div className="avatar">A</div><div className="profile-text"><strong>مدیر سیستم</strong><span>مدیر کل</span></div><ChevronDown size={15}/></button>
              {profileMenu && <div className="profile-dropdown"><button onClick={() => { setPage('settings'); setProfileMenu(false); }}>تنظیمات حساب</button><button onClick={async () => { try { await api.logout(); } finally { window.location.reload(); } }}>خروج</button></div>}
            </div>
          </div>
        </header>

        <div className="content">
          <section className="welcome-row">
            <div><div className="eyebrow"><span className="live-dot"/> پنل مدیریت درخواست‌ها</div><h1>{page === 'dashboard' ? 'سلام، مدیر سیستم 👋' : pageTitle}</h1><p>{page === 'dashboard' ? 'نمای کلی عملکرد و آخرین فعالیت‌های سامانه را اینجا دنبال کنید.' : 'درخواست‌ها را مدیریت، پیگیری و اولویت‌بندی کنید.'}</p></div>
            <button className="primary-btn" onClick={() => setShowCreate(true)}><Plus size={18}/> ایجاد تیکت جدید</button>
          </section>

          {page === 'dashboard' ? <>
            <section className="stats-grid">
              {stats.map(({label, value, icon: Icon, tone, note}) => <article className="stat-card" key={label}><div className={`stat-icon ${tone}`}><Icon size={21}/></div><div className="stat-info"><span>{label}</span><strong>{value}</strong><small>{note}</small></div><div className="stat-trend"><Activity size={15}/></div></article>)}
            </section>
            <section className="dashboard-grid">
              <div className="panel recent-panel">
                <div className="panel-heading"><div><h2>آخرین تیکت‌ها</h2><p>آخرین درخواست‌های ثبت‌شده در سامانه</p></div><button className="text-btn" onClick={() => setPage('all')}>مشاهده همه <ArrowUpLeft size={15}/></button></div>
                <TicketTable tickets={tickets.slice(0, 5)} onSelect={setSelected}/>
              </div>
              <div className="right-column">
                <div className="panel quick-panel"><div className="panel-heading"><div><h2>دسترسی سریع</h2><p>میانبرهای پرکاربرد</p></div><Zap size={18} className="heading-icon"/></div>
                  <button className="quick-action" onClick={() => setShowCreate(true)}><span className="quick-icon purple"><Plus size={17}/></span><span><b>ثبت تیکت جدید</b><small>درخواست تازه ایجاد کنید</small></span><ArrowUpLeft size={16}/></button>
                  <button className="quick-action" onClick={() => setPage('my')}><span className="quick-icon blue"><Ticket size={17}/></span><span><b>تیکت‌های من</b><small>پیگیری درخواست‌های شخصی</small></span><ArrowUpLeft size={16}/></button>
                  <button className="quick-action" onClick={() => setPage('all')}><span className="quick-icon green"><ListChecks size={17}/></span><span><b>همه تیکت‌ها</b><small>مدیریت و بررسی درخواست‌ها</small></span><ArrowUpLeft size={16}/></button>
                </div>
                <div className="panel category-panel"><div className="panel-heading"><div><h2>توزیع درخواست‌ها</h2><p>بر اساس دسته‌بندی</p></div><SlidersHorizontal size={17} className="heading-icon"/></div>
                  {['فنی', 'اداری', 'منابع انسانی', 'پشتیبانی'].map((cat, i) => { const count = tickets.filter(t => t.category === cat).length; const colors = ['#e66c78','#39a982','#e8ad42','#5b8ee8']; return <div className="category-row" key={cat}><span className="category-name"><i style={{background:colors[i]}}/>{cat}</span><div className="category-bar"><i style={{width:`${Math.max(count / Math.max(tickets.length, 1) * 100, 4)}%`,background:colors[i]}}/></div><b>{count}</b></div>; })}
                </div>
              </div>
            </section>
          </> : page === 'reports' ? <Reports tickets={tickets} dashboard={dashboardData} currentUser={currentUser}/> : page === 'users' ? <UserManagement notify={notify}/> : page === 'settings' ? <SettingsPanel notify={notify} onNavigate={setPage}/> : page === '403' ? <SystemErrorPage code="403" onHome={()=>setPage('dashboard')}/> : page === '404' ? <SystemErrorPage code="404" onHome={()=>setPage('dashboard')}/> : page === 'profile' ? <ProfilePanel notify={notify}/> : page === 'security' ? <AccountSecurityPanel notify={notify}/> : page === 'security-admin' ? (currentUser?.role === 'ADMIN' ? <AdminSecurityDashboard notify={notify}/> : <SystemErrorPage code="403" onHome={()=>setPage('dashboard')}/>) : page === 'knowledge' ? <KnowledgeBase/> : page === 'notifications' ? <Notifications items={notifications} unread={unreadNotifications} onRefresh={loadNotifications} onRead={async (id)=>{await api.markNotificationRead(id); setNotifications(rows=>rows.map(n=>n.id===id?{...n,read:true}:n)); setUnreadNotifications(count=>Math.max(0,count-1));}} onReadAll={async()=>{await api.markAllNotificationsRead(); setNotifications(rows=>rows.map(n=>({...n,read:true}))); setUnreadNotifications(0);}} onOpenTicket={(ticketId)=>{const ticket=tickets.find(t=>t.id===ticketId); if(ticket)setSelected(ticket);}} /> : page === 'sla' ? <SlaMonitor tickets={tickets} onOpen={setSelected}/> : page === 'workflow' ? (currentUser?.role === 'ADMIN' ? <WorkflowManager notify={notify}/> : <SystemErrorPage code="403" onHome={()=>setPage('dashboard')}/>) : page === 'agent' ? <AgentWorkspace tickets={tickets} onOpen={setSelected} onStatus={updateStatus}/> : page === 'portal' ? <CustomerPortal tickets={tickets.filter(t=>t.requester===currentUser?.fullName)} onCreate={()=>setShowCreate(true)} onOpen={setSelected}/> : <>
            <section className="list-toolbar panel">
              <div className="filter-title"><Filter size={17}/><strong>فیلتر درخواست‌ها</strong></div>
              <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}><option>همه وضعیت‌ها</option>{['جدید','در حال بررسی','در انتظار پاسخ','حل شده','بسته شده'].map(s=><option key={s}>{s}</option>)}</select>
              <select value={categoryFilter} onChange={e => setCategoryFilter(e.target.value)}><option>همه دسته‌ها</option>{['فنی','مالی','حساب کاربری','عمومی'].map(s=><option key={s}>{s}</option>)}</select>
              <select value={priorityFilter} onChange={e => setPriorityFilter(e.target.value)}><option>همه اولویت‌ها</option>{['فوری','بالا','متوسط','پایین'].map(s=><option key={s}>{s}</option>)}</select>
              <select value={sortOrder} onChange={e=>setSortOrder(e.target.value)}><option value="newest">جدیدترین</option><option value="oldest">قدیمی‌ترین</option><option value="priority">اولویت بالاتر</option></select>
              <span className="result-count">{filtered.length} درخواست</span><button className="outline-btn" onClick={() => exportTickets(filtered)}><Download size={14}/> خروجی CSV</button>
            </section>
            <section className="panel full-list"><div className="panel-heading"><div><h2>{pageTitle}</h2><p>فهرست درخواست‌ها و آخرین وضعیت آن‌ها</p></div><button className="outline-btn" onClick={() => {setStatusFilter('همه وضعیت‌ها');setCategoryFilter('همه دسته‌ها');setPriorityFilter('همه اولویت‌ها');setSortOrder('newest');setQuery('');setSelectedIds([]);}}>پاک‌سازی فیلترها <X size={14}/></button></div>{selectedIds.length>0&&<div className="bulk-toolbar"><span>{selectedIds.length} تیکت انتخاب شده</span><select defaultValue="" onChange={e=>e.target.value&&bulkUpdateStatus(e.target.value)}><option value="" disabled>تغییر وضعیت گروهی...</option>{['جدید','در حال بررسی','در انتظار پاسخ','حل شده','بسته شده'].map(v=><option key={v}>{v}</option>)}</select><button className="text-btn" onClick={()=>setSelectedIds([])}>لغو انتخاب</button></div>}<TicketTable tickets={filtered} onSelect={setSelected} selectable selectedIds={selectedIds} onToggleSelect={toggleTicketSelection} onSelectAll={selectAllVisible} allSelected={filtered.length>0&&filtered.every(t=>selectedIds.includes(t.id))}/>{filtered.length === 0 && <div className="empty-state"><Inbox size={30}/><strong>درخواستی پیدا نشد</strong><span>فیلترها را تغییر دهید یا یک تیکت جدید بسازید.</span></div>}</section>
          </>}
          <footer className="footer"><span>© ۱۴۰۵ Ashkan Ticketing</span><span><ShieldCheck size={14}/> سامانه امن مدیریت درخواست‌ها</span><span>نسخه ۱.۰.۰</span></footer>
        </div>
      </main>

      {showCreate && <CreateModal onClose={() => setShowCreate(false)} onCreate={createTicket}/>}
      {selected && <TicketDrawer agents={agents} currentUser={currentUser} ticket={tickets.find(t => t.id === selected.id) || selected} onClose={() => setSelected(null)} onStatus={updateStatus} onReply={addReply} onAssign={async(id,assignee)=>{const target=agents.find(u=>u.displayName===assignee);if(!target){notify('کارشناس انتخاب‌شده پیدا نشد.');return;}try{const updated=await api.assignTicket(id,target.id);setTickets(rows=>rows.map(t=>t.id===id?fromApiTicket(updated):t));setSelected(fromApiTicket(updated));notify('مسئول تیکت تغییر کرد.');}catch(error){notify(error.message);}}}/>}
      {toast && <div className="toast"><CheckCheck size={17}/>{toast}</div>}
    </div>
  );
}

function Login({ onLogin }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [show, setShow] = useState(false);
  const [error, setError] = useState('');
  const [mode, setMode] = useState(() => new URLSearchParams(window.location.search).has('token') ? 'reset' : 'login');
  const [email, setEmail] = useState('');
  const [resetToken] = useState(() => new URLSearchParams(window.location.search).get('token') || '');
  const submit = async (event) => {
    event.preventDefault(); setError('');
    try {
      if (mode === 'login') onLogin(await api.login(username.trim(), password));
      else if (mode === 'register') {
        if (username.trim().length < 2 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email) || password.length < 8) throw new Error('نام کامل، ایمیل معتبر و رمز عبور حداقل ۸ نویسه‌ای وارد کنید.');
        onLogin(await api.register(username.trim(), email.trim(), password));
      } else if (mode === 'forgot') {
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) throw new Error('ایمیل معتبر وارد کنید.');
        await api.forgotPassword(email.trim());
        setError('اگر حسابی با این ایمیل وجود داشته باشد، لینک بازیابی ارسال می‌شود.');
      } else if (mode === 'reset') {
        if (password.length < 10) throw new Error('رمز عبور جدید باید حداقل ۱۰ نویسه باشد.');
        await api.resetPassword(resetToken, password);
        setError('رمز عبور با موفقیت تغییر کرد. اکنون وارد شوید.');
        setMode('login');
        window.history.replaceState({}, '', window.location.pathname);
      }
    } catch (error) { setError(error.message); }
  };
  return <div className="login-page"><div className="login-glow one"/><div className="login-glow two"/><form className="login-card" noValidate onSubmit={submit}>
    <div className="login-brand"><div className="brand-mark"><Headphones size={24}/></div><div><strong>Ashkan Ticketing</strong><span>سامانه هوشمند مدیریت تیکت</span></div></div>
    <div className="login-welcome"><h1>{mode==='login'?'خوش آمدید 👋':mode==='register'?'ایجاد حساب کاربری':mode==='reset'?'تنظیم رمز عبور جدید':'بازیابی رمز عبور'}</h1><p>{mode==='login'?'برای ورود به پنل مدیریت، اطلاعات خود را وارد کنید.':mode==='register'?'اطلاعات اولیه حساب خود را وارد کنید.':mode==='reset'?'رمز عبور جدید و امنی انتخاب کنید.':'ایمیل حساب خود را وارد کنید.'}</p></div>
    <label>{mode==='forgot'?'ایمیل حساب':mode==='register'?'نام کامل':mode==='reset'?'توکن بازیابی':'ایمیل'}<input autoComplete="username" required type={mode==='forgot'||mode==='login'?'email':'text'} value={mode==='forgot'?email:mode==='reset'?resetToken:username} aria-invalid={Boolean(error)} onChange={e=>{if(mode==='forgot')setEmail(e.target.value);else if(mode!=='reset')setUsername(e.target.value);setError('');}} placeholder={mode==='forgot'||mode==='login'?'name@example.com':mode==='reset'?'توکن از لینک ایمیل دریافت می‌شود':'نام و نام خانوادگی'}/></label>
    {mode!=='forgot'&&<label>{mode==='reset'?'رمز عبور جدید':'رمز عبور'}<div className="password-field"><input autoComplete="current-password" required type={show?'text':'password'} value={password} aria-invalid={Boolean(error)} onChange={e=>{setPassword(e.target.value);setError('');}} placeholder="رمز عبور"/><button type="button" onClick={()=>setShow(!show)} aria-label={show?'پنهان کردن رمز عبور':'نمایش رمز عبور'}>{show?'پنهان':'نمایش'}</button></div></label>}
    {error&&<div className="login-error" role="alert">{error}</div>}
    {mode==='login'&&<div className="login-hint"><AlertCircle size={15}/> ورود با ایمیل و گذرواژه ثبت‌شده در بک‌اند انجام می‌شود.</div>}
    <button className="primary-btn login-submit" type="submit">{mode==='login'?'ورود به سامانه':mode==='register'?'ثبت‌نام':'ارسال'} <ArrowUpLeft size={17}/></button>
    <div className="auth-links"> {mode==='login'?<><button type="button" onClick={()=>{setMode('forgot');setError('');}}>فراموشی رمز عبور</button><button type="button" onClick={()=>{setMode('register');setError('');}}>ایجاد حساب کاربری</button></>:<button type="button" onClick={()=>{setMode('login');setError('');}}>بازگشت به ورود</button>}</div>
    <div className="login-secure"><ShieldCheck size={15}/> احراز هویت امن با JWT و API سرور</div>
  </form><span className="login-copyright">طراحی و توسعه با Ashkan Ticketing</span></div>;
}

function TicketTable({ tickets, onSelect, selectable=false, selectedIds=[], onToggleSelect=()=>{}, onSelectAll=()=>{}, allSelected=false }) {
  return <div className="table-wrap"><table><thead><tr>{selectable&&<th><input aria-label="انتخاب همه" type="checkbox" checked={allSelected} onChange={onSelectAll}/></th>}<th>شناسه</th><th>عنوان درخواست</th><th>دسته‌بندی</th><th>مسئول</th><th>اولویت</th><th>وضعیت</th><th>آخرین بروزرسانی</th><th/></tr></thead><tbody>{tickets.map(t=><tr key={t.id} onClick={()=>onSelect(t)}>{selectable&&<td onClick={e=>e.stopPropagation()}><input aria-label={`انتخاب ${t.id}`} type="checkbox" checked={selectedIds.includes(t.id)} onChange={()=>onToggleSelect(t.id)}/></td>}<td><button className="ticket-id" onClick={e=>{e.stopPropagation();onSelect(t)}}>{t.id}</button></td><td><div className="ticket-title-cell"><strong>{t.title}</strong><small><MessageSquare size={12}/>{t.messages} پیام</small></div></td><td><span className="category-chip">{t.category}</span></td><td>{t.assignee || 'بدون مسئول'}</td><td><span className={`priority ${(t.priority==='بالا'||t.priority==='فوری')?'high':t.priority==='متوسط'?'medium':'low'}`}><i/>{t.priority}</span></td><td><span className={`status ${statusClass(t.status)}`}><i/>{t.status}</span></td><td className="date-cell">{t.updated}</td><td><button className="more-btn" onClick={e=>{e.stopPropagation();onSelect(t)}}><MoreHorizontal size={18}/></button></td></tr>)}</tbody></table></div>;
}

function CreateModal({ onClose, onCreate }) {
  const [title,setTitle]=useState(''); const [category,setCategory]=useState('فنی'); const [priority,setPriority]=useState('متوسط'); const [description,setDescription]=useState(''); const [errors,setErrors]=useState({}); const [dueDate,setDueDate]=useState(''); const [files,setFiles]=useState([]);
  const submit = (event) => { event.preventDefault(); const nextErrors = validateTicketInput({title,description}); setErrors(nextErrors); if (Object.keys(nextErrors).length) return; onCreate({title:title.trim(),category,priority,description:description.trim(),dueDate,files,updated:'همین الان',messages:0}); };
  return <div className="modal-backdrop" onMouseDown={e=>e.target===e.currentTarget&&onClose()}><form className="modal-card" noValidate onSubmit={submit}>
    <div className="modal-head"><div><span className="modal-icon"><Plus size={18}/></span><div><h2>ایجاد تیکت جدید</h2><p>جزئیات درخواست خود را وارد کنید.</p></div></div><button type="button" className="icon-btn" onClick={onClose}><X size={19}/></button></div>
    <label>عنوان درخواست <input autoFocus required minLength={5} maxLength={100} aria-invalid={Boolean(errors.title)} aria-describedby={errors.title?'ticket-title-error':undefined} value={title} onChange={e=>{setTitle(e.target.value);setErrors(v=>({...v,title:undefined}));}} placeholder="مثلاً مشکل در ورود به سامانه"/>{errors.title&&<small className="field-error" id="ticket-title-error">{errors.title}</small>}<small className="field-hint">حداقل ۵ و حداکثر ۱۰۰ نویسه</small></label>
    <div className="form-two"><label>دسته‌بندی<select value={category} onChange={e=>setCategory(e.target.value)}>{['فنی','مالی','حساب کاربری','عمومی'].map(x=><option key={x}>{x}</option>)}</select></label><label>اولویت<select value={priority} onChange={e=>setPriority(e.target.value)}>{['پایین','متوسط','بالا','فوری'].map(x=><option key={x}>{x}</option>)}</select></label></div>
    <label>شرح درخواست <textarea required minLength={15} maxLength={2000} aria-invalid={Boolean(errors.description)} aria-describedby={errors.description?'ticket-description-error':undefined} rows="5" value={description} onChange={e=>{setDescription(e.target.value);setErrors(v=>({...v,description:undefined}));}} placeholder="لطفاً مشکل یا درخواست خود را با جزئیات شرح دهید..."/>{errors.description&&<small className="field-error" id="ticket-description-error">{errors.description}</small>}<small className="field-hint">حداقل ۱۵ و حداکثر ۲۰۰۰ نویسه</small></label>
    <div className="form-two"><label>مهلت مورد انتظار (اختیاری)<input type="date" value={dueDate} onChange={e=>setDueDate(e.target.value)}/><small className="field-hint">تاریخ در رابط فارسی قابل نمایش است.</small></label><label>پیوست فایل<input type="file" multiple onChange={e=>setFiles(Array.from(e.target.files||[]).slice(0,5))} accept=".pdf,.png,.jpg,.jpeg,.doc,.docx,.xlsx,.txt"/><small className="field-hint">حداکثر ۵ فایل؛ فایل‌ها پس از ثبت تیکت به سرور ارسال می‌شوند.</small></label></div>
    {files.length>0&&<div className="selected-files">{files.map(f=><span key={`${f.name}-${f.size}`}><Paperclip size={12}/>{f.name}</span>)}</div>}
    <div className="attachment-note"><AlertCircle size={15}/> فایل‌ها پس از ثبت تیکت با اعتبارسنجی سمت سرور بارگذاری می‌شوند.</div>
    <div className="modal-actions"><button type="button" className="outline-btn" onClick={onClose}>انصراف</button><button className="primary-btn" type="submit"><Send size={16}/> ثبت درخواست</button></div>
  </form></div>;
}

function TicketDrawer({ ticket, agents=[], currentUser, onClose, onStatus, onReply, onAssign }) {
  const [message,setMessage] = useState('');
  const [conversation,setConversation] = useState(ticket.conversation || []);
  const [attachments,setAttachments] = useState([]);
  useEffect(()=>{ let active=true; Promise.all([api.messages(ticket.id),api.attachments(ticket.id)]).then(([rows,files])=>{if(active){setConversation(rows.map(m=>({author:m.sender.fullName,body:m.body,time:new Intl.DateTimeFormat('fa-IR',{dateStyle:'short',timeStyle:'short'}).format(new Date(m.createdAt))})));setAttachments(files);}}).catch(()=>{}); return ()=>{active=false;}; },[ticket.id]);
  const submit = async e => { e.preventDefault(); if(!message.trim()) return; await onReply(ticket.id, message.trim()); setMessage(''); try { const rows=await api.messages(ticket.id); setConversation(rows.map(m=>({author:m.sender.fullName,body:m.body,time:new Intl.DateTimeFormat('fa-IR',{dateStyle:'short',timeStyle:'short'}).format(new Date(m.createdAt))}))); } catch {} };
  return <div className="drawer-backdrop" onMouseDown={e=>e.target===e.currentTarget&&onClose()}><aside className="ticket-drawer">
    <div className="drawer-head"><div><span className="drawer-kicker">جزئیات درخواست</span><h2>{ticket.id}</h2></div><button className="icon-btn" onClick={onClose}><X size={19}/></button></div>
    <div className="drawer-title"><span className={`status ${statusClass(ticket.status)}`}><i/>{ticket.status}</span><h3>{ticket.title}</h3><p>{ticket.description}</p></div>
    <div className="detail-grid"><div><span>دسته‌بندی</span><b>{ticket.category}</b></div><div><span>اولویت</span><b>{ticket.priority}</b></div><div><span>مسئول رسیدگی</span><b>{ticket.assignee || 'بدون مسئول'}</b></div><div><span>تاریخ ثبت</span><b>{ticket.date}</b></div></div>
    {(currentUser?.role==='ADMIN'||currentUser?.role==='AGENT')&&<><div className="drawer-section"><h4><Users size={16}/> تخصیص کارشناس</h4><select value={ticket.assignee || "بدون مسئول"} onChange={e=>onAssign(ticket.id,e.target.value)}>{(agents||[]).filter(u=>u.role==='AGENT'||u.role==='ADMIN').map(u=><option key={u.id}>{u.displayName}</option>)}</select></div><div className="drawer-section"><h4><Activity size={16}/> تغییر وضعیت</h4><select value={ticket.status} onChange={e=>onStatus(ticket.id,e.target.value)}>{['جدید','باز','در حال بررسی','در انتظار پاسخ','حل شده','بسته شده'].map(v=><option key={v}>{v}</option>)}</select></div></>}
    {attachments.length>0&&<div className="drawer-section"><h4><Paperclip size={16}/> پیوست‌ها</h4><div className="selected-files">{attachments.map(f=><button type="button" key={f.id} onClick={()=>api.downloadAttachment(ticket.id,f.id,f.fileName).catch(()=>{})}><FileText size={12}/>{f.fileName}</button>)}</div></div>}
    <div className="drawer-section timeline"><h4><MessageSquare size={16}/> گفتگو و فعالیت‌ها</h4>
      <div className="timeline-item"><div className="avatar small">A</div><div><b>مدیر سیستم <small>• ثبت درخواست</small></b><p>{ticket.description}</p></div></div>
      {conversation.map((m,i)=><div className="timeline-item" key={i}><div className="avatar small">A</div><div><b>{m.author} <small>• {m.time}</small></b><p>{m.body}</p></div></div>)}
      <form className="reply-box" onSubmit={submit}><div className="reply-mode"><span className="selected">پاسخ عمومی به گفتگو</span></div><textarea rows="3" maxLength={2000} value={message} onChange={e=>setMessage(e.target.value)} placeholder="پاسخ خود را بنویسید..."/><div className="reply-actions"><span>گفتگو در سرور ذخیره می‌شود</span><button className="primary-btn" type="submit" disabled={!message.trim()}><Send size={15}/> ارسال</button></div></form>
    </div>
  </aside></div>;
}

function Reports({ tickets, dashboard, currentUser }) {
  const [range,setRange]=useState('30');
  const [from,setFrom]=useState(()=>{const d=new Date();d.setDate(d.getDate()-29);return d.toISOString().slice(0,10);});
  const [to,setTo]=useState(()=>new Date().toISOString().slice(0,10));
  const [data,setData]=useState(dashboard||null);
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const [statusFilter,setStatusFilter]=useState('');
  const [priorityFilter,setPriorityFilter]=useState('');
  const [assigneeFilter,setAssigneeFilter]=useState('');
  const [exportBusy,setExportBusy]=useState(false);
  const [schedules,setSchedules]=useState([]); const [archives,setArchives]=useState([]); const [scheduleEmail,setScheduleEmail]=useState(''); const [scheduleFrequency,setScheduleFrequency]=useState('WEEKLY'); const [scheduleDays,setScheduleDays]=useState('30'); const [scheduleBusy,setScheduleBusy]=useState(false); const [scheduleError,setScheduleError]=useState(''); const [deliveryAttempts,setDeliveryAttempts]=useState([]); const [deliverySummary,setDeliverySummary]=useState(null);
  const downloadFile=async format=>{setExportBusy(true);setError('');try{const params={from:new Date(`${from}T00:00:00.000Z`).toISOString(),to:new Date(`${to}T23:59:59.999Z`).toISOString(),status:statusFilter,priority:priorityFilter,assigneeId:assigneeFilter};const blob=await api.exportReportFile(format,params);const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=`ashkan-ticketing-report.${format}`;document.body.appendChild(a);a.click();a.remove();window.setTimeout(()=>URL.revokeObjectURL(url),1000);}catch(e){setError(e.message||'ساخت فایل ناموفق بود.');}finally{setExportBusy(false);}};
  const load=async()=>{if(!from||!to||from>to){setError('بازه زمانی انتخاب‌شده معتبر نیست.');return;}setBusy(true);setError('');try{const result=await api.dashboard(new Date(`${from}T00:00:00.000Z`).toISOString(),new Date(`${to}T23:59:59.999Z`).toISOString());setData(result);}catch(e){setError(e.message||'بارگذاری گزارش انجام نشد.');}finally{setBusy(false);}};
  useEffect(()=>{load();if(currentUser?.role==='ADMIN')refreshSchedules();},[]);
  const refreshSchedules=async()=>{try{const [s,a,d,m]=await Promise.all([api.reportSchedules(),api.reportArchives(),api.reportDeliveryAttempts(),api.reportOperationsSummary()]);setSchedules(s||[]);setArchives(a||[]);setDeliveryAttempts(d||[]);setDeliverySummary(m||null);}catch(e){setScheduleError(e.message||'بارگذاری زمان‌بندی گزارش‌ها ناموفق بود.');}};
  const createSchedule=async()=>{setScheduleBusy(true);setScheduleError('');try{await api.createReportSchedule({recipientEmail:scheduleEmail,frequency:scheduleFrequency,lookbackDays:Number(scheduleDays)});setScheduleEmail('');await refreshSchedules();}catch(e){setScheduleError(e.message||'ایجاد زمان‌بندی ناموفق بود.');}finally{setScheduleBusy(false);}};
  const downloadArchive=async id=>{try{const blob=await api.downloadReportArchive(id);const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=`ashkan-report-${id}.csv`;a.click();URL.revokeObjectURL(url);}catch(e){setScheduleError(e.message);}};
  const changeRange=value=>{setRange(value);const end=new Date();const begin=new Date(end);begin.setDate(end.getDate()-Number(value)+1);setFrom(begin.toISOString().slice(0,10));setTo(end.toISOString().slice(0,10));};
  const exportCsv=async()=>{try{const blob=await api.exportReportCsv(new Date(`${from}T00:00:00.000Z`).toISOString(),new Date(`${to}T23:59:59.999Z`).toISOString());const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download='ashkan-ticketing-report.csv';a.click();URL.revokeObjectURL(url);}catch(e){setError(e.message);}};
  const statusLabels={NEW:'جدید',OPEN:'باز',IN_PROGRESS:'در حال بررسی',WAITING_FOR_CUSTOMER:'در انتظار مشتری',RESOLVED:'حل‌شده',CLOSED:'بسته‌شده'};
  const priorityLabels={LOW:'پایین',MEDIUM:'متوسط',HIGH:'بالا',URGENT:'فوری'};
  const total=data?.total??0;const done=Math.max(0,total-(data?.open??0));
  const daily=data?.daily||[];const maxDaily=Math.max(1,...daily.map(x=>x.count));
  return <div className="analytics-page">
    <div className="analytics-toolbar"><div><h2>گزارش‌ها و تحلیل عملکرد</h2><p>شاخص‌ها بر اساس اطلاعات ثبت‌شده در سرور</p></div><div className="analytics-actions"><select aria-label="بازه گزارش" value={range} onChange={e=>changeRange(e.target.value)}><option value="7">۷ روز اخیر</option><option value="30">۳۰ روز اخیر</option><option value="90">۹۰ روز اخیر</option><option value="180">۱۸۰ روز اخیر</option><option value="365">۳۶۵ روز اخیر</option></select><input aria-label="از تاریخ" type="date" value={from} onChange={e=>{setRange('custom');setFrom(e.target.value);}}/><input aria-label="تا تاریخ" type="date" value={to} onChange={e=>{setRange('custom');setTo(e.target.value);}}/><button className="primary-btn" onClick={load} disabled={busy}><RefreshCw size={14}/> {busy?'در حال بروزرسانی':'اعمال فیلتر'}</button><button className="secondary-btn" onClick={exportCsv} disabled={!data}><Download size={14}/> خروجی CSV</button><button className="secondary-btn" onClick={()=>downloadFile('xlsx')} disabled={!data||exportBusy}><Download size={14}/> Excel</button><button className="secondary-btn" onClick={()=>downloadFile('pdf')} disabled={!data||exportBusy}><FileText size={14}/> PDF</button></div></div>
    <div className="analytics-extra-filters"><label>وضعیت<select value={statusFilter} onChange={e=>setStatusFilter(e.target.value)}><option value="">همه وضعیت‌ها</option><option value="NEW">جدید</option><option value="OPEN">باز</option><option value="IN_PROGRESS">در حال بررسی</option><option value="WAITING_FOR_CUSTOMER">در انتظار مشتری</option><option value="RESOLVED">حل‌شده</option><option value="CLOSED">بسته‌شده</option></select></label><label>اولویت<select value={priorityFilter} onChange={e=>setPriorityFilter(e.target.value)}><option value="">همه اولویت‌ها</option><option value="LOW">پایین</option><option value="MEDIUM">متوسط</option><option value="HIGH">بالا</option><option value="URGENT">فوری</option></select></label><label>کارشناس<select value={assigneeFilter} onChange={e=>setAssigneeFilter(e.target.value)}><option value="">همه کارشناسان</option>{(data?.agents||[]).map(agent=><option key={agent.userId} value={agent.userId}>{agent.name}</option>)}</select></label><small>فیلترهای تکمیلی در خروجی Excel و PDF اعمال می‌شوند.</small></div>
    {error&&<div className="analytics-error" role="alert">{error}</div>}
    <div className="analytics-kpis"><div className="panel analytics-kpi"><span>کل تیکت‌ها</span><strong>{total}</strong><small>در بازه انتخابی</small></div><div className="panel analytics-kpi"><span>تیکت‌های باز</span><strong>{data?.open??0}</strong><small>نیازمند پیگیری</small></div><div className="panel analytics-kpi"><span>عقب‌افتاده</span><strong>{data?.overdue??0}</strong><small>عبور کرده از موعد ثبت‌شده</small></div><div className="panel analytics-kpi"><span>میانگین زمان حل</span><strong>{(data?.averageResolutionHours??0).toFixed(1)} <small>ساعت</small></strong><small>بر اساس زمان ایجاد تا آخرین بروزرسانی</small></div><div className="panel analytics-kpi"><span>میانگین پاسخ اول</span><strong>{(data?.averageFirstResponseHours??0).toFixed(1)} <small>ساعت</small></strong><small>برای تیکت‌های دارای پاسخ کارشناس</small></div><div className="panel analytics-kpi"><span>نرخ بسته‌شدن</span><strong>{total?Math.round(done/total*100):0}٪</strong><small>حل‌شده یا بسته‌شده</small></div></div>
    <div className="analytics-panels"><section className="panel analytics-panel"><div className="panel-heading"><div><h2>روند ثبت تیکت‌ها</h2><p>تعداد تیکت‌های ایجادشده در هر روز</p></div><ChartNoAxesCombined className="heading-icon"/></div>{daily.length?<div className="daily-chart">{daily.map(item=><div className="daily-column" key={item.date} title={`${item.date}: ${item.count}`}><b>{item.count}</b><span style={{height:`${Math.max(4,item.count/maxDaily*135)}px`}}/><small>{item.date.slice(5)}</small></div>)}</div>:<div className="analytics-empty">برای این بازه داده‌ای وجود ندارد.</div>}</section>
    <section className="panel analytics-panel"><div className="panel-heading"><div><h2>تفکیک وضعیت</h2><p>توزیع تیکت‌ها بر اساس وضعیت فعلی</p></div><ListChecks className="heading-icon"/></div>{Object.entries(data?.byStatus||{}).length?Object.entries(data.byStatus).map(([key,value])=><div className="analytics-breakdown" key={key}><span>{statusLabels[key]||key}</span><div><i style={{width:`${total?value/total*100:0}%`}}/></div><b>{value}</b></div>):<div className="analytics-empty">اطلاعاتی برای نمایش وجود ندارد.</div>}</section>
    <section className="panel analytics-panel"><div className="panel-heading"><div><h2>تفکیک اولویت</h2><p>توزیع درخواست‌ها بر اساس اولویت</p></div><Tag className="heading-icon"/></div>{Object.entries(data?.byPriority||{}).length?Object.entries(data.byPriority).map(([key,value])=><div className="analytics-breakdown" key={key}><span>{priorityLabels[key]||key}</span><div><i style={{width:`${total?value/total*100:0}%`}}/></div><b>{value}</b></div>):<div className="analytics-empty">اطلاعاتی برای نمایش وجود ندارد.</div>}</section>
    <section className="panel analytics-panel"><div className="panel-heading"><div><h2>عملکرد کارشناسان</h2><p>تعداد تیکت‌های ارجاع‌شده و حل‌شده در بازه</p></div><Users className="heading-icon"/></div>{data?.agents?.length?<div className="table-wrap"><table className="analytics-table"><thead><tr><th>کارشناس</th><th>ارجاع‌شده</th><th>حل‌شده</th><th>نرخ حل</th></tr></thead><tbody>{data.agents.map(agent=><tr key={agent.userId}><td>{agent.name}</td><td>{agent.assigned}</td><td>{agent.resolved}</td><td>{agent.assigned?Math.round(agent.resolved/agent.assigned*100):0}٪</td></tr>)}</tbody></table></div>:<div className="analytics-empty">گزارش عملکرد کارشناسان برای این حساب در دسترس نیست یا داده‌ای وجود ندارد.</div>}</section></div>
    <p className="analytics-footnote">توجه: میانگین زمان حل در این نسخه از فاصله زمان ایجاد تا آخرین بروزرسانی تیکت محاسبه می‌شود؛ این شاخص لزوماً زمان دقیق تغییر وضعیت به «حل‌شده» نیست.</p>
    {currentUser?.role==='ADMIN'&&<section className="panel analytics-panel report-scheduler"><div className="panel-heading"><div><h2>زمان‌بندی و آرشیو گزارش‌ها</h2><p>ارسال اعلان ایمیلی و نگهداری نسخه CSV گزارش‌های دوره‌ای</p></div><CalendarDays className="heading-icon"/></div>{scheduleError&&<div className="analytics-error">{scheduleError}</div>}<div className="analytics-extra-filters"><label>ایمیل دریافت‌کننده<input type="email" value={scheduleEmail} onChange={e=>setScheduleEmail(e.target.value)} placeholder="manager@example.com"/></label><label>تناوب<select value={scheduleFrequency} onChange={e=>setScheduleFrequency(e.target.value)}><option value="DAILY">روزانه</option><option value="WEEKLY">هفتگی</option><option value="MONTHLY">ماهانه</option></select></label><label>بازه گزارش<select value={scheduleDays} onChange={e=>setScheduleDays(e.target.value)}><option value="7">۷ روز</option><option value="30">۳۰ روز</option><option value="90">۹۰ روز</option><option value="180">۱۸۰ روز</option><option value="365">۳۶۵ روز</option></select></label><button className="primary-btn" disabled={scheduleBusy||!scheduleEmail.includes('@')} onClick={createSchedule}>{scheduleBusy?'در حال ثبت':'افزودن زمان‌بندی'}</button></div><h3>زمان‌بندی‌های فعال و غیرفعال</h3>{schedules.length?<div className="table-wrap"><table className="analytics-table"><thead><tr><th>دریافت‌کننده</th><th>تناوب</th><th>بازه</th><th>وضعیت</th><th>عملیات</th></tr></thead><tbody>{schedules.map(x=><tr key={x.id}><td>{x.recipientEmail}</td><td>{{DAILY:'روزانه',WEEKLY:'هفتگی',MONTHLY:'ماهانه'}[x.frequency]}</td><td>{x.lookbackDays} روز</td><td>{x.enabled?'فعال':'متوقف'}</td><td><button className="secondary-btn" onClick={async()=>{await api.toggleReportSchedule(x.id,!x.enabled);refreshSchedules();}}>{x.enabled?'توقف':'فعال‌سازی'}</button> <button className="secondary-btn" onClick={async()=>{if(window.confirm('این زمان‌بندی حذف شود؟')){await api.deleteReportSchedule(x.id);refreshSchedules();}}}>حذف</button></td></tr>)}</tbody></table></div>:<div className="analytics-empty">هنوز زمان‌بندی‌ای ثبت نشده است.</div>}<h3>وضعیت ارسال ایمیل‌ها</h3><div className="analytics-kpis"><div className="panel analytics-kpi"><span>کل تلاش‌ها</span><strong>{deliverySummary?.total??0}</strong></div><div className="panel analytics-kpi"><span>موفق</span><strong>{deliverySummary?.successful??0}</strong></div><div className="panel analytics-kpi"><span>ناموفق</span><strong>{deliverySummary?.failed??0}</strong></div></div>{deliveryAttempts.length?<div className="table-wrap"><table className="analytics-table"><thead><tr><th>زمان</th><th>گیرنده</th><th>وضعیت</th><th>مدت</th><th>جزئیات</th></tr></thead><tbody>{deliveryAttempts.map(x=><tr key={x.id}><td>{new Date(x.attemptedAt).toLocaleString('fa-IR')}</td><td>{x.recipientEmail}</td><td>{x.status==='SUCCESS'?'موفق':'ناموفق'}</td><td>{x.durationMs} ms</td><td>{x.errorMessage|| (x.archiveId?`آرشیو: ${x.archiveId}`:'—')}</td></tr>)}</tbody></table></div>:<div className="analytics-empty">هنوز تلاش ارسالی ثبت نشده است.</div>}<h3>آرشیو گزارش‌های تولیدشده</h3>{archives.length?<div className="table-wrap"><table className="analytics-table"><thead><tr><th>تاریخ تولید</th><th>دریافت‌کننده</th><th>تناوب</th><th>دریافت</th></tr></thead><tbody>{archives.map(x=><tr key={x.id}><td>{new Date(x.generatedAt).toLocaleString('fa-IR')}</td><td>{x.recipientEmail}</td><td>{x.frequency}</td><td><button className="secondary-btn" onClick={()=>downloadArchive(x.id)}><Download size={14}/> CSV</button></td></tr>)}</tbody></table></div>:<div className="analytics-empty">گزارش آرشیوشده‌ای موجود نیست.</div>}</section>}
  </div>;
}
function UserManagement({ notify }) {
  const [users,setUsers]=useState([]); const [teams,setTeams]=useState([]); const [permissions,setPermissions]=useState({});
  const [term,setTerm]=useState(''); const [draft,setDraft]=useState(null); const [teamDraft,setTeamDraft]=useState(null); const [auditTarget,setAuditTarget]=useState(null); const [auditRows,setAuditRows]=useState([]); const [auditBusy,setAuditBusy]=useState(false);
  const [form,setForm]=useState({fullName:'',email:'',password:'',role:'CUSTOMER',enabled:true});
  const [teamForm,setTeamForm]=useState({name:'',description:''}); const [busy,setBusy]=useState(false);
  const load=async()=>{const [u,t,p]=await Promise.all([api.adminUsers(),api.teams(),api.permissions()]);setUsers(u||[]);setTeams(t||[]);setPermissions(p||{});};
  useEffect(()=>{load().catch(e=>notify(e.message));},[]);
  const showAudit=async user=>{setAuditTarget(user);setAuditBusy(true);try{setAuditRows(await api.userAudit(user.id)||[]);}catch(error){notify(error.message);setAuditRows([]);}finally{setAuditBusy(false);}};
  const openNew=()=>{setDraft('new');setForm({fullName:'',email:'',password:'',role:'CUSTOMER',enabled:true});};
  const openEdit=u=>{setDraft(u);setForm({fullName:u.displayName,email:u.email,password:'',role:u.role,enabled:u.enabled});};
  const submit=async e=>{e.preventDefault();setBusy(true);try{if(draft==='new')await api.createUser(form);else await api.updateUser(draft.id,{fullName:form.fullName,role:form.role,enabled:form.enabled});await load();setDraft(null);notify(draft==='new'?'کاربر با موفقیت ایجاد شد.':'اطلاعات کاربر به‌روزرسانی شد.');}catch(error){notify(error.message);}finally{setBusy(false);}};
  const saveTeam=async e=>{e.preventDefault();try{if(teamDraft==='new')await api.createTeam(teamForm);else await api.updateTeam(teamDraft.id,teamForm);await load();setTeamDraft(null);notify('اطلاعات تیم ذخیره شد.');}catch(error){notify(error.message);}};
  const visible=users.filter(u=>`${u.displayName} ${u.email} ${u.role}`.toLowerCase().includes(term.toLowerCase()));
  const roleLabel={ADMIN:'مدیر کل',AGENT:'کارشناس',CUSTOMER:'مشتری'}; const permissionLabel={USER_READ:'مشاهده کاربران',USER_CREATE:'ایجاد کاربر',USER_UPDATE:'ویرایش کاربران',USER_DISABLE:'غیرفعال‌سازی حساب',ROLE_MANAGE:'مدیریت نقش‌ها',TEAM_READ:'مشاهده تیم‌ها',TEAM_MANAGE:'مدیریت تیم‌ها',TICKET_READ_ALL:'مشاهده همه تیکت‌ها',TICKET_ASSIGN:'ارجاع تیکت',REPORT_READ:'مشاهده گزارش‌ها'};
  return <div className="management-layout">
    <section className="panel management-panel"><div className="panel-heading"><div><h2>مدیریت کاربران</h2><p>حساب‌ها، نقش‌ها و مجوزهای دسترسی از طریق سرور مدیریت می‌شوند.</p></div><button className="primary-btn" onClick={openNew}><Plus size={16}/> افزودن کاربر</button></div>
      <div className="management-tools"><div className="inline-search"><Search size={16}/><input value={term} onChange={e=>setTerm(e.target.value)} placeholder="جستجوی نام یا ایمیل..."/></div><span>{users.length} کاربر</span></div>
      <div className="table-wrap"><table><thead><tr><th>کاربر</th><th>نقش</th><th>وضعیت</th><th>تاریخ عضویت</th><th>عملیات</th></tr></thead><tbody>{visible.map(u=><tr key={u.id}><td><div className="user-cell"><div className="avatar">{u.displayName?.slice(0,1)}</div><div><strong>{u.displayName}</strong><small>{u.email}</small></div></div></td><td>{roleLabel[u.role]||u.role}</td><td><span className={`user-status ${u.enabled?'enabled':'disabled'}`}><i/>{u.enabled?'فعال':'غیرفعال'}</span></td><td>{u.createdAt?new Intl.DateTimeFormat('fa-IR').format(new Date(u.createdAt)):'—'}</td><td><div className="user-actions"><button className="outline-btn" onClick={()=>openEdit(u)}>ویرایش</button><button className="outline-btn" onClick={()=>showAudit(u)}>سوابق</button></div></td></tr>)}</tbody></table></div>
      {visible.length===0&&<div className="empty-state"><Users size={28}/><strong>کاربری پیدا نشد</strong></div>}
    </section>
    <section className="panel management-panel"><div className="panel-heading"><div><h2>تیم‌های پشتیبانی</h2><p>ساخت گروه و تعیین اعضای کارشناسی</p></div><button className="primary-btn" onClick={()=>{setTeamDraft('new');setTeamForm({name:'',description:''});}}><Plus size={16}/> ایجاد تیم</button></div>
      <div className="team-grid">{teams.map(t=><article className="team-card" key={t.id}><div className="team-card-head"><div className="avatar"><Users size={17}/></div><div><strong>{t.name}</strong><small>{t.members?.length||0} عضو</small></div><button className="outline-btn" onClick={()=>{setTeamDraft(t);setTeamForm({name:t.name,description:t.description||''});}}>ویرایش</button></div><p>{t.description||'بدون توضیحات'}</p><div className="team-members">{(t.members||[]).map(m=><span key={m.id} title={m.email}>{m.fullName}</span>)}</div><div className="team-actions"><select defaultValue="" onChange={async e=>{if(!e.target.value)return;try{await api.addTeamMember(t.id,e.target.value);await load();notify('عضو به تیم اضافه شد.');}catch(error){notify(error.message);}e.target.value='';}}><option value="">افزودن کارشناس...</option>{users.filter(u=>u.enabled&&u.role!=='CUSTOMER'&&!t.members?.some(m=>m.id===u.id)).map(u=><option value={u.id} key={u.id}>{u.displayName}</option>)}</select><button className="danger-btn" onClick={async()=>{if(!window.confirm(`تیم «${t.name}» حذف شود؟`))return;try{await api.deleteTeam(t.id);await load();notify('تیم حذف شد.');}catch(error){notify(error.message);}}}>حذف تیم</button></div></article>)}</div>
      {teams.length===0&&<div className="empty-state"><Users size={28}/><strong>هنوز تیمی ایجاد نشده است</strong></div>}
    </section>
    <section className="panel management-panel"><div className="panel-heading"><div><h2>ماتریس دسترسی نقش‌ها</h2><p>مجوزهای پایه تعریف‌شده برای هر نقش</p></div><ShieldCheck className="heading-icon"/></div><div className="permission-grid">{Object.entries(permissions).map(([role,items])=><div className="permission-card" key={role}><strong>{roleLabel[role]||role}</strong>{items.map(item=><span key={item}><Check size={14}/>{permissionLabel[item]||item}</span>)}{items.length===0&&<small>بدون مجوز مدیریتی اضافه</small>}</div>)}</div></section>
    {draft!==null&&<div className="modal-backdrop" onMouseDown={e=>e.target===e.currentTarget&&setDraft(null)}><form className="modal-card" onSubmit={submit}><div className="modal-head"><div><span className="modal-icon"><Users size={18}/></span><div><h2>{draft==='new'?'ایجاد کاربر':'ویرایش کاربر'}</h2><p>اطلاعات حساب و سطح دسترسی را تعیین کنید.</p></div></div><button type="button" className="icon-btn" onClick={()=>setDraft(null)}><X size={18}/></button></div><label>نام و نام خانوادگی<input required maxLength="120" value={form.fullName} onChange={e=>setForm({...form,fullName:e.target.value})}/></label><label>ایمیل<input required type="email" value={form.email} disabled={draft!=='new'} onChange={e=>setForm({...form,email:e.target.value})}/></label>{draft==='new'&&<label>گذرواژه اولیه<input required minLength="10" maxLength="72" type="password" value={form.password} onChange={e=>setForm({...form,password:e.target.value})}/></label>}<div className="form-two"><label>نقش<select value={form.role} onChange={e=>setForm({...form,role:e.target.value})}><option value="CUSTOMER">مشتری</option><option value="AGENT">کارشناس</option><option value="ADMIN">مدیر کل</option></select></label><label>وضعیت حساب<select value={String(form.enabled)} onChange={e=>setForm({...form,enabled:e.target.value==='true'})}><option value="true">فعال</option><option value="false">غیرفعال</option></select></label></div><div className="modal-actions"><button type="button" className="outline-btn" onClick={()=>setDraft(null)}>انصراف</button><button className="primary-btn" disabled={busy}><Check size={16}/>{busy?'در حال ذخیره...':'ذخیره اطلاعات'}</button></div></form></div>}
    {auditTarget&&<div className="modal-backdrop" onMouseDown={e=>e.target===e.currentTarget&&setAuditTarget(null)}><section className="modal-card user-audit-modal"><div className="modal-head"><div><span className="modal-icon"><Activity size={18}/></span><div><h2>سوابق مدیریتی کاربر</h2><p>{auditTarget.displayName} · {auditTarget.email}</p></div></div><button type="button" className="icon-btn" onClick={()=>setAuditTarget(null)}><X size={18}/></button></div>{auditBusy?<div className="empty-state">در حال دریافت سوابق…</div>:auditRows.length?auditRows.map((row,i)=><article className="user-audit-row" key={`${row.createdAt}-${i}`}><b>{row.action}</b><small>{row.details||'—'}</small><time>{row.createdAt?new Intl.DateTimeFormat('fa-IR',{dateStyle:'medium',timeStyle:'short'}).format(new Date(row.createdAt)):'—'} · {row.actorEmail}</time></article>):<div className="empty-state">سابقه‌ای برای این کاربر ثبت نشده است.</div>}<div className="modal-actions"><button className="outline-btn" onClick={()=>setAuditTarget(null)}>بستن</button></div></section></div>}
    {teamDraft!==null&&<div className="modal-backdrop" onMouseDown={e=>e.target===e.currentTarget&&setTeamDraft(null)}><form className="modal-card" onSubmit={saveTeam}><div className="modal-head"><div><span className="modal-icon"><Users size={18}/></span><div><h2>{teamDraft==='new'?'ایجاد تیم':'ویرایش تیم'}</h2><p>مشخصات گروه پشتیبانی</p></div></div><button type="button" className="icon-btn" onClick={()=>setTeamDraft(null)}><X size={18}/></button></div><label>نام تیم<input required maxLength="100" value={teamForm.name} onChange={e=>setTeamForm({...teamForm,name:e.target.value})}/></label><label>توضیحات<textarea maxLength="500" rows="3" value={teamForm.description} onChange={e=>setTeamForm({...teamForm,description:e.target.value})}/></label><div className="modal-actions"><button type="button" className="outline-btn" onClick={()=>setTeamDraft(null)}>انصراف</button><button className="primary-btn"><Check size={16}/> ذخیره تیم</button></div></form></div>}
  </div>;
}
function SettingsPanel({ notify, onNavigate }) {
  const [settings, setSettings] = useState(() => {
    try { return JSON.parse(localStorage.getItem('ashkan-settings')) || { systemName: 'Ashkan Ticketing', emailAlerts: true, browserAlerts: true, autoAssign: false, slaHours: '24', allowRegistration: false }; }
    catch { return { systemName: 'Ashkan Ticketing', emailAlerts: true, browserAlerts: true, autoAssign: false, slaHours: '24', allowRegistration: false }; }
  });
  const update = (key, value) => setSettings(current => ({ ...current, [key]: value }));
  const save = () => { localStorage.setItem('ashkan-settings', JSON.stringify(settings)); notify('تنظیمات سامانه ذخیره شد.'); };
  const Toggle = ({label,description,field}) => <label className="setting-row"><span><b>{label}</b><small>{description}</small></span><input type="checkbox" checked={settings[field]} onChange={e=>update(field,e.target.checked)}/></label>;
  return <div className="settings-layout">
    <section className="panel settings-card"><div className="panel-heading"><div><h2>تنظیمات عمومی</h2><p>مشخصات پایه و رفتار سامانه</p></div><Settings className="heading-icon"/></div><div className="settings-body">
      <label className="settings-field">نام سامانه<input value={settings.systemName} onChange={e=>update('systemName',e.target.value)}/></label>
      <label className="settings-field">مهلت اولیه رسیدگی (ساعت)<input type="number" min="1" max="720" value={settings.slaHours} onChange={e=>update('slaHours',e.target.value)}/><small>مبنای هشدار اولیه برای درخواست‌های بدون پاسخ</small></label>
      <Toggle label="ثبت‌نام عمومی کاربران" description="اجازه ایجاد حساب توسط کاربران جدید" field="allowRegistration"/>
    </div></section>
    <section className="panel settings-card"><div className="panel-heading"><div><h2>اعلان‌ها و گردش کار</h2><p>نحوه اطلاع‌رسانی و تخصیص درخواست‌ها</p></div><Bell className="heading-icon"/></div><div className="settings-body">
      <Toggle label="اعلان ایمیلی" description="ارسال ایمیل هنگام تغییر وضعیت تیکت" field="emailAlerts"/>
      <Toggle label="اعلان مرورگر" description="نمایش اعلان در محیط کاربری" field="browserAlerts"/>
      <Toggle label="ارجاع خودکار تیکت" description="تخصیص درخواست جدید به کارشناس در دسترس" field="autoAssign"/>
    </div></section>
    <section className="panel settings-card system-pages-card"><div className="panel-heading"><div><h2>پیش‌نمایش صفحات سیستمی</h2><p>نمایش حالت‌های خطای دسترسی و صفحه پیدا نشد</p></div><ShieldAlert className="heading-icon"/></div><div className="system-page-actions"><button className="outline-btn" onClick={()=>onNavigate('403')}>مشاهده صفحه 403</button><button className="outline-btn" onClick={()=>onNavigate('404')}>مشاهده صفحه 404</button></div></section>
    <div className="settings-save"><span><ShieldCheck size={15}/> تغییرات پس از ذخیره در این مرورگر نگهداری می‌شوند.</span><button className="primary-btn" onClick={save}><Check size={16}/> ذخیره تنظیمات</button></div>
  </div>;
}

function ProfilePanel({ notify }) {
  const [name,setName] = useState('مدیر سیستم');
  const [email,setEmail] = useState('admin@ashkan.local');
  const [role] = useState('مدیر کل');
  return <section className="panel profile-panel"><div className="profile-cover"/><div className="profile-details"><div className="profile-large-avatar">A</div><div className="profile-main-info"><h2>{name}</h2><p>{email}</p><span>{role}</span></div></div><div className="profile-form"><h3>اطلاعات حساب کاربری</h3><div className="form-two"><label>نام نمایشی<input value={name} onChange={e=>setName(e.target.value)}/></label><label>ایمیل<input type="email" value={email} onChange={e=>setEmail(e.target.value)}/></label></div><div className="profile-role"><span>نقش و سطح دسترسی</span><b>{role}</b></div><button className="primary-btn" onClick={()=>notify('اطلاعات نمایشی پروفایل به‌روزرسانی شد.')}><Check size={16}/> ذخیره پروفایل</button></div></section>;
}



function AccountSecurityPanel({ notify }) {
  const [sessions,setSessions]=useState([]);
  const [events,setEvents]=useState([]);
  const [loading,setLoading]=useState(true);
  const [error,setError]=useState('');
  const [busy,setBusy]=useState('');
  const [currentPassword,setCurrentPassword]=useState('');
  const [newPassword,setNewPassword]=useState('');
  const [confirmPassword,setConfirmPassword]=useState('');
  const [showPasswords,setShowPasswords]=useState(false);
  const formatDate=value=>value?new Intl.DateTimeFormat('fa-IR',{dateStyle:'medium',timeStyle:'short'}).format(new Date(value)):'—';
  const load=async()=>{
    setLoading(true);setError('');
    try { const [s,e]=await Promise.all([api.sessions(),api.securityEvents()]);setSessions(s||[]);setEvents(e||[]); }
    catch(err){setError(err.message||'دریافت اطلاعات امنیتی ناموفق بود.');}
    finally{setLoading(false);}
  };
  useEffect(()=>{load();},[]);
  const revoke=async id=>{
    if(!confirm('از این دستگاه خارج شود؟'))return;
    setBusy(id);
    try{await api.revokeSession(id);notify('نشست انتخاب‌شده باطل شد.');await load();}
    catch(err){setError(err.message);}
    finally{setBusy('');}
  };
  const revokeAll=async()=>{
    if(!confirm('تمام نشست‌های حساب (به‌جز دسترسی فعلی تا پایان اعتبار Access Token) باطل شوند؟'))return;
    setBusy('all');
    try{await api.revokeAllSessions();notify('تمام نشست‌های تمدید حساب باطل شدند.');await load();}
    catch(err){setError(err.message);}
    finally{setBusy('');}
  };
  const changePassword=async e=>{
    e.preventDefault();setError('');
    if(newPassword.length<10){setError('رمز عبور جدید باید حداقل ۱۰ نویسه داشته باشد.');return;}
    if(newPassword!==confirmPassword){setError('تکرار رمز عبور با رمز جدید مطابقت ندارد.');return;}
    setBusy('password');
    try{await api.changePassword(currentPassword,newPassword);setCurrentPassword('');setNewPassword('');setConfirmPassword('');notify('رمز عبور تغییر کرد؛ نشست‌های قبلی باطل شدند.');await load();}
    catch(err){setError(err.message);}
    finally{setBusy('');}
  };
  const eventLabel=type=>({
    LOGIN_SUCCESS:'ورود موفق',LOGIN_FAILED:'ورود ناموفق',LOGIN_BLOCKED:'ورود مسدودشده',
    LOGOUT:'خروج از حساب',LOGOUT_ALL:'خروج از همه دستگاه‌ها',SESSION_REVOKED:'ابطال نشست',
    PASSWORD_CHANGED:'تغییر رمز عبور',PASSWORD_RESET_REQUESTED:'درخواست بازیابی رمز',
    PASSWORD_RESET_COMPLETED:'تکمیل بازیابی رمز',TOKEN_REFRESH:'تمدید نشست',
    REGISTER_SUCCESS:'ایجاد حساب',REGISTER_REJECTED:'رد ثبت‌نام'
  }[type]||type);
  return <div className="account-security-page">
    <section className="security-hero">
      <div className="security-hero-icon"><ShieldCheck size={27}/></div>
      <div><span className="security-kicker">مرکز حفاظت حساب</span><h2>امنیت حساب کاربری</h2><p>نشست‌های فعال، رویدادهای امنیتی و رمز عبور خود را مدیریت کنید.</p></div>
      <button className="secondary-btn" onClick={load} disabled={loading}><RefreshCw size={15}/> بروزرسانی</button>
    </section>
    {error&&<div className="security-error" role="alert"><AlertCircle size={17}/>{error}</div>}
    <section className="panel security-section">
      <div className="panel-heading"><div><h2>دستگاه‌ها و نشست‌های فعال</h2><p>نشست‌های قابل تمدید حساب شما در این فهرست قرار دارند.</p></div><button className="danger-outline" onClick={revokeAll} disabled={loading||busy==='all'}>{busy==='all'?'در حال اجرا…':'خروج از همه دستگاه‌ها'}</button></div>
      {loading?<div className="empty-state">در حال دریافت نشست‌ها…</div>:sessions.length? sessions.map(session=><article className={`security-session ${session.revoked||session.expired?'session-inactive':''}`} key={session.id}>
        <span className="session-device"><MonitorIcon userAgent={session.userAgent}/></span>
        <div className="session-details"><b>{session.userAgent||'دستگاه ناشناس'}</b><small>IP: {session.ipAddress||'نامشخص'} · ایجاد: {formatDate(session.createdAt)}</small><small>انقضا: {formatDate(session.expiresAt)}</small></div>
        <span className={`status ${session.revoked||session.expired?'waiting':'resolved'}`}><i/>{session.revoked?'باطل‌شده':session.expired?'منقضی':'قابل استفاده'}</span>
        {!session.revoked&&!session.expired&&<button className="danger-outline" disabled={busy===session.id} onClick={()=>revoke(session.id)}>{busy===session.id?'…':'خروج از دستگاه'}</button>}
      </article>):<div className="empty-state"><ShieldCheck size={27}/><strong>نشستی ثبت نشده است</strong></div>}
      <p className="security-note">ابطال نشست مانع تمدید Access Token می‌شود؛ توکن دسترسی صادرشده ممکن است تا پایان اعتبار کوتاه خود معتبر بماند.</p>
    </section>
    <div className="security-columns">
      <section className="panel security-section">
        <div className="panel-heading"><div><h2>تغییر رمز عبور</h2><p>برای امنیت بیشتر از رمز منحصربه‌فرد استفاده کنید.</p></div><ShieldCheck className="heading-icon"/></div>
        <form className="security-password-form" onSubmit={changePassword}>
          <label>رمز عبور فعلی<input required type={showPasswords?'text':'password'} autoComplete="current-password" value={currentPassword} onChange={e=>setCurrentPassword(e.target.value)}/></label>
          <label>رمز عبور جدید<input required minLength="10" type={showPasswords?'text':'password'} autoComplete="new-password" value={newPassword} onChange={e=>setNewPassword(e.target.value)}/></label>
          <label>تکرار رمز عبور جدید<input required minLength="10" type={showPasswords?'text':'password'} autoComplete="new-password" value={confirmPassword} onChange={e=>setConfirmPassword(e.target.value)}/></label>
          <label className="show-password-check"><input type="checkbox" checked={showPasswords} onChange={e=>setShowPasswords(e.target.checked)}/> نمایش رمزها</label>
          <button className="primary-btn" type="submit" disabled={busy==='password'}>{busy==='password'?'در حال ذخیره…':'تغییر رمز عبور'}</button>
        </form>
      </section>
      <section className="panel security-section">
        <div className="panel-heading"><div><h2>توصیه‌های امنیتی</h2><p>چند اقدام ساده برای محافظت بهتر از حساب.</p></div><ShieldAlert className="heading-icon"/></div>
        <div className="security-tip"><CheckCircleIcon/><span><b>رمز عبور قوی</b><small>حداقل ۱۰ نویسه و ترکیبی از حروف، اعداد و نمادها انتخاب کنید.</small></span></div>
        <div className="security-tip"><CheckCircleIcon/><span><b>نشست‌های ناشناس</b><small>اگر دستگاه یا IP ناشناسی دیدید، نشست آن را باطل و رمز را تغییر دهید.</small></span></div>
        <div className="security-tip"><CheckCircleIcon/><span><b>ایمیل بازیابی</b><small>ایمیل حساب را به‌روز نگه دارید تا بتوانید رمز خود را بازیابی کنید.</small></span></div>
      </section>
    </div>
    <section className="panel security-section">
      <div className="panel-heading"><div><h2>تاریخچه رویدادهای امنیتی</h2><p>آخرین ۵۰ رویداد ثبت‌شده برای حساب شما</p></div><span className="knowledge-badge"><Activity size={15}/> گزارش امنیتی</span></div>
      {loading?<div className="empty-state">در حال بارگذاری رویدادها…</div>:events.length?events.map((event,index)=><article className="security-event" key={`${event.createdAt}-${index}`}>
        <span className={`event-mark ${event.eventType.includes('FAILED')||event.eventType.includes('BLOCKED')?'event-warning':'event-normal'}`}><ShieldCheck size={16}/></span>
        <div><b>{eventLabel(event.eventType)}</b><small>{event.details||'—'} · {event.ipAddress||'IP نامشخص'}</small><small>{event.userAgent||'دستگاه نامشخص'}</small></div>
        <time>{formatDate(event.createdAt)}</time>
      </article>):<div className="empty-state">هنوز رویداد امنیتی ثبت نشده است.</div>}
    </section>
  </div>;
}

function AdminSecurityDashboard({ notify }) {
  const [summary,setSummary]=useState(null); const [locked,setLocked]=useState([]); const [events,setEvents]=useState([]);
  const [loading,setLoading]=useState(true); const [error,setError]=useState(''); const [busy,setBusy]=useState('');
  const date=v=>v?new Intl.DateTimeFormat('fa-IR',{dateStyle:'medium',timeStyle:'short'}).format(new Date(v)):'—';
  const load=async()=>{setLoading(true);setError('');try{const [s,l,e]=await Promise.all([api.adminSecuritySummary(),api.adminLockedAccounts(),api.adminSecurityEvents({page:0,size:30})]);setSummary(s);setLocked(l||[]);setEvents(e?.content||[]);}catch(err){setError(err.message||'بارگذاری داشبورد امنیتی ناموفق بود.');}finally{setLoading(false);}};
  useEffect(()=>{load();},[]);
  const unlock=async user=>{if(!confirm(`حساب ${user.email} آزاد شود؟`))return;setBusy(user.id);try{await api.adminUnlockAccount(user.id);notify('حساب کاربر آزاد شد.');await load();}catch(err){setError(err.message);}finally{setBusy('');}};
  const exportCsv=()=>{const rows=[['eventType','email','ipAddress','createdAt','details'],...events.map(e=>[e.eventType,e.email||'',e.ipAddress||'',e.createdAt||'',e.details||''])];const csv='\ufeff'+rows.map(row=>row.map(v=>'"'+String(v).replaceAll('"','""')+'"').join(',')).join('\r\n');const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8'}));const a=document.createElement('a');a.href=url;a.download='ashkan-security-events.csv';a.click();URL.revokeObjectURL(url);};
  const cards=[['ورود موفق · ۲۴ ساعت',summary?.successfulLoginsLast24h??'—'],['ورود ناموفق · ۲۴ ساعت',summary?.loginFailuresLast24h??'—'],['ورود مسدودشده · ۲۴ ساعت',summary?.blockedLoginsLast24h??'—'],['حساب‌های قفل‌شده',summary?.currentlyLockedAccounts??'—']];
  return <div className="account-security-page">
    <section className="security-hero"><div className="security-hero-icon"><ShieldAlert size={27}/></div><div><span className="security-kicker">مرکز عملیات امنیت</span><h2>پایش امنیتی سامانه</h2><p>شاخص‌های امنیتی، تلاش‌های ناموفق و حساب‌های موقتاً قفل‌شده</p></div><button className="secondary-btn" onClick={load} disabled={loading}><RefreshCw size={15}/> بروزرسانی</button></section>
    {error&&<div className="security-error" role="alert"><AlertCircle size={17}/>{error}</div>}
    <div className="security-admin-stats">{cards.map(([label,value])=><article className="panel security-admin-stat" key={label}><span>{label}</span><strong>{loading?'…':value}</strong></article>)}</div>
    <section className="panel security-section"><div className="panel-heading"><div><h2>IPهای نیازمند بررسی</h2><p>حداقل ۵ تلاش ناموفق ثبت‌شده از یک IP در ۲۴ ساعت اخیر؛ این شاخص به‌تنهایی اثبات حمله نیست.</p></div></div>{(summary?.suspiciousIps||[]).length?summary.suspiciousIps.map(x=><div className="security-event" key={x.ipAddress}><span className="event-mark event-warning"><ShieldAlert size={16}/></span><div><b>{x.ipAddress}</b><small>{x.failedAttempts} تلاش ناموفق</small></div></div>):<div className="empty-state">موردی مطابق آستانه تعریف‌شده پیدا نشد.</div>}</section>
    <section className="panel security-section"><div className="panel-heading"><div><h2>حساب‌های قفل‌شده</h2><p>قفل موقت ناشی از تلاش‌های ناموفق ورود</p></div></div>{locked.length?locked.map(u=><article className="security-session" key={u.id}><span className="session-device"><ShieldAlert size={20}/></span><div className="session-details"><b>{u.fullName}</b><small>{u.email}</small><small>پایان قفل: {date(u.lockedUntil)}</small></div><button className="danger-outline" disabled={busy===u.id} onClick={()=>unlock(u)}>{busy===u.id?'در حال اجرا…':'آزادسازی حساب'}</button></article>):<div className="empty-state">در حال حاضر حساب قفل‌شده‌ای وجود ندارد.</div>}</section>
    <section className="panel security-section"><div className="panel-heading"><div><h2>آخرین رویدادهای امنیتی</h2><p>۳۰ رویداد اخیر؛ خروجی CSV همین فهرست را دریافت می‌کند.</p></div><button className="secondary-btn" onClick={exportCsv} disabled={!events.length}><Download size={15}/> خروجی CSV</button></div>{events.length?events.map(e=><article className="security-event" key={e.id}><span className={`event-mark ${e.eventType.includes('FAILED')||e.eventType.includes('BLOCKED')?'event-warning':'event-normal'}`}><ShieldCheck size={16}/></span><div><b>{e.eventType}</b><small>{e.email||'ایمیل نامشخص'} · {e.ipAddress||'IP نامشخص'}</small><small>{e.details||'—'}</small></div><time>{date(e.createdAt)}</time></article>):<div className="empty-state">رویدادی ثبت نشده است.</div>}</section>
  </div>;
}

function MonitorIcon({userAgent}) {
  const mobile=/android|iphone|mobile/i.test(userAgent||'');
  return mobile?<Smartphone size={21}/>:<Monitor size={21}/>;
}
function CheckCircleIcon(){return <span className="security-check"><Check size={14}/></span>;}

function SystemErrorPage({ code, onHome }) {
  const isForbidden = code === '403';
  return <section className="system-error-page panel" role="alert" aria-live="polite">
    <div className="system-error-art"><ShieldAlert size={42}/></div>
    <span className="system-error-code">{code}</span>
    <h2>{isForbidden ? 'دسترسی به این بخش مجاز نیست' : 'صفحه موردنظر پیدا نشد'}</h2>
    <p>{isForbidden ? 'حساب کاربری شما مجوز مشاهده این بخش را ندارد. در صورت نیاز با مدیر سامانه تماس بگیرید.' : 'ممکن است نشانی صفحه تغییر کرده یا حذف شده باشد.'}</p>
    <div className="system-error-actions"><button className="primary-btn" onClick={onHome}><Home size={16}/> بازگشت به داشبورد</button><button className="outline-btn" onClick={()=>window.location.reload()}><RefreshCw size={15}/> بارگذاری مجدد</button></div>
  </section>;
}

const helpArticles=[
 {title:'چگونه یک تیکت جدید ثبت کنم؟',category:'شروع کار',body:'از دکمه ایجاد تیکت جدید استفاده کنید، عنوان و شرح دقیق درخواست را بنویسید و دسته‌بندی و اولویت مناسب را انتخاب کنید.'},
 {title:'چطور وضعیت درخواست را پیگیری کنم؟',category:'پیگیری تیکت',body:'از بخش تیکت‌های من شناسه درخواست را پیدا کنید. با انتخاب هر ردیف، جزئیات، تاریخچه گفتگو و وضعیت فعلی نمایش داده می‌شود.'},
 {title:'چه زمانی اولویت بالا انتخاب کنم؟',category:'راهنمای اولویت',body:'اولویت بالا را برای اختلال‌های جدی، توقف فرایندهای حیاتی یا مشکلاتی که چندین کاربر را تحت تأثیر قرار می‌دهد انتخاب کنید.'},
 {title:'چگونه به درخواست پاسخ بدهم؟',category:'گفتگو',body:'در جزئیات تیکت، بخش گفتگو را باز کنید. پیام عمومی برای کاربر قابل مشاهده است؛ یادداشت داخلی فقط برای تیم پشتیبانی است.'},
 {title:'SLA چیست؟',category:'راهنمای اولویت',body:'SLA هدف زمانی برای پاسخ‌گویی یا رسیدگی به درخواست است. در این نسخه، زمان‌ها نمایشی هستند و با اتصال بک‌اند واقعی محاسبه خواهند شد.'}
];
function KnowledgeBase(){
 const [term,setTerm]=useState(''); const [active,setActive]=useState(-1);
 const results=helpArticles.filter(a=>`${a.title} ${a.category} ${a.body}`.includes(term));
 return <div className="knowledge-page"><section className="knowledge-hero"><div className="knowledge-hero-icon"><BookOpen size={25}/></div><h2>چطور می‌توانیم کمکتان کنیم؟</h2><p>راهنماها و پاسخ پرسش‌های پرتکرار سامانه را جستجو کنید.</p><div className="knowledge-search"><Search size={18}/><input value={term} onChange={e=>setTerm(e.target.value)} placeholder="موضوع موردنظر را جستجو کنید..."/></div></section><section className="panel knowledge-results"><div className="panel-heading"><div><h2>مقالات راهنما</h2><p>{results.length} مقاله مرتبط</p></div><span className="knowledge-badge"><CircleHelp size={15}/> مرکز پشتیبانی</span></div>{results.map(a=><article className="article-row" key={a.title}><button onClick={()=>setActive(active===a.title?-1:a.title)}><span className="article-icon"><FileText size={17}/></span><span className="article-copy"><b>{a.title}</b><small>{a.category}</small></span><ChevronDown size={17}/></button>{active===a.title&&<p>{a.body}</p>}</article>)}{!results.length&&<div className="empty-state"><Search size={28}/><strong>مقاله‌ای پیدا نشد</strong></div>}</section></div>;
}
function Notifications({items,unread,onRefresh,onRead,onReadAll,onOpenTicket}){
 const [busy,setBusy]=useState(false);
 const markAll=async()=>{setBusy(true);try{await onReadAll();}finally{setBusy(false);}};
 return <section className="panel notifications-panel"><div className="panel-heading"><div><h2>مرکز اعلان‌ها</h2><p>{unread} اعلان خوانده‌نشده · وضعیت اتصال لحظه‌ای از طریق WebSocket</p></div><div className="notification-tools"><button className="secondary-btn" onClick={onRefresh}>بروزرسانی</button><button className="secondary-btn" onClick={markAll} disabled={!unread||busy}>خواندن همه</button></div></div>{items.map(item=><article className={`notification-row ${item.read?'is-read':'is-unread'}`} key={item.id}><span className="notification-symbol info"><Bell size={17}/></span><span className="notification-copy"><b>{item.title}</b><small>{item.body} · {new Intl.DateTimeFormat('fa-IR',{dateStyle:'short',timeStyle:'short'}).format(new Date(item.createdAt))}</small></span>{!item.read&&<button className="notification-read" onClick={()=>onRead(item.id)}>خوانده شد</button>}{item.ticketId&&<button className="notification-open" onClick={()=>onOpenTicket(item.ticketId)}>مشاهده تیکت</button>}</article>)}{!items.length&&<div className="empty-state"><Bell size={28}/><strong>اعلانی وجود ندارد</strong><small>اعلان‌های جدید در همین صفحه نمایش داده می‌شوند.</small></div>}</section>;
}

function WorkflowManager({notify}) {
 const [rules,setRules]=useState([]); const [teams,setTeams]=useState([]);
 const [form,setForm]=useState({category:'TECHNICAL',teamId:'',priorityOverride:'',enabled:true});
 const [loading,setLoading]=useState(true); const [error,setError]=useState('');
 const [executions,setExecutions]=useState([]); const [historyPage,setHistoryPage]=useState(0); const [historyTotal,setHistoryTotal]=useState(0); const [historyLoading,setHistoryLoading]=useState(false);
 const load=async()=>{setLoading(true);setError('');try{const [r,t]=await Promise.all([api.workflowRules(),api.teams()]);setRules(r||[]);setTeams(t||[]);setForm(v=>({...v,teamId:v.teamId||t?.[0]?.id||''}));}catch(e){setError(e.message||'دریافت قوانین گردش کار ناموفق بود.');}finally{setLoading(false);}};
 const loadHistory=async(page=historyPage)=>{setHistoryLoading(true);try{const result=await api.workflowExecutions({page,size:20});setExecutions(result?.content||[]);setHistoryTotal(result?.totalPages||0);setHistoryPage(page);}catch(e){setError(e.message||'دریافت تاریخچه اجرا ناموفق بود.');}finally{setHistoryLoading(false);}};
 useEffect(()=>{load();loadHistory(0);},[]);
 const save=async e=>{e.preventDefault();try{await api.createWorkflowRule({...form,priorityOverride:form.priorityOverride||null});setForm(v=>({...v,category:'TECHNICAL',priorityOverride:''}));await load();notify('قانون ارجاع خودکار ایجاد شد.');}catch(e){setError(e.message);}};
 const exportHistory=()=>{const headers=['Ticket ID','Rule ID','Action','Detail','Assigned User ID','Created At'];const csv='\uFEFF'+[headers,...executions.map(x=>[x.ticketId,x.ruleId,x.action,x.detail,x.assignedUserId,x.createdAt])].map(row=>row.map(v=>`"${String(v??'').replaceAll('"','""')}"`).join(',')).join('\n');const url=URL.createObjectURL(new Blob([csv],{type:'text/csv;charset=utf-8;'}));const a=document.createElement('a');a.href=url;a.download='ashkan-workflow-executions.csv';a.click();URL.revokeObjectURL(url);};
 const actionLabel={AUTO_ASSIGNED:'ارجاع خودکار',RULE_SKIPPED:'اجرای قانون رد شد',NO_AVAILABLE_AGENT:'کارشناس در دسترس نبود'};
 return <div className="settings-layout">
 <section className="panel settings-card"><div className="panel-heading"><div><h2>قوانین ارجاع خودکار</h2><p>برای هر دسته‌بندی، تیم مقصد و اولویت اختیاری تعیین کنید.</p></div><Zap className="heading-icon"/></div>
 {error&&<p className="form-error" role="alert">{error}</p>}
 <form className="settings-body" onSubmit={save}><label className="settings-field">دسته‌بندی تیکت<select value={form.category} onChange={e=>setForm(v=>({...v,category:e.target.value}))}>{['TECHNICAL','BILLING','ACCOUNT','GENERAL'].map(x=><option key={x}>{x}</option>)}</select></label><label className="settings-field">تیم مقصد<select required value={form.teamId} onChange={e=>setForm(v=>({...v,teamId:e.target.value}))}><option value="">انتخاب تیم</option>{teams.map(t=><option value={t.id} key={t.id}>{t.name}</option>)}</select></label><label className="settings-field">تغییر اولویت (اختیاری)<select value={form.priorityOverride} onChange={e=>setForm(v=>({...v,priorityOverride:e.target.value}))}><option value="">بدون تغییر</option>{['LOW','MEDIUM','HIGH','URGENT'].map(x=><option key={x}>{x}</option>)}</select></label><button className="primary-btn" type="submit" disabled={!form.teamId}>افزودن قانون</button></form></section>
 <section className="panel settings-card"><div className="panel-heading"><div><h2>قوانین فعال و غیرفعال</h2><p>در ایجاد تیکت جدید، اولین قانون فعال مطابق دسته‌بندی اجرا می‌شود.</p></div><button className="secondary-btn" onClick={load}><RefreshCw size={15}/> بروزرسانی</button></div>{loading?<div className="empty-state">در حال بارگذاری…</div>:rules.map(r=><div className="agent-ticket" key={r.id}><div className="agent-ticket-main"><b>{r.category}</b><small>{r.teamName} · {r.priorityOverride||'اولویت بدون تغییر'}</small></div><span className={`status ${r.enabled?'resolved':'waiting'}`}><i/>{r.enabled?'فعال':'غیرفعال'}</span><button className="outline-btn" onClick={async()=>{try{await api.updateWorkflowRule(r.id,{category:r.category,teamId:r.teamId,priorityOverride:r.priorityOverride,enabled:!r.enabled});await load();notify('وضعیت قانون تغییر کرد.');}catch(e){setError(e.message);}}}>{r.enabled?'غیرفعال‌سازی':'فعال‌سازی'}</button><button className="outline-btn" onClick={async()=>{if(!confirm('این قانون حذف شود؟'))return;try{await api.deleteWorkflowRule(r.id);await load();notify('قانون حذف شد.');}catch(e){setError(e.message);}}}>حذف</button></div>)}{!loading&&!rules.length&&<div className="empty-state">هنوز قانونی ثبت نشده است.</div>}</section>
 <section className="panel settings-card"><div className="panel-heading"><div><h2>تاریخچه اجرای اتوماسیون</h2><p>آخرین عملیات‌های گردش کار؛ داده‌ها از رخدادهای واقعی ذخیره‌شده خوانده می‌شوند.</p></div><div className="notification-tools"><button className="secondary-btn" onClick={()=>loadHistory(0)} disabled={historyLoading}><RefreshCw size={15}/> بروزرسانی</button><button className="outline-btn" onClick={exportHistory} disabled={!executions.length}><Download size={15}/> خروجی CSV</button></div></div>
 {historyLoading?<div className="empty-state">در حال دریافت تاریخچه…</div>:executions.length?<><div className="workflow-execution-list">{executions.map(x=><article className="notification-row" key={x.id}><span className={`notification-symbol ${x.action==='AUTO_ASSIGNED'?'success':'info'}`}><Zap size={16}/></span><span className="notification-copy"><b>{actionLabel[x.action]||x.action} · {x.ticketId}</b><small>{x.detail} · {x.createdAt?new Intl.DateTimeFormat('fa-IR',{dateStyle:'short',timeStyle:'short'}).format(new Date(x.createdAt)):'—'}</small></span></article>)}</div><div className="notification-tools"><button className="secondary-btn" disabled={historyPage<=0} onClick={()=>loadHistory(historyPage-1)}>صفحه قبل</button><span className="result-count">صفحه {historyPage+1} از {Math.max(historyTotal,1)}</span><button className="secondary-btn" disabled={historyPage+1>=historyTotal} onClick={()=>loadHistory(historyPage+1)}>صفحه بعد</button></div></>:<div className="empty-state"><Activity size={26}/><strong>هنوز اجرایی ثبت نشده است</strong><small>پس از ایجاد تیکت منطبق با قوانین، رخدادها اینجا نمایش داده می‌شوند.</small></div>}</section>
 <section className="panel settings-card"><div className="panel-heading"><div><h2>منطق توزیع هوشمند</h2><p>هنگام ثبت تیکت، سیستم از میان کارشناسان فعال تیم مقصد، فرد دارای کمترین تعداد تیکت باز را انتخاب می‌کند.</p></div><Users className="heading-icon"/></div><div className="settings-body"><p>اگر تیم یا کارشناس فعالی پیدا نشود، تیکت بدون ارجاع باقی می‌ماند و رویداد آن در تاریخچه گردش کار ثبت می‌شود.</p><p>تغییر وضعیت تیکت‌ها نیز با ماتریس انتقال مجاز در بک‌اند کنترل می‌شود.</p></div></section>
 </div>;
}

function SlaMonitor({tickets,onOpen}){
 const [rows,setRows]=useState([]); const [policies,setPolicies]=useState([]); const [loading,setLoading]=useState(true); const [error,setError]=useState(''); const [editing,setEditing]=useState(null); const [monitorEnabled,setMonitorEnabled]=useState(true); const [monitorSaving,setMonitorSaving]=useState(false);
 const load=async()=>{setLoading(true);setError('');try{const data=await api.slaStatus();setRows(data||[]);if(tokenStore.getAccess()){try{const [policyRows,monitor]=await Promise.all([api.slaPolicies(),api.slaMonitoring()]);setPolicies(policyRows||[]);setMonitorEnabled(monitor?.enabled!==false);}catch{setPolicies([]);}}}catch(e){setError(e.message||'دریافت وضعیت SLA ناموفق بود.');}finally{setLoading(false);}};
 useEffect(()=>{load();const timer=setInterval(load,60000);return()=>clearInterval(timer);},[]);
 const breached=rows.filter(r=>r.firstResponseState==='BREACHED'||r.resolutionState==='BREACHED').length;
 const warning=rows.filter(r=>r.firstResponseState==='WARNING'||r.resolutionState==='WARNING').length;
 const labelState=s=>s==='BREACHED'?'نقض‌شده':s==='WARNING'?'نزدیک به مهلت':s==='MET'?'انجام‌شده':'در محدوده مجاز';
 const format=d=>d?new Intl.DateTimeFormat('fa-IR',{dateStyle:'short',timeStyle:'short'}).format(new Date(d)):'—';
 const ticketById=id=>tickets.find(t=>String(t.id)===String(id));
 return <div className="sla-page"><div className="stats-grid sla-stats"><article className="stat-card"><div className="stat-icon blue"><Timer size={21}/></div><div className="stat-info"><span>تیکت‌های تحت پایش</span><strong>{rows.length}</strong><small>از داده‌های سرور</small></div></article><article className="stat-card"><div className="stat-icon amber"><AlertCircle size={21}/></div><div className="stat-info"><span>نقض SLA</span><strong>{breached}</strong><small>نیازمند پیگیری</small></div></article><article className="stat-card"><div className="stat-icon violet"><Clock3 size={21}/></div><div className="stat-info"><span>نزدیک مهلت</span><strong>{warning}</strong><small>هشدار خودکار</small></div></article><article className="stat-card"><div className="stat-icon green"><Check size={21}/></div><div className="stat-info"><span>وضعیت پایش</span><strong>{loading?'…':monitorEnabled?'فعال':'متوقف'}</strong><small>پایش زمان‌بندی‌شده</small></div></article></div>
 <section className="panel"><div className="panel-heading"><div><h2>وضعیت SLA تیکت‌ها</h2><p>مهلت پاسخ اولیه و حل براساس اولویت تیکت</p></div><button className="secondary-btn" onClick={load}><RefreshCw size={15}/> بروزرسانی</button></div>{error&&<p className="form-error">{error}</p>}{loading?<div className="empty-state">در حال دریافت اطلاعات SLA…</div>:rows.map(r=>{const t=ticketById(r.ticketId);return <div className="agent-ticket" key={r.ticketId}><div className="agent-ticket-main"><b>{r.title}</b><small>{r.ticketId} · {r.priority}</small></div><span className={`status ${r.firstResponseState==='BREACHED'?'waiting':r.firstResponseState==='MET'?'resolved':'progress'}`}><i/>{`پاسخ: ${labelState(r.firstResponseState)}`}</span><span className={`status ${r.resolutionState==='BREACHED'?'waiting':r.resolutionState==='WARNING'?'progress':'resolved'}`}><i/>{`حل: ${labelState(r.resolutionState)}`}</span><small>مهلت حل: {format(r.resolutionDueAt)}</small>{t&&<button className="outline-btn" onClick={()=>onOpen(t)}>مشاهده</button>}</div>})}{!loading&&!rows.length&&!error&&<div className="empty-state"><Check size={28}/><strong>تیکت فعالی برای پایش وجود ندارد</strong></div>}</section>
 {policies.length>0&&<section className="panel"><div className="panel-heading"><div><h2>سیاست‌های SLA</h2><p>مدت مجاز برحسب دقیقه · قابل ویرایش توسط مدیر</p></div><button className={monitorEnabled?'secondary-btn':'primary-btn'} disabled={monitorSaving} onClick={async()=>{setMonitorSaving(true);try{const result=await api.updateSlaMonitoring(!monitorEnabled);setMonitorEnabled(result.enabled);}catch(e){setError(e.message);}finally{setMonitorSaving(false);}}}>{monitorSaving?'در حال ذخیره…':monitorEnabled?'توقف پایش خودکار':'فعال‌سازی پایش خودکار'}</button></div>{policies.map(p=><div className="agent-ticket" key={p.id}><div className="agent-ticket-main"><b>{p.priority}</b><small>{p.enabled?'فعال':'غیرفعال'}</small></div><span>اولین پاسخ: {p.firstResponseMinutes} دقیقه</span><span>حل: {p.resolutionMinutes} دقیقه</span><span>هشدار: {p.warningBeforeMinutes} دقیقه قبل</span><button className="outline-btn" onClick={()=>setEditing({...p})}>ویرایش</button></div>)}</section>}
 {editing&&<div className="modal-backdrop" onClick={()=>setEditing(null)}><form className="modal-card" onSubmit={async e=>{e.preventDefault();try{await api.updateSlaPolicy(editing.id,{firstResponseMinutes:Number(editing.firstResponseMinutes),resolutionMinutes:Number(editing.resolutionMinutes),warningBeforeMinutes:Number(editing.warningBeforeMinutes),enabled:editing.enabled});setEditing(null);await load();}catch(err){setError(err.message);}}} onClick={e=>e.stopPropagation()}><div className="panel-heading"><h2>ویرایش SLA · {editing.priority}</h2><button type="button" className="icon-btn" onClick={()=>setEditing(null)}><X size={18}/></button></div>{[['firstResponseMinutes','مهلت پاسخ اولیه'],['resolutionMinutes','مهلت حل تیکت'],['warningBeforeMinutes','هشدار قبل از مهلت']].map(([key,label])=><label className="field-label" key={key}>{label}<input type="number" min="0" value={editing[key]} onChange={e=>setEditing(v=>({...v,[key]:e.target.value}))}/></label>)}<label className="checkbox-row"><input type="checkbox" checked={editing.enabled} onChange={e=>setEditing(v=>({...v,enabled:e.target.checked}))}/> سیاست فعال باشد</label><div className="modal-actions"><button className="primary-btn" type="submit">ذخیره تغییرات</button><button className="secondary-btn" type="button" onClick={()=>setEditing(null)}>انصراف</button></div></form></div>}
 </div>;
}

function AgentWorkspace({tickets,onOpen,onStatus}) {
  const queue=tickets.filter(t=>!['حل شده','بسته شده'].includes(t.status)).sort((a,b)=>({'بالا':0,'متوسط':1,'پایین':2}[a.priority]-{'بالا':0,'متوسط':1,'پایین':2}[b.priority]));
  const [filter,setFilter]=useState('همه');
  const visible=queue.filter(t=>filter==='همه'||t.status===filter);
  return <div className="agent-workspace">
    <section className="agent-welcome"><div><span className="agent-kicker"><span className="live-dot"/> میز کار تیم پشتیبانی</span><h2>سلام، وقت رسیدگی به درخواست‌هاست</h2><p>درخواست‌های باز را بررسی و بر اساس اولویت پیگیری کنید.</p></div><div className="agent-welcome-icon"><Headphones size={28}/></div></section>
    <div className="agent-kpis"><div><span>صف فعال</span><b>{queue.length}</b></div><div><span>اولویت بالا</span><b>{queue.filter(t=>t.priority==='بالا').length}</b></div><div><span>منتظر پاسخ</span><b>{queue.filter(t=>t.status==='در انتظار پاسخ').length}</b></div><div><span>حل‌شده امروز</span><b>{tickets.filter(t=>t.status==='حل شده').length}</b></div></div>
    <section className="panel"><div className="panel-heading"><div><h2>صف کاری کارشناسان</h2><p>درخواست‌های نیازمند اقدام</p></div><select className="agent-filter" value={filter} onChange={e=>setFilter(e.target.value)}><option>همه</option>{['جدید','در حال بررسی','در انتظار پاسخ'].map(v=><option key={v}>{v}</option>)}</select></div>
      {visible.map(t=><div className="agent-ticket" key={t.id}><div className="agent-ticket-main"><b>{t.title}</b><small>{t.id} · {t.category} · {t.updated}</small></div><span className={`priority ${(t.priority==='بالا'||t.priority==='فوری')?'high':t.priority==='متوسط'?'medium':'low'}`}><i/>{t.priority}</span><button className="outline-btn" onClick={()=>onOpen(t)}>بررسی تیکت</button><select aria-label="تغییر وضعیت سریع" value={t.status} onChange={e=>onStatus(t.id,e.target.value)}>{['جدید','در حال بررسی','در انتظار پاسخ','حل شده','بسته شده'].map(v=><option key={v}>{v}</option>)}</select></div>)}
      {!visible.length&&<div className="empty-state"><Check size={28}/><strong>درخواستی در این صف وجود ندارد</strong></div>}
    </section>
  </div>;
}

function CustomerPortal({tickets,onCreate,onOpen}) {
  const open=tickets.filter(t=>!['حل شده','بسته شده'].includes(t.status)).length;
  const done=tickets.filter(t=>t.status==='حل شده').length;
  return <div className="customer-portal">
    <section className="portal-welcome"><div><span>پرتال خدمات مشتریان</span><h2>درخواست‌های خود را یکجا مدیریت کنید</h2><p>وضعیت تیکت‌ها را پیگیری کنید یا درخواست تازه‌ای برای تیم پشتیبانی بفرستید.</p><button className="portal-create" onClick={onCreate}><Plus size={17}/> ثبت درخواست جدید</button></div><div className="portal-illustration"><MessageSquare size={48}/></div></section>
    <div className="portal-stats"><div><span>کل درخواست‌ها</span><b>{tickets.length}</b></div><div><span>در حال پیگیری</span><b>{open}</b></div><div><span>حل‌شده</span><b>{done}</b></div></div>
    <section className="panel"><div className="panel-heading"><div><h2>درخواست‌های من</h2><p>برای مشاهده جزئیات روی هر درخواست کلیک کنید.</p></div><span className="knowledge-badge"><Ticket size={15}/> {tickets.length} درخواست</span></div>
      {tickets.map(t=><button className="portal-ticket-row" key={t.id} onClick={()=>onOpen(t)}><span className="portal-ticket-id">{t.id}</span><span className="portal-ticket-title"><b>{t.title}</b><small>{t.date} · {t.category}</small></span><span className={`status ${statusClass(t.status)}`}><i/>{t.status}</span><ChevronLeft size={16}/></button>)}
      {!tickets.length&&<div className="empty-state"><Inbox size={30}/><strong>هنوز درخواستی ثبت نکرده‌اید</strong><span>برای شروع، اولین تیکت خود را ثبت کنید.</span><button className="primary-btn" onClick={onCreate}><Plus size={15}/> ثبت اولین درخواست</button></div>}
    </section>
  </div>;
}

export default App;
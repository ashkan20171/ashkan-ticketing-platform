const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api/v1';
let accessToken = null;
export const tokenStore = {
 getAccess: () => accessToken,
 getRefresh: () => null,
 save: (tokens) => { accessToken = tokens?.accessToken || null; },
 clear: () => { accessToken = null; }
};
async function rawRequest(path, options = {}) {
 const headers = new Headers(options.headers || {});
 if (!(options.body instanceof FormData) && options.body !== undefined) headers.set('Content-Type','application/json');
 headers.set('Accept','application/json');
 if (accessToken) headers.set('Authorization',`Bearer ${accessToken}`);
 return fetch(`${API_BASE}${path}`,{...options,headers,credentials:'include'});
}
async function refreshAccessToken() {
 const response=await fetch(`${API_BASE}/auth/refresh`,{method:'POST',headers:{'Accept':'application/json'},credentials:'include'});
 if(!response.ok)return false;
 const payload=await response.json(); tokenStore.save(payload.data); return Boolean(accessToken);
}
async function request(path,options={},retry=true) {
 const response=await rawRequest(path,options);
 if(response.status===401 && retry && !path.includes('/auth/')) {
  if(await refreshAccessToken())return request(path,options,false);
  tokenStore.clear(); window.dispatchEvent(new Event('ashkan:unauthorized'));
 }
 const raw=await response.text(); let payload={};
 try{payload=raw?JSON.parse(raw):{};}catch{payload={error:{message:raw}};}
 if(!response.ok)throw new Error(payload?.error?.message||`خطای سرور (${response.status})`);
 return payload.data;
}
export const api = {
 bootstrapAuth:refreshAccessToken,
 login:(email,password)=>request('/auth/login',{method:'POST',body:JSON.stringify({email,password})},false),
 register:(fullName,email,password)=>request('/auth/register',{method:'POST',body:JSON.stringify({fullName,email,password})},false),
 me:()=>request('/auth/me'),
 logout:async()=>{try{await request('/auth/logout',{method:'POST',body:'{}'},false);}finally{tokenStore.clear();}},
 revokeAllSessions:()=>request('/auth/sessions/revoke-all',{method:'POST',body:'{}'}),
 sessions:()=>request('/auth/sessions'),
 revokeSession:id=>request(`/auth/sessions/${encodeURIComponent(id)}`,{method:'DELETE'}),
 securityEvents:()=>request('/auth/security-events'),
 adminSecuritySummary:()=>request('/admin/security/summary'),
 adminSecurityEvents:(params={})=>request(`/admin/security/events?${new URLSearchParams(params)}`),
 adminLockedAccounts:()=>request('/admin/security/locked-accounts'),
 adminUnlockAccount:id=>request(`/admin/security/users/${encodeURIComponent(id)}/unlock`,{method:'POST',body:'{}'}),
 changePassword:(currentPassword,newPassword)=>request('/auth/change-password',{method:'POST',body:JSON.stringify({currentPassword,newPassword})}),
 forgotPassword:email=>request('/auth/forgot-password',{method:'POST',body:JSON.stringify({email})},false),
 resetPassword:(token,newPassword)=>request('/auth/reset-password',{method:'POST',body:JSON.stringify({token,newPassword})},false),
 tickets:(params={})=>request(`/tickets?${new URLSearchParams(params)}`),
 createTicket:body=>request('/tickets',{method:'POST',body:JSON.stringify(body)}),
 updateTicket:(id,body)=>request(`/tickets/${encodeURIComponent(id)}`,{method:'PATCH',body:JSON.stringify(body)}),
 assignTicket:(id,assigneeId)=>request(`/tickets/${encodeURIComponent(id)}/assignee`,{method:'PUT',body:JSON.stringify({assigneeId})}),
 messages:id=>request(`/tickets/${encodeURIComponent(id)}/messages`),
 addMessage:(id,body)=>request(`/tickets/${encodeURIComponent(id)}/messages`,{method:'POST',body:JSON.stringify({body})}),
 upload:(id,file)=>{const form=new FormData();form.append('file',file);return request(`/tickets/${encodeURIComponent(id)}/attachments`,{method:'POST',body:form});},
 attachments:id=>request(`/tickets/${encodeURIComponent(id)}/attachments`),
 downloadAttachment:async(ticketId,attachmentId,fileName)=>{
  const headers=new Headers();if(accessToken)headers.set('Authorization',`Bearer ${accessToken}`);
  const response=await fetch(`${API_BASE}/tickets/${encodeURIComponent(ticketId)}/attachments/${encodeURIComponent(attachmentId)}/download`,{headers,credentials:'include'});
  if(!response.ok)throw new Error('دریافت فایل انجام نشد.');
  const blob=await response.blob();const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=fileName||'attachment';a.click();URL.revokeObjectURL(url);
 },
 notifications:params=>request(`/notifications?${new URLSearchParams(params||{})}`),
 unreadCount:()=>request('/notifications/unread-count'),
 markNotificationRead:id=>request(`/notifications/${encodeURIComponent(id)}/read`,{method:'PATCH'}),
 markAllNotificationsRead:()=>request('/notifications/read-all',{method:'POST'}),
 dashboard:(from,to)=>request(`/reports/dashboard?${new URLSearchParams({from,to})}`),
 exportReportCsv:async(from,to)=>{const response=await rawRequest(`/reports/tickets.csv?${new URLSearchParams({from,to})}`);if(!response.ok)throw new Error('دریافت خروجی گزارش ناموفق بود.');return response.blob();},
 exportReportFile:async(format,params)=>{const response=await rawRequest(`/reports/tickets.${format}?${new URLSearchParams(Object.fromEntries(Object.entries(params).filter(([,v])=>v!==undefined&&v!==null&&v!=='')))}`);if(!response.ok)throw new Error('ساخت فایل گزارش ناموفق بود.');return response.blob();},
 reportSchedules:()=>request('/reports/schedules'),
 createReportSchedule:body=>request('/reports/schedules',{method:'POST',body:JSON.stringify(body)}),
 toggleReportSchedule:(id,enabled)=>request(`/reports/schedules/${encodeURIComponent(id)}`,{method:'PATCH',body:JSON.stringify({enabled})}),
 deleteReportSchedule:id=>request(`/reports/schedules/${encodeURIComponent(id)}`,{method:'DELETE'}),
 reportArchives:()=>request('/reports/archives'),
 reportDeliveryAttempts:(page=0,size=25)=>request(`/reports/operations/deliveries?${new URLSearchParams({page,size})}`),
 reportOperationsSummary:()=>request('/reports/operations/summary'),
 downloadReportArchive:async id=>{const response=await rawRequest(`/reports/archives/${encodeURIComponent(id)}.csv`);if(!response.ok)throw new Error('دریافت گزارش آرشیوشده ناموفق بود.');return response.blob();},
 users:()=>request('/users/agents'),adminUsers:()=>request('/users'),
 createUser:body=>request('/users',{method:'POST',body:JSON.stringify(body)}),
 updateUser:(id,body)=>request(`/users/${encodeURIComponent(id)}`,{method:'PATCH',body:JSON.stringify(body)}),
 userAudit:id=>request(`/users/${encodeURIComponent(id)}/audit`),
 permissions:()=>request('/users/permissions'),
 slaStatus:()=>request('/sla/status'),slaPolicies:()=>request('/sla/policies'),slaMonitoring:()=>request('/sla/monitoring'),updateSlaMonitoring:enabled=>request('/sla/monitoring',{method:'PUT',body:JSON.stringify({enabled})}),
 updateSlaPolicy:(id,body)=>request(`/sla/policies/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(body)}),
 teams:()=>request('/teams'),createTeam:body=>request('/teams',{method:'POST',body:JSON.stringify(body)}),
 updateTeam:(id,body)=>request(`/teams/${encodeURIComponent(id)}`,{method:'PATCH',body:JSON.stringify(body)}),
 deleteTeam:id=>request(`/teams/${encodeURIComponent(id)}`,{method:'DELETE'}),
 addTeamMember:(teamId,userId)=>request(`/teams/${encodeURIComponent(teamId)}/members/${encodeURIComponent(userId)}`,{method:'PUT'}),
 removeTeamMember:(teamId,userId)=>request(`/teams/${encodeURIComponent(teamId)}/members/${encodeURIComponent(userId)}`,{method:'DELETE'}),
 workflowRules:()=>request('/workflow/rules'),
 createWorkflowRule:body=>request('/workflow/rules',{method:'POST',body:JSON.stringify(body)}),
 updateWorkflowRule:(id,body)=>request(`/workflow/rules/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(body)}),
 deleteWorkflowRule:id=>request(`/workflow/rules/${encodeURIComponent(id)}`,{method:'DELETE'}),
 workflowHistory:ticketId=>request(`/workflow/tickets/${encodeURIComponent(ticketId)}/history`),
 workflowExecutions:(params={})=>request(`/workflow/executions?${new URLSearchParams(params)}`)
};

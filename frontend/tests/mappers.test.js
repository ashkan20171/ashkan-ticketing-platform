import test from 'node:test';
import assert from 'node:assert/strict';
import { fromApiTicket, toApiStatus, toApiPriority, toApiCategory, toApiTicketInput } from '../src/api/mappers.js';

test('maps backend ticket enums to Persian UI values',()=>{
 const t=fromApiTicket({id:'abc',title:'Test',description:'Description',category:'TECHNICAL',status:'IN_PROGRESS',priority:'URGENT',requester:{id:'u1',displayName:'Customer'},assignee:null,createdAt:'2026-12-27T10:00:00Z',updatedAt:'2026-12-27T11:00:00Z'});
 assert.equal(t.status,'در حال بررسی'); assert.equal(t.priority,'فوری'); assert.equal(t.requester,'Customer');
});
test('maps Persian form values to backend enums',()=>{
 assert.equal(toApiStatus('حل شده'),'RESOLVED'); assert.equal(toApiPriority('بالا'),'HIGH'); assert.equal(toApiCategory('فنی'),'TECHNICAL');
});
test('creates backend ticket payload without UI-only fields',()=>{
 const p=toApiTicketInput({title:'Example',description:'A detailed description',category:'فنی',priority:'بالا',dueDate:''});
 assert.deepEqual(p,{title:'Example',description:'A detailed description',category:'TECHNICAL',priority:'HIGH',dueAt:null});
});

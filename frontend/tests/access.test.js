import test from 'node:test';
import assert from 'node:assert/strict';
import { canManageUsers, canWorkTickets, visibleNavigation } from '../src/utils/access.js';
test('only admins can manage users',()=>{assert.equal(canManageUsers({role:'ADMIN'}),true);assert.equal(canManageUsers({role:'AGENT'}),false);assert.equal(canManageUsers({role:'CUSTOMER'}),false);});
test('only staff can work tickets',()=>{assert.equal(canWorkTickets({role:'ADMIN'}),true);assert.equal(canWorkTickets({role:'AGENT'}),true);assert.equal(canWorkTickets({role:'CUSTOMER'}),false);});
test('user navigation is hidden from non-admin roles',()=>{const items=[{id:'dashboard'},{id:'users'}];assert.deepEqual(visibleNavigation(items,{role:'AGENT'}),[{id:'dashboard'}]);assert.equal(visibleNavigation(items,{role:'ADMIN'}).length,2);});

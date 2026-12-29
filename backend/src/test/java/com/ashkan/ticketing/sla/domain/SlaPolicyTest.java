package com.ashkan.ticketing.sla.domain;
import com.ashkan.ticketing.ticket.domain.TicketPriority;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SlaPolicyTest {
 @Test void policyStoresConfiguredTargets(){SlaPolicy p=new SlaPolicy(TicketPriority.URGENT,15,240,5,true);assertEquals(TicketPriority.URGENT,p.getPriority());assertEquals(15,p.getFirstResponseMinutes());assertEquals(240,p.getResolutionMinutes());assertTrue(p.isEnabled());}
 @Test void policyCanBeDisabledAndUpdated(){SlaPolicy p=new SlaPolicy(TicketPriority.LOW,480,2880,120,true);p.update(600,3000,180,false);assertEquals(600,p.getFirstResponseMinutes());assertEquals(3000,p.getResolutionMinutes());assertFalse(p.isEnabled());}
}

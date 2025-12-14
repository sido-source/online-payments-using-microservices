package org.payment.processor.adyen.orchestrator;

import java.util.LinkedList;
import java.util.List;

// No business logic here
// Only append style of events using linkedList
public class PaymentHistory {
    private final LinkedList<PaymentDomainEvent> domainEventList;
    private final LinkedList<PspEvent> pspEventList;
    
    public PaymentHistory() {
        this.domainEventList = new LinkedList<>();
        this.pspEventList = new LinkedList<>();
    }
    
    public void appendDomainEvent(PaymentDomainEvent event) {
        domainEventList.add(event);
    }
    
    public void appendPspEvent(PspEvent event) {
        pspEventList.add(event);
    }
    
    public List<PaymentDomainEvent> getDomainEvents() {
        return List.copyOf(domainEventList);
    }
    
    public List<PspEvent> getPspEvents() {
        return List.copyOf(pspEventList);
    }
    
    public PaymentDomainEvent getLastDomainEvent() {
        return domainEventList.isEmpty() ? null : domainEventList.getLast();
    }
    
    public PspEvent getLastPspEvent() {
        return pspEventList.isEmpty() ? null : pspEventList.getLast();
    }
}

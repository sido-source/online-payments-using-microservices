package org.payment.router.domain;

/**
 * Level 2: Router Status
 * 
 * Audience: Developers, Operations
 * 
 * Represents the technical routing status - distinct from business payment status.
 * Focuses on whether routing decision was made and request was forwarded.
 */
public enum RouterStatus {
    
    /**
     * Routing process started - analyzing request
     * Technical: "Router received request, determining destination"
     */
    STARTED,
    
    /**
     * Routing decision made, analyzing PSP availability
     * Technical: "PSP selected, checking availability"
     */
    PSP_SELECTED,
    
    /**
     * Request forwarded to PSP processor
     * Technical: "Request sent to processor orchestrator"
     */
    FORWARDED,
    
    /**
     * Response received from PSP processor
     * Technical: "Received response from processor"
     */
    RESPONSE_RECEIVED,
    
    /**
     * Routing failed - no suitable PSP found
     * Technical: "No available PSP for this request"
     */
    NO_ROUTE_AVAILABLE,
    
    /**
     * Routing failed - technical error
     * Technical: "Routing failed due to technical error"
     */
    ROUTING_FAILED,
    
    /**
     * PSP processor not responding
     * Technical: "Processor timeout - no response"
     */
    PROCESSOR_TIMEOUT;
    
    public boolean isTerminal() {
        return this == RESPONSE_RECEIVED ||
               this == NO_ROUTE_AVAILABLE ||
               this == ROUTING_FAILED ||
               this == PROCESSOR_TIMEOUT;
    }
    
    public boolean isSuccess() {
        return this == RESPONSE_RECEIVED;
    }
    
    public boolean canRetryRouting() {
        return this == PROCESSOR_TIMEOUT ||
               this == ROUTING_FAILED;
    }
}

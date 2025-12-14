package org.payment.router.domain;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Level 2: Payment Router
 * 
 * Responsibility: Route payment requests to appropriate PSP processor
 * 
 * Key concerns:
 * - PSP selection based on business rules
 * - Availability checking
 * - Request forwarding
 * - Response handling
 * 
 * Does NOT:
 * - Make PSP API calls
 * - Interpret PSP responses (just forwards them)
 * - Handle retries (orchestrator's job)
 * - Validate authorization (Level 1's job)
 */
public class Router {
    
    private final String routerId;
    private RouterStatus status;
    
    // Routing configuration
    private final Map<String, ProcessorConfig> routingMap;
    
    // Selected processor
    private String selectedProcessorCode;
    private RoutingDecision routingDecision;
    
    // Timing
    private Instant routingStartedAt;
    private Instant routingCompletedAt;
    
    // Routing history
    private final RouterHistory history;
    
    public Router() {
        this.routerId = java.util.UUID.randomUUID().toString();
        this.routingMap = new HashMap<>();
        this.status = RouterStatus.STARTED;
        this.history = new RouterHistory();
        this.routingStartedAt = Instant.now();
        
        recordEvent(RouterEventType.ROUTING_STARTED, "Router initialized");
    }
    
    /**
     * Make routing decision based on business rules
     */
    public void selectProcessor(RoutingContext context) {
        if (status != RouterStatus.STARTED) {
            throw new IllegalStateException("Cannot select processor - routing already in progress");
        }
        
        recordEvent(RouterEventType.PSP_SELECTION_STARTED, "Analyzing routing context");
        
        // Business routing logic here
        // For now, simple selection
        this.selectedProcessorCode = determineProcessor(context);
        
        if (selectedProcessorCode == null) {
            this.status = RouterStatus.NO_ROUTE_AVAILABLE;
            recordEvent(RouterEventType.NO_ROUTE_FOUND, 
                "No suitable PSP processor found for this request");
            return;
        }
        
        this.routingDecision = RoutingDecision.of(
            selectedProcessorCode,
            "Selected based on business rules",
            context
        );
        
        this.status = RouterStatus.PSP_SELECTED;
        recordEvent(RouterEventType.PSP_SELECTED, 
            String.format("Selected processor: %s", selectedProcessorCode));
    }
    
    /**
     * Forward request to selected processor
     */
    public void forwardToProcessor() {
        if (status != RouterStatus.PSP_SELECTED) {
            throw new IllegalStateException("Cannot forward - PSP not selected");
        }
        
        if (selectedProcessorCode == null) {
            throw new IllegalStateException("No processor selected");
        }
        
        this.status = RouterStatus.FORWARDED;
        recordEvent(RouterEventType.REQUEST_FORWARDED, 
            String.format("Request forwarded to processor: %s", selectedProcessorCode));
    }
    
    /**
     * Handle response from processor
     */
    public void receiveResponse(ProcessorResponse response) {
        if (status != RouterStatus.FORWARDED) {
            throw new IllegalStateException("Cannot receive response - request not forwarded");
        }
        
        if (response == null) {
            throw new IllegalArgumentException("Response cannot be null");
        }
        
        this.status = RouterStatus.RESPONSE_RECEIVED;
        this.routingCompletedAt = Instant.now();
        
        recordEvent(RouterEventType.RESPONSE_RECEIVED, 
            String.format("Response received from processor: %s", selectedProcessorCode));
    }
    
    /**
     * Handle processor timeout
     */
    public void markProcessorTimeout() {
        if (status != RouterStatus.FORWARDED) {
            throw new IllegalStateException("Cannot timeout - request not forwarded");
        }
        
        this.status = RouterStatus.PROCESSOR_TIMEOUT;
        this.routingCompletedAt = Instant.now();
        
        recordEvent(RouterEventType.PROCESSOR_TIMEOUT, 
            String.format("Processor timeout: %s", selectedProcessorCode));
    }
    
    /**
     * Handle routing failure
     */
    public void markRoutingFailed(String reason) {
        this.status = RouterStatus.ROUTING_FAILED;
        this.routingCompletedAt = Instant.now();
        
        recordEvent(RouterEventType.ROUTING_FAILED, 
            String.format("Routing failed: %s", reason));
    }
    
    /**
     * Register processor configuration
     */
    public void registerProcessor(String code, ProcessorConfig config) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("Processor code cannot be blank");
        }
        if (config == null) {
            throw new IllegalArgumentException("Processor config cannot be null");
        }
        
        routingMap.put(code, config);
        
        recordEvent(RouterEventType.PROCESSOR_REGISTERED, 
            String.format("Processor registered: %s", code));
    }
    
    /**
     * Business routing logic - simplified version
     */
    private String determineProcessor(RoutingContext context) {
        // Priority 1: Check country-specific routing
        String countryProcessor = routingMap.entrySet().stream()
            .filter(entry -> entry.getValue().supportsCountry(context.country()))
            .filter(entry -> entry.getValue().supportsPaymentMethod(context.paymentMethod()))
            .filter(entry -> entry.getValue().isAvailable())
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
        
        if (countryProcessor != null) {
            return countryProcessor;
        }
        
        // Priority 2: Default processor
        return routingMap.entrySet().stream()
            .filter(entry -> entry.getValue().isDefault())
            .filter(entry -> entry.getValue().isAvailable())
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
    }
    
    private void recordEvent(RouterEventType eventType, String description) {
        RouterEvent event = RouterEvent.of(routerId, eventType, description);
        history.appendEvent(event);
    }
    
    // Query methods
    
    public boolean isRoutingComplete() {
        return status.isTerminal();
    }
    
    public boolean isSuccessful() {
        return status == RouterStatus.RESPONSE_RECEIVED;
    }
    
    public boolean canRetry() {
        return status.canRetryRouting();
    }
    
    // Getters
    
    public String getRouterId() {
        return routerId;
    }
    
    public RouterStatus getStatus() {
        return status;
    }
    
    public String getSelectedProcessorCode() {
        return selectedProcessorCode;
    }
    
    public RoutingDecision getRoutingDecision() {
        return routingDecision;
    }
    
    public RouterHistory getHistory() {
        return history;
    }
    
    public Instant getRoutingStartedAt() {
        return routingStartedAt;
    }
    
    public Instant getRoutingCompletedAt() {
        return routingCompletedAt;
    }
}

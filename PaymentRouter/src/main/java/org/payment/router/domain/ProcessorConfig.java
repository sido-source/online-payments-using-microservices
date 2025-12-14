package org.payment.router.domain;

import java.util.HashSet;
import java.util.Set;

/**
 * Processor configuration for routing
 */
public class ProcessorConfig {
    private final String processorCode;
    private final String processorName;
    private final boolean isDefault;
    private boolean isAvailable;
    
    private final Set<String> supportedCountries;
    private final Set<String> supportedPaymentMethods;
    
    private int priority;
    
    public ProcessorConfig(String processorCode, String processorName, boolean isDefault) {
        if (processorCode == null || processorCode.isBlank()) {
            throw new IllegalArgumentException("Processor code cannot be blank");
        }
        if (processorName == null || processorName.isBlank()) {
            throw new IllegalArgumentException("Processor name cannot be blank");
        }
        
        this.processorCode = processorCode;
        this.processorName = processorName;
        this.isDefault = isDefault;
        this.isAvailable = true;
        this.supportedCountries = new HashSet<>();
        this.supportedPaymentMethods = new HashSet<>();
        this.priority = 0;
    }
    
    public void addSupportedCountry(String countryCode) {
        supportedCountries.add(countryCode);
    }
    
    public void addSupportedPaymentMethod(String paymentMethod) {
        supportedPaymentMethods.add(paymentMethod);
    }
    
    public void setAvailability(boolean available) {
        this.isAvailable = available;
    }
    
    public void setPriority(int priority) {
        this.priority = priority;
    }
    
    public boolean supportsCountry(String countryCode) {
        return supportedCountries.isEmpty() || supportedCountries.contains(countryCode);
    }
    
    public boolean supportsPaymentMethod(String paymentMethod) {
        return supportedPaymentMethods.isEmpty() || supportedPaymentMethods.contains(paymentMethod);
    }
    
    public String getProcessorCode() {
        return processorCode;
    }
    
    public String getProcessorName() {
        return processorName;
    }
    
    public boolean isDefault() {
        return isDefault;
    }
    
    public boolean isAvailable() {
        return isAvailable;
    }
    
    public int getPriority() {
        return priority;
    }
}

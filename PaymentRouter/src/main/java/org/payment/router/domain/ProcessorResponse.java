package org.payment.router.domain;

/**
 * Response from processor - simplified
 */
public record ProcessorResponse(
    String processorCode,
    boolean success,
    String status,
    String message
) {
    
    public ProcessorResponse {
        if (processorCode == null || processorCode.isBlank()) {
            throw new IllegalArgumentException("Processor code cannot be blank");
        }
    }
    
    public static ProcessorResponse success(String processorCode, String status) {
        return new ProcessorResponse(processorCode, true, status, "Success");
    }
    
    public static ProcessorResponse failure(String processorCode, String status, String message) {
        return new ProcessorResponse(processorCode, false, status, message);
    }
}

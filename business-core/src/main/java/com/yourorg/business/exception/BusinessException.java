package com.yourorg.business.exception;

/**
 * Business exception (CORBA-free).
 * Used by business layer to signal errors.
 */
public class BusinessException extends Exception {
    
    private static final long serialVersionUID = 1L;
    
    private final int errorCode;
    
    public BusinessException(String message) {
        this(message, 0);
    }
    
    public BusinessException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public BusinessException(String message, Throwable cause) {
        this(message, 0, cause);
    }
    
    public BusinessException(String message, int errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public int getErrorCode() {
        return errorCode;
    }
}

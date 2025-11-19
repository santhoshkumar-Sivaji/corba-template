package com.yourorg.business.ports;

import com.yourorg.business.dto.LifeDto;
import com.yourorg.business.exception.BusinessException;

/**
 * Port (interface) for Life service operations.
 * Implemented by business service, called by CORBA adapters/servants.
 * 
 * This is the contract between business logic and CORBA adapters.
 * NO CORBA types allowed in this interface.
 */
public interface LifeServicePort {
    
    /**
     * Get life information by ID.
     * 
     * @param id the life ID
     * @return LifeDto containing life information
     * @throws BusinessException if operation fails
     */
    LifeDto getLifeInfo(String id) throws BusinessException;
    
    /**
     * Create new life entry.
     * 
     * @param lifeDto the life information
     * @return the created life ID
     * @throws BusinessException if operation fails
     */
    String createLife(LifeDto lifeDto) throws BusinessException;
    
    /**
     * Update existing life entry.
     * 
     * @param lifeDto the updated life information
     * @throws BusinessException if operation fails
     */
    void updateLife(LifeDto lifeDto) throws BusinessException;
    
    /**
     * Check if service is available.
     * 
     * @return true if service is available
     */
    boolean ping();
}

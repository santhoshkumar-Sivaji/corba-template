package com.yourorg.business.service;

import com.yourorg.business.dto.LifeDto;
import com.yourorg.business.exception.BusinessException;
import com.yourorg.business.ports.LifeServicePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Business service implementation (CORBA-free).
 * Contains pure domain logic with NO CORBA dependencies.
 */
@Service
public class LifeServiceImpl implements LifeServicePort {
    
    private static final Logger logger = LoggerFactory.getLogger(LifeServiceImpl.class);
    
    // Simple in-memory storage for demo
    private final Map<String, LifeDto> storage = new ConcurrentHashMap<>();
    
    @Override
    public LifeDto getLifeInfo(String id) throws BusinessException {
        logger.debug("Getting life info for id: {}", id);
        
        if (id == null || id.trim().isEmpty()) {
            throw new BusinessException("ID cannot be null or empty", 400);
        }
        
        LifeDto dto = storage.get(id);
        if (dto == null) {
            throw new BusinessException("Life not found: " + id, 404);
        }
        
        logger.info("Retrieved life info: {}", dto);
        return dto;
    }
    
    @Override
    public String createLife(LifeDto lifeDto) throws BusinessException {
        logger.debug("Creating life: {}", lifeDto);
        
        if (lifeDto == null) {
            throw new BusinessException("LifeDto cannot be null", 400);
        }
        
        // Generate ID if not provided
        String id = lifeDto.getId();
        if (id == null || id.trim().isEmpty()) {
            id = UUID.randomUUID().toString();
            lifeDto.setId(id);
        }
        
        // Check if already exists
        if (storage.containsKey(id)) {
            throw new BusinessException("Life already exists: " + id, 409);
        }
        
        storage.put(id, lifeDto);
        logger.info("Created life with id: {}", id);
        
        return id;
    }
    
    @Override
    public void updateLife(LifeDto lifeDto) throws BusinessException {
        logger.debug("Updating life: {}", lifeDto);
        
        if (lifeDto == null || lifeDto.getId() == null) {
            throw new BusinessException("LifeDto and ID cannot be null", 400);
        }
        
        String id = lifeDto.getId();
        if (!storage.containsKey(id)) {
            throw new BusinessException("Life not found: " + id, 404);
        }
        
        storage.put(id, lifeDto);
        logger.info("Updated life: {}", id);
    }
    
    @Override
    public boolean ping() {
        logger.debug("Ping requested");
        return true;
    }
}

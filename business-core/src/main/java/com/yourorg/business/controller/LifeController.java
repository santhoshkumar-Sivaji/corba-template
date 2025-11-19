package com.yourorg.business.controller;

import com.yourorg.business.dto.LifeDto;
import com.yourorg.business.exception.BusinessException;
import com.yourorg.business.ports.LifeServicePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for Life service (optional, if REST API is needed).
 * Demonstrates that business-core can be used via REST or CORBA.
 */
@RestController
@RequestMapping("/api/life")
public class LifeController {
    
    private static final Logger logger = LoggerFactory.getLogger(LifeController.class);
    
    private final LifeServicePort lifeService;
    
    @Autowired
    public LifeController(LifeServicePort lifeService) {
        this.lifeService = lifeService;
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<LifeDto> getLifeInfo(@PathVariable String id) {
        try {
            LifeDto dto = lifeService.getLifeInfo(id);
            return ResponseEntity.ok(dto);
        } catch (BusinessException e) {
            logger.error("Error getting life info", e);
            return ResponseEntity.status(e.getErrorCode() > 0 ? e.getErrorCode() : 500).build();
        }
    }
    
    @PostMapping
    public ResponseEntity<String> createLife(@RequestBody LifeDto lifeDto) {
        try {
            String id = lifeService.createLife(lifeDto);
            return ResponseEntity.status(HttpStatus.CREATED).body(id);
        } catch (BusinessException e) {
            logger.error("Error creating life", e);
            return ResponseEntity.status(e.getErrorCode() > 0 ? e.getErrorCode() : 500).build();
        }
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<Void> updateLife(@PathVariable String id, @RequestBody LifeDto lifeDto) {
        try {
            lifeDto.setId(id);
            lifeService.updateLife(lifeDto);
            return ResponseEntity.ok().build();
        } catch (BusinessException e) {
            logger.error("Error updating life", e);
            return ResponseEntity.status(e.getErrorCode() > 0 ? e.getErrorCode() : 500).build();
        }
    }
    
    @GetMapping("/ping")
    public ResponseEntity<Boolean> ping() {
        boolean result = lifeService.ping();
        return ResponseEntity.ok(result);
    }
}

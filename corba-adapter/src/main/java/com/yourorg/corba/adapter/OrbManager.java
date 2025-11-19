package com.yourorg.corba.adapter;

import org.omg.CORBA.ORB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.Properties;

/**
 * OrbManager manages the ORB lifecycle as a Spring singleton.
 * Uses VendorAdapter to abstract vendor-specific initialization.
 */
@Component
public class OrbManager {
    
    private static final Logger logger = LoggerFactory.getLogger(OrbManager.class);
    
    private final VendorAdapter vendorAdapter;
    private ORB orb;
    
    @Value("${corba.orb.initial-host:localhost}")
    private String initialHost;
    
    @Value("${corba.orb.initial-port:900}")
    private int initialPort;
    
    @Autowired
    public OrbManager(VendorAdapter vendorAdapter) {
        this.vendorAdapter = vendorAdapter;
        logger.info("OrbManager created with vendor: {}", vendorAdapter.getVendorName());
    }
    
    @PostConstruct
    public void initialize() {
        logger.info("Initializing ORB with vendor: {}", vendorAdapter.getVendorName());
        
        Properties props = new Properties();
        props.setProperty("org.omg.CORBA.ORBInitialHost", initialHost);
        props.setProperty("org.omg.CORBA.ORBInitialPort", String.valueOf(initialPort));
        
        this.orb = vendorAdapter.initOrb(new String[0], props);
        logger.info("ORB initialized successfully");
    }
    
    @PreDestroy
    public void shutdown() {
        logger.info("Shutting down ORB...");
        vendorAdapter.shutdown(orb);
    }
    
    /**
     * Get the managed ORB instance.
     * 
     * @return the ORB instance
     * @throws IllegalStateException if ORB is not initialized
     */
    public ORB getOrb() {
        if (orb == null) {
            throw new IllegalStateException("ORB not initialized");
        }
        return orb;
    }
    
    /**
     * Get the active vendor adapter.
     * 
     * @return the vendor adapter
     */
    public VendorAdapter getVendorAdapter() {
        return vendorAdapter;
    }
    
    /**
     * Check if ORB is initialized.
     * 
     * @return true if initialized
     */
    public boolean isInitialized() {
        return orb != null;
    }
}

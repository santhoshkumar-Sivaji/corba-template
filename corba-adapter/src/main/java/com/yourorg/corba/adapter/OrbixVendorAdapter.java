package com.yourorg.corba.adapter;

import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * Orbix vendor adapter implementation (Fallback/Optional).
 * Handles Orbix-specific ORB initialization and configuration.
 * 
 * Note: This is a placeholder. Add actual Orbix dependencies and 
 * configuration when/if management decides to use Orbix.
 */
@Component
@Profile("orbix")
public class OrbixVendorAdapter implements VendorAdapter {
    
    private static final Logger logger = LoggerFactory.getLogger(OrbixVendorAdapter.class);
    
    @Override
    public ORB initOrb(String[] args, Properties properties) {
        logger.info("Initializing Orbix ORB...");
        
        // Orbix-specific properties
        Properties orbixProps = new Properties();
        if (properties != null) {
            orbixProps.putAll(properties);
        }
        
        // TODO: Add Orbix-specific ORB class and properties
        // orbixProps.putIfAbsent("org.omg.CORBA.ORBClass", "com.iona.corba.art.artimpl.ORBImpl");
        // orbixProps.putIfAbsent("org.omg.CORBA.ORBSingletonClass", "com.iona.corba.art.artimpl.ORBSingleton");
        
        logger.warn("Orbix adapter is not fully implemented. Using standard ORB.init()");
        ORB orb = ORB.init(args, orbixProps);
        logger.info("Orbix ORB initialized");
        
        return orb;
    }
    
    @Override
    public String getVendorName() {
        return "Orbix";
    }
    
    @Override
    public org.omg.CORBA.Object resolveInitialReference(ORB orb, String serviceName) throws InvalidName {
        logger.debug("Resolving initial reference for: {} (Orbix)", serviceName);
        // TODO: Add Orbix-specific resolution logic if needed
        return orb.resolve_initial_references(serviceName);
    }
    
    @Override
    public void shutdown(ORB orb) {
        if (orb != null) {
            logger.info("Shutting down Orbix ORB...");
            try {
                orb.shutdown(true);
                orb.destroy();
                logger.info("Orbix ORB shutdown complete");
            } catch (Exception e) {
                logger.error("Error shutting down Orbix ORB", e);
            }
        }
    }
}

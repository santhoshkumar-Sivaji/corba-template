package com.yourorg.corba.adapter;

import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Properties;

/**
 * JacORB vendor adapter implementation (Primary).
 * Handles JacORB-specific ORB initialization and configuration.
 */
@Component
@Profile("jacorb")
public class JacorbVendorAdapter implements VendorAdapter {
    
    private static final Logger logger = LoggerFactory.getLogger(JacorbVendorAdapter.class);
    
    @Override
    public ORB initOrb(String[] args, Properties properties) {
        logger.info("Initializing JacORB ORB...");
        
        // JacORB-specific properties
        Properties jacorbProps = new Properties();
        if (properties != null) {
            jacorbProps.putAll(properties);
        }
        
        // Set JacORB defaults if not provided
        jacorbProps.putIfAbsent("org.omg.CORBA.ORBClass", "org.jacorb.orb.ORB");
        jacorbProps.putIfAbsent("org.omg.CORBA.ORBSingletonClass", "org.jacorb.orb.ORBSingleton");
        jacorbProps.putIfAbsent("jacorb.log.default.verbosity", "3");
        
        ORB orb = ORB.init(args, jacorbProps);
        logger.info("JacORB ORB initialized successfully");
        
        return orb;
    }
    
    @Override
    public String getVendorName() {
        return "JacORB";
    }
    
    @Override
    public org.omg.CORBA.Object resolveInitialReference(ORB orb, String serviceName) throws InvalidName {
        logger.debug("Resolving initial reference for: {}", serviceName);
        return orb.resolve_initial_references(serviceName);
    }
    
    @Override
    public void shutdown(ORB orb) {
        if (orb != null) {
            logger.info("Shutting down JacORB ORB...");
            try {
                orb.shutdown(true);
                orb.destroy();
                logger.info("JacORB ORB shutdown complete");
            } catch (Exception e) {
                logger.error("Error shutting down JacORB ORB", e);
            }
        }
    }
}

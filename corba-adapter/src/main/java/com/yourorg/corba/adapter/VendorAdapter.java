package com.yourorg.corba.adapter;

import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;

/**
 * Vendor adapter interface to abstract ORB-specific initialization.
 * Implementations handle JacORB vs Orbix differences.
 */
public interface VendorAdapter {
    
    /**
     * Initialize the ORB with vendor-specific properties.
     * 
     * @param args command-line arguments (can be empty)
     * @param properties vendor-specific properties
     * @return initialized ORB instance
     */
    ORB initOrb(String[] args, java.util.Properties properties);
    
    /**
     * Get vendor name for logging/diagnostics.
     * 
     * @return vendor name (e.g., "JacORB", "Orbix")
     */
    String getVendorName();
    
    /**
     * Resolve initial reference with vendor-specific handling.
     * 
     * @param orb the ORB instance
     * @param serviceName service name (e.g., "NameService")
     * @return resolved object reference
     * @throws InvalidName if service name is invalid
     */
    org.omg.CORBA.Object resolveInitialReference(ORB orb, String serviceName) throws InvalidName;
    
    /**
     * Shutdown hook with vendor-specific cleanup.
     * 
     * @param orb the ORB instance to shutdown
     */
    void shutdown(ORB orb);
}

package com.yourorg.corba.server;

import com.yourorg.corba.adapter.NameServiceClient;
import com.yourorg.corba.adapter.OrbManager;
import org.omg.CORBA.ORB;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;

/**
 * ServerBootstrap initializes the CORBA server, activates POA, and registers servants.
 * Uses OrbManager for vendor-agnostic ORB access.
 */
@Component
public class ServerBootstrap {
    
    private static final Logger logger = LoggerFactory.getLogger(ServerBootstrap.class);
    
    private final OrbManager orbManager;
    private final NameServiceClient nameServiceClient;
    private final List<Object> servants = new ArrayList<>();
    
    private POA rootPOA;
    private Thread orbThread;
    
    @Autowired
    public ServerBootstrap(OrbManager orbManager, NameServiceClient nameServiceClient) {
        this.orbManager = orbManager;
        this.nameServiceClient = nameServiceClient;
    }
    
    /**
     * Bootstrap the CORBA server after Spring context is ready.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void bootstrap() {
        try {
            logger.info("Starting CORBA server bootstrap...");
            
            // Get ORB from OrbManager
            ORB orb = orbManager.getOrb();
            
            // Get RootPOA and activate POA Manager
            org.omg.CORBA.Object poaObj = orb.resolve_initial_references("RootPOA");
            rootPOA = POAHelper.narrow(poaObj);
            rootPOA.the_POAManager().activate();
            logger.info("RootPOA activated");
            
            // Register servants (add your servants here)
            registerServants();
            
            // Start ORB in separate thread
            startOrbThread(orb);
            
            logger.info("CORBA server bootstrap complete. Vendor: {}", 
                orbManager.getVendorAdapter().getVendorName());
            
        } catch (Exception e) {
            logger.error("Failed to bootstrap CORBA server", e);
            throw new RuntimeException("CORBA server bootstrap failed", e);
        }
    }
    
    /**
     * Register all servants with the POA and NameService.
     * Override this method or inject servants to register.
     */
    private void registerServants() {
        logger.info("Registering servants...");
        
        // TODO: Add your servant registration here
        // Example:
        // LifeServant lifeServant = new LifeServant(businessService);
        // registerServant(lifeServant, "LifeService");
        
        logger.info("All servants registered");
    }
    
    /**
     * Helper method to register a servant.
     * 
     * @param servant the servant object
     * @param name the name to bind in NameService
     */
    protected void registerServant(org.omg.PortableServer.Servant servant, String name) {
        try {
            logger.debug("Registering servant: {}", name);
            
            // Activate servant
            byte[] id = rootPOA.activate_object(servant);
            org.omg.CORBA.Object ref = rootPOA.id_to_reference(id);
            
            // Bind to NameService
            nameServiceClient.bind(name, ref);
            
            servants.add(servant);
            logger.info("Servant registered: {} ({})", name, servant.getClass().getSimpleName());
            
        } catch (Exception e) {
            logger.error("Failed to register servant: {}", name, e);
            throw new RuntimeException("Failed to register servant: " + name, e);
        }
    }
    
    /**
     * Start ORB.run() in a separate thread.
     */
    private void startOrbThread(ORB orb) {
        orbThread = new Thread(() -> {
            logger.info("Starting ORB thread...");
            orb.run();
            logger.info("ORB thread terminated");
        }, "CORBA-ORB-Thread");
        
        orbThread.setDaemon(false);
        orbThread.start();
        logger.info("ORB thread started");
    }
    
    @PreDestroy
    public void shutdown() {
        logger.info("Shutting down CORBA server...");
        
        if (rootPOA != null) {
            try {
                rootPOA.destroy(true, true);
                logger.info("RootPOA destroyed");
            } catch (Exception e) {
                logger.error("Error destroying RootPOA", e);
            }
        }
        
        if (orbThread != null && orbThread.isAlive()) {
            try {
                orbThread.join(5000);
                logger.info("ORB thread stopped");
            } catch (InterruptedException e) {
                logger.warn("Interrupted while waiting for ORB thread to stop");
                Thread.currentThread().interrupt();
            }
        }
        
        logger.info("CORBA server shutdown complete");
    }
}

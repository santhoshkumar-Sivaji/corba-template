package com.yourorg.corba.adapter;

import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;
import org.omg.CosNaming.NamingContext;
import org.omg.CosNaming.NamingContextHelper;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.CosNaming.NamingContextPackage.CannotProceed;
import org.omg.CosNaming.NamingContextPackage.NotFound;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * NameServiceClient provides methods to lookup and narrow CORBA objects from NameService.
 */
@Component
public class NameServiceClient {
    
    private static final Logger logger = LoggerFactory.getLogger(NameServiceClient.class);
    
    private final OrbManager orbManager;
    
    @Autowired
    public NameServiceClient(OrbManager orbManager) {
        this.orbManager = orbManager;
    }
    
    /**
     * Get the root naming context.
     * 
     * @return NamingContextExt root context
     * @throws RuntimeException if NameService cannot be resolved
     */
    public NamingContextExt getRootContext() {
        try {
            ORB orb = orbManager.getOrb();
            org.omg.CORBA.Object objRef = orbManager.getVendorAdapter()
                .resolveInitialReference(orb, "NameService");
            
            return NamingContextExtHelper.narrow(objRef);
        } catch (InvalidName e) {
            logger.error("Failed to resolve NameService", e);
            throw new RuntimeException("Failed to resolve NameService", e);
        }
    }
    
    /**
     * Lookup an object by string name.
     * 
     * @param name the object name in string format (e.g., "MyService")
     * @return the CORBA object reference
     * @throws RuntimeException if lookup fails
     */
    public org.omg.CORBA.Object lookup(String name) {
        try {
            NamingContextExt rootContext = getRootContext();
            logger.debug("Looking up object: {}", name);
            
            org.omg.CORBA.Object obj = rootContext.resolve_str(name);
            logger.info("Successfully looked up: {}", name);
            
            return obj;
        } catch (NotFound | CannotProceed | org.omg.CosNaming.NamingContextPackage.InvalidName e) {
            logger.error("Failed to lookup object: {}", name, e);
            throw new RuntimeException("Failed to lookup object: " + name, e);
        }
    }
    
    /**
     * Bind an object to a name in the NameService.
     * 
     * @param name the object name
     * @param obj the CORBA object to bind
     * @throws RuntimeException if binding fails
     */
    public void bind(String name, org.omg.CORBA.Object obj) {
        try {
            NamingContextExt rootContext = getRootContext();
            logger.debug("Binding object: {}", name);
            
            rootContext.rebind(rootContext.to_name(name), obj);
            logger.info("Successfully bound: {}", name);
            
        } catch (Exception e) {
            logger.error("Failed to bind object: {}", name, e);
            throw new RuntimeException("Failed to bind object: " + name, e);
        }
    }
}

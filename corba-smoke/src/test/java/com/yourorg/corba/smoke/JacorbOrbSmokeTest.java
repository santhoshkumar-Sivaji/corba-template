package com.yourorg.corba.smoke;

import com.yourorg.corba.adapter.OrbManager;
import com.yourorg.corba.adapter.VendorAdapter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Smoke tests for ORB initialization with JacORB profile.
 */
@SpringBootTest
@ActiveProfiles("jacorb")
class JacorbOrbSmokeTest {
    
    @Autowired
    private OrbManager orbManager;
    
    @Autowired
    private VendorAdapter vendorAdapter;
    
    @Test
    void testOrbInitialized() {
        assertNotNull(orbManager, "OrbManager should be initialized");
        assertTrue(orbManager.isInitialized(), "ORB should be initialized");
        assertNotNull(orbManager.getOrb(), "ORB instance should not be null");
    }
    
    @Test
    void testVendorIsJacorb() {
        assertNotNull(vendorAdapter, "VendorAdapter should be injected");
        assertEquals("JacORB", vendorAdapter.getVendorName(), "Vendor should be JacORB");
    }
    
    @Test
    void testOrbResolveInitialReferences() {
        try {
            // Try to resolve NameService (may fail if NameService not running, but shouldn't crash)
            org.omg.CORBA.Object nsRef = vendorAdapter.resolveInitialReference(
                orbManager.getOrb(), "NameService");
            // If we get here without exception, basic resolution works
            assertNotNull(nsRef);
        } catch (Exception e) {
            // NameService might not be running in CI, that's OK for smoke test
            assertTrue(e.getMessage().contains("NameService") || e instanceof org.omg.CORBA.ORBPackage.InvalidName,
                "Expected NameService related exception, got: " + e.getMessage());
        }
    }
}

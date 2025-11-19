package com.yourorg.corba.adapter.diagnostics;

import com.yourorg.corba.adapter.OrbManager;
import com.yourorg.corba.adapter.NameServiceClient;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.Binding;
import org.omg.CosNaming.BindingIteratorHolder;
import org.omg.CosNaming.BindingListHolder;
import org.omg.CosNaming.BindingType;
import org.omg.CosNaming.NamingContextExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * CORBA Connectivity Diagnostics - Test connection without IDL files.
 * 
 * Features:
 * - Test ORB initialization
 * - Test NameService connection
 * - List all registered services
 * - Ping remote host/port
 * - Test IOR string parsing
 */
@Component
public class CorbaConnectivityDiagnostics {
    
    private static final Logger logger = LoggerFactory.getLogger(CorbaConnectivityDiagnostics.class);
    
    private final OrbManager orbManager;
    private final NameServiceClient nameServiceClient;
    
    @Value("${corba.orb.initial-host:localhost}")
    private String nameServiceHost;
    
    @Value("${corba.orb.initial-port:900}")
    private int nameServicePort;
    
    @Autowired
    public CorbaConnectivityDiagnostics(OrbManager orbManager, NameServiceClient nameServiceClient) {
        this.orbManager = orbManager;
        this.nameServiceClient = nameServiceClient;
    }
    
    /**
     * Run full diagnostic suite.
     * 
     * @return DiagnosticReport with all test results
     */
    public DiagnosticReport runFullDiagnostics() {
        logger.info("=== Starting CORBA Connectivity Diagnostics ===");
        DiagnosticReport report = new DiagnosticReport();
        
        report.addTest("ORB Initialization", testOrbInitialization());
        report.addTest("Vendor Detection", testVendorDetection());
        report.addTest("NameService Connection", testNameServiceConnection());
        report.addTest("List Registered Services", testListServices());
        report.addTest("Network Connectivity", testNetworkConnectivity());
        
        logger.info("=== Diagnostics Complete ===");
        logger.info(report.getSummary());
        
        return report;
    }
    
    /**
     * Test 1: ORB Initialization
     */
    public DiagnosticResult testOrbInitialization() {
        try {
            logger.info("Testing ORB initialization...");
            
            ORB orb = orbManager.getOrb();
            if (orb == null) {
                return DiagnosticResult.failure("ORB is null");
            }
            
            boolean isInitialized = orbManager.isInitialized();
            if (!isInitialized) {
                return DiagnosticResult.failure("ORB not initialized");
            }
            
            logger.info("✓ ORB initialized successfully");
            return DiagnosticResult.success("ORB initialized: " + orb.getClass().getName());
            
        } catch (Exception e) {
            logger.error("✗ ORB initialization failed", e);
            return DiagnosticResult.failure("ORB initialization failed: " + e.getMessage());
        }
    }
    
    /**
     * Test 2: Vendor Detection
     */
    public DiagnosticResult testVendorDetection() {
        try {
            logger.info("Testing vendor detection...");
            
            String vendorName = orbManager.getVendorAdapter().getVendorName();
            logger.info("✓ Vendor detected: {}", vendorName);
            
            return DiagnosticResult.success("Using vendor: " + vendorName);
            
        } catch (Exception e) {
            logger.error("✗ Vendor detection failed", e);
            return DiagnosticResult.failure("Vendor detection failed: " + e.getMessage());
        }
    }
    
    /**
     * Test 3: NameService Connection
     */
    public DiagnosticResult testNameServiceConnection() {
        try {
            logger.info("Testing NameService connection to {}:{}...", nameServiceHost, nameServicePort);
            
            NamingContextExt rootContext = nameServiceClient.getRootContext();
            if (rootContext == null) {
                return DiagnosticResult.failure("Failed to get root naming context");
            }
            
            logger.info("✓ Connected to NameService at {}:{}", nameServiceHost, nameServicePort);
            return DiagnosticResult.success("NameService connection successful");
            
        } catch (Exception e) {
            logger.error("✗ NameService connection failed", e);
            return DiagnosticResult.failure("Cannot connect to NameService at " + nameServiceHost + ":" + nameServicePort + " - " + e.getMessage());
        }
    }
    
    /**
     * Test 4: List All Registered Services
     */
    public DiagnosticResult testListServices() {
        try {
            logger.info("Listing all registered services in NameService...");
            
            List<String> services = listAllServices();
            
            if (services.isEmpty()) {
                logger.warn("⚠ No services registered in NameService");
                return DiagnosticResult.warning("No services found in NameService");
            }
            
            logger.info("✓ Found {} service(s):", services.size());
            for (String service : services) {
                logger.info("  - {}", service);
            }
            
            return DiagnosticResult.success("Found " + services.size() + " service(s): " + String.join(", ", services));
            
        } catch (Exception e) {
            logger.error("✗ Failed to list services", e);
            return DiagnosticResult.failure("Failed to list services: " + e.getMessage());
        }
    }
    
    /**
     * Test 5: Network Connectivity (TCP Socket test)
     */
    public DiagnosticResult testNetworkConnectivity() {
        try {
            logger.info("Testing raw network connectivity to {}:{}...", nameServiceHost, nameServicePort);
            
            java.net.Socket socket = new java.net.Socket();
            socket.connect(new java.net.InetSocketAddress(nameServiceHost, nameServicePort), 5000);
            socket.close();
            
            logger.info("✓ TCP connection successful to {}:{}", nameServiceHost, nameServicePort);
            return DiagnosticResult.success("Network connectivity OK");
            
        } catch (java.net.SocketTimeoutException e) {
            logger.error("✗ Connection timeout to {}:{}", nameServiceHost, nameServicePort);
            return DiagnosticResult.failure("Connection timeout - Check firewall or host is unreachable");
        } catch (java.net.ConnectException e) {
            logger.error("✗ Connection refused to {}:{}", nameServiceHost, nameServicePort);
            return DiagnosticResult.failure("Connection refused - NameService may not be running");
        } catch (Exception e) {
            logger.error("✗ Network connectivity test failed", e);
            return DiagnosticResult.failure("Network error: " + e.getMessage());
        }
    }
    
    /**
     * Test specific service availability by name.
     * 
     * @param serviceName Name of the service to test
     * @return DiagnosticResult
     */
    public DiagnosticResult testServiceAvailability(String serviceName) {
        try {
            logger.info("Testing service availability: {}", serviceName);
            
            org.omg.CORBA.Object objRef = nameServiceClient.lookup(serviceName);
            if (objRef == null) {
                return DiagnosticResult.failure("Service '" + serviceName + "' returned null reference");
            }
            
            // Test if object is alive
            boolean isAlive = !objRef._non_existent();
            if (!isAlive) {
                return DiagnosticResult.failure("Service '" + serviceName + "' exists but object is non-existent");
            }
            
            logger.info("✓ Service '{}' is available and alive", serviceName);
            return DiagnosticResult.success("Service '" + serviceName + "' is available");
            
        } catch (Exception e) {
            logger.error("✗ Service '{}' not available", serviceName, e);
            return DiagnosticResult.failure("Service '" + serviceName + "' not found: " + e.getMessage());
        }
    }
    
    /**
     * Test IOR string parsing (useful for direct connections).
     * 
     * @param iorString IOR string to test
     * @return DiagnosticResult
     */
    public DiagnosticResult testIorString(String iorString) {
        try {
            logger.info("Testing IOR string parsing...");
            
            if (iorString == null || !iorString.startsWith("IOR:")) {
                return DiagnosticResult.failure("Invalid IOR string format");
            }
            
            ORB orb = orbManager.getOrb();
            org.omg.CORBA.Object objRef = orb.string_to_object(iorString);
            
            if (objRef == null) {
                return DiagnosticResult.failure("IOR parsing returned null");
            }
            
            boolean isAlive = !objRef._non_existent();
            if (!isAlive) {
                return DiagnosticResult.warning("IOR parsed but object is non-existent");
            }
            
            logger.info("✓ IOR string is valid and object is alive");
            return DiagnosticResult.success("IOR string valid and object reachable");
            
        } catch (Exception e) {
            logger.error("✗ IOR string test failed", e);
            return DiagnosticResult.failure("IOR parsing failed: " + e.getMessage());
        }
    }
    
    /**
     * Helper: List all services in NameService.
     */
    private List<String> listAllServices() {
        List<String> services = new ArrayList<>();
        
        try {
            NamingContextExt rootContext = nameServiceClient.getRootContext();
            
            BindingListHolder bindingListHolder = new BindingListHolder();
            BindingIteratorHolder bindingIteratorHolder = new BindingIteratorHolder();
            
            // List bindings
            rootContext.list(100, bindingListHolder, bindingIteratorHolder);
            
            Binding[] bindings = bindingListHolder.value;
            if (bindings != null) {
                for (Binding binding : bindings) {
                    if (binding.binding_type == BindingType.nobject) {
                        String name = rootContext.to_string(binding.binding_name);
                        services.add(name);
                    }
                }
            }
            
        } catch (Exception e) {
            logger.warn("Could not list services", e);
        }
        
        return services;
    }
    
    /**
     * Get configuration summary.
     */
    public String getConfigurationSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n=== CORBA Configuration ===\n");
        sb.append("NameService Host: ").append(nameServiceHost).append("\n");
        sb.append("NameService Port: ").append(nameServicePort).append("\n");
        sb.append("Vendor: ").append(orbManager.getVendorAdapter().getVendorName()).append("\n");
        sb.append("ORB Initialized: ").append(orbManager.isInitialized()).append("\n");
        sb.append("===========================\n");
        return sb.toString();
    }
    
    // ===== Diagnostic Result Classes =====
    
    public static class DiagnosticReport {
        private List<TestResult> results = new ArrayList<>();
        
        public void addTest(String testName, DiagnosticResult result) {
            results.add(new TestResult(testName, result));
        }
        
        public boolean allPassed() {
            return results.stream().allMatch(r -> r.result.isSuccess());
        }
        
        public String getSummary() {
            StringBuilder sb = new StringBuilder("\n=== Diagnostic Summary ===\n");
            int passed = 0;
            int failed = 0;
            int warnings = 0;
            
            for (TestResult test : results) {
                String status;
                if (test.result.isSuccess()) {
                    status = "✓ PASS";
                    passed++;
                } else if (test.result.isWarning()) {
                    status = "⚠ WARN";
                    warnings++;
                } else {
                    status = "✗ FAIL";
                    failed++;
                }
                sb.append(String.format("%s - %s: %s\n", status, test.testName, test.result.getMessage()));
            }
            
            sb.append("\nResults: ").append(passed).append(" passed, ")
              .append(failed).append(" failed, ")
              .append(warnings).append(" warnings\n");
            sb.append("=========================\n");
            
            return sb.toString();
        }
        
        public List<TestResult> getResults() {
            return results;
        }
    }
    
    public static class TestResult {
        private String testName;
        private DiagnosticResult result;
        
        public TestResult(String testName, DiagnosticResult result) {
            this.testName = testName;
            this.result = result;
        }
        
        public String getTestName() {
            return testName;
        }
        
        public DiagnosticResult getResult() {
            return result;
        }
    }
    
    public static class DiagnosticResult {
        private boolean success;
        private boolean warning;
        private String message;
        
        private DiagnosticResult(boolean success, boolean warning, String message) {
            this.success = success;
            this.warning = warning;
            this.message = message;
        }
        
        public static DiagnosticResult success(String message) {
            return new DiagnosticResult(true, false, message);
        }
        
        public static DiagnosticResult failure(String message) {
            return new DiagnosticResult(false, false, message);
        }
        
        public static DiagnosticResult warning(String message) {
            return new DiagnosticResult(false, true, message);
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public boolean isWarning() {
            return warning;
        }
        
        public String getMessage() {
            return message;
        }
    }
}

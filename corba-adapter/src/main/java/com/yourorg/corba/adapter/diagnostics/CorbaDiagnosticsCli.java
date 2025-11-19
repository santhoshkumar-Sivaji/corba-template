package com.yourorg.corba.adapter.diagnostics;

import com.yourorg.corba.adapter.diagnostics.CorbaConnectivityDiagnostics.DiagnosticReport;
import com.yourorg.corba.adapter.diagnostics.CorbaConnectivityDiagnostics.DiagnosticResult;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * CLI runner for CORBA diagnostics.
 * 
 * Usage:
 *   java -jar corba-adapter.jar [command] [args]
 * 
 * Commands:
 *   health               - Quick health check (ORB + NameService)
 *   full                 - Run all diagnostic tests
 *   config               - Show configuration
 *   test-service <name>  - Test specific service availability
 *   test-ior <ior>       - Test IOR string
 *   list-services        - List all registered services
 * 
 * Examples:
 *   java -jar corba-adapter.jar health
 *   java -jar corba-adapter.jar full
 *   java -jar corba-adapter.jar test-service LifeService
 *   java -jar corba-adapter.jar config
 * 
 * Exit Codes:
 *   0 - All tests passed
 *   1 - One or more tests failed
 *   2 - Invalid usage/arguments
 */
@SpringBootApplication
@ComponentScan(basePackages = "com.yourorg.corba.adapter")
public class CorbaDiagnosticsCli implements CommandLineRunner {
    
    private final CorbaConnectivityDiagnostics diagnostics;
    
    public CorbaDiagnosticsCli(CorbaConnectivityDiagnostics diagnostics) {
        this.diagnostics = diagnostics;
    }
    
    public static void main(String[] args) {
        // Disable Spring Boot banner for cleaner CLI output
        SpringApplication app = new SpringApplication(CorbaDiagnosticsCli.class);
        app.setBannerMode(org.springframework.boot.Banner.Mode.OFF);
        app.setLogStartupInfo(false);
        System.exit(SpringApplication.exit(app.run(args)));
    }
    
    @Override
    public void run(String... args) throws Exception {
        if (args.length == 0) {
            printUsage();
            System.exit(2);
        }
        
        String command = args[0].toLowerCase();
        int exitCode = 0;
        
        switch (command) {
            case "health":
                exitCode = runHealthCheck();
                break;
                
            case "full":
                exitCode = runFullDiagnostics();
                break;
                
            case "config":
                runShowConfig();
                break;
                
            case "test-service":
                if (args.length < 2) {
                    System.err.println("Error: Service name required");
                    System.err.println("Usage: java -jar corba-adapter.jar test-service <serviceName>");
                    exitCode = 2;
                } else {
                    exitCode = runTestService(args[1]);
                }
                break;
                
            case "test-ior":
                if (args.length < 2) {
                    System.err.println("Error: IOR string required");
                    System.err.println("Usage: java -jar corba-adapter.jar test-ior <iorString>");
                    exitCode = 2;
                } else {
                    exitCode = runTestIor(args[1]);
                }
                break;
                
            case "list-services":
                exitCode = runListServices();
                break;
                
            default:
                System.err.println("Error: Unknown command: " + command);
                printUsage();
                exitCode = 2;
        }
        
        System.exit(exitCode);
    }
    
    private int runHealthCheck() {
        System.out.println("=== CORBA Health Check ===\n");
        
        DiagnosticResult orbTest = diagnostics.testOrbInitialization();
        DiagnosticResult nameServiceTest = diagnostics.testNameServiceConnection();
        
        printResult("ORB Initialization", orbTest);
        printResult("NameService Connection", nameServiceTest);
        
        boolean healthy = orbTest.isSuccess() && nameServiceTest.isSuccess();
        System.out.println("\n" + (healthy ? "✓ Status: UP" : "✗ Status: DOWN"));
        
        return healthy ? 0 : 1;
    }
    
    private int runFullDiagnostics() {
        System.out.println("=== CORBA Full Diagnostics ===\n");
        
        DiagnosticReport report = diagnostics.runFullDiagnostics();
        
        for (CorbaConnectivityDiagnostics.TestResult testResult : report.getResults()) {
            printResultVerbose(testResult.getTestName(), testResult.getResult());
        }
        
        System.out.println("\n" + report.getSummary());
        System.out.println(report.allPassed() ? "✓ All tests passed" : "✗ Some tests failed");
        
        return report.allPassed() ? 0 : 1;
    }
    
    private void runShowConfig() {
        System.out.println(diagnostics.getConfigurationSummary());
    }
    
    private int runTestService(String serviceName) {
        System.out.println("=== Testing Service: " + serviceName + " ===\n");
        
        DiagnosticResult result = diagnostics.testServiceAvailability(serviceName);
        printResult("Service Availability", result);
        
        return result.isSuccess() ? 0 : 1;
    }
    
    private int runTestIor(String ior) {
        System.out.println("=== Testing IOR String ===\n");
        System.out.println("IOR: " + (ior.length() > 60 ? ior.substring(0, 60) + "..." : ior) + "\n");
        
        DiagnosticResult result = diagnostics.testIorString(ior);
        printResult("IOR Validation", result);
        
        return result.isSuccess() ? 0 : 1;
    }
    
    private int runListServices() {
        System.out.println("=== Registered Services ===\n");
        
        DiagnosticResult result = diagnostics.testListServices();
        printResult("Service Listing", result);
        
        return result.isSuccess() ? 0 : 1;
    }
    
    private void printResult(String testName, DiagnosticResult result) {
        String icon = result.isSuccess() ? "✓" : (result.isWarning() ? "⚠" : "✗");
        String status = result.isSuccess() ? "PASS" : (result.isWarning() ? "WARN" : "FAIL");
        System.out.println(String.format("%s [%s] %s", icon, status, testName));
        System.out.println("  " + result.getMessage());
    }
    
    private void printResultVerbose(String testName, DiagnosticResult result) {
        System.out.println("─────────────────────────────────────────");
        printResult(testName, result);
    }
    
    private void printUsage() {
        System.out.println("CORBA Diagnostics CLI");
        System.out.println("\nUsage:");
        System.out.println("  java -jar corba-adapter.jar [command] [args]");
        System.out.println("\nCommands:");
        System.out.println("  health               - Quick health check (ORB + NameService)");
        System.out.println("  full                 - Run all diagnostic tests");
        System.out.println("  config               - Show configuration");
        System.out.println("  test-service <name>  - Test specific service availability");
        System.out.println("  test-ior <ior>       - Test IOR string");
        System.out.println("  list-services        - List all registered services");
        System.out.println("\nExamples:");
        System.out.println("  java -jar corba-adapter.jar health");
        System.out.println("  java -jar corba-adapter.jar full");
        System.out.println("  java -jar corba-adapter.jar test-service LifeService");
        System.out.println("  java -jar corba-adapter.jar config");
        System.out.println("\nExit Codes:");
        System.out.println("  0 - All tests passed");
        System.out.println("  1 - One or more tests failed");
        System.out.println("  2 - Invalid usage/arguments");
    }
}

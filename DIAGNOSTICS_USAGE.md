# CORBA Diagnostics Usage Guide

## Overview

The CORBA diagnostics feature helps troubleshoot connectivity issues **without requiring IDL files or generated service interfaces**. It tests the infrastructure layer independently of business logic.

## Quick Start

### 1. Start Your Application

```bash
cd corba-migration-parent
mvn clean install -DskipTests
cd corba-adapter
mvn spring-boot:run -Dspring-boot.run.profiles=jacorb
```

### 2. Access Diagnostics REST API

The diagnostics controller exposes endpoints at `/api/corba/diagnostics/*`

## REST API Endpoints

### Health Check (Quick)

Tests ORB initialization and NameService connectivity:

```bash
curl http://localhost:8080/api/corba/diagnostics/health
```

**Response:**
```json
{
  "status": "UP",
  "orb": {
    "success": true,
    "warning": false,
    "message": "ORB initialized successfully"
  },
  "nameService": {
    "success": true,
    "warning": false,
    "message": "Connected to NameService at localhost:900"
  }
}
```

Returns HTTP 200 if healthy, HTTP 503 if down.

### Full Diagnostics

Runs all 5 diagnostic tests:

```bash
curl http://localhost:8080/api/corba/diagnostics/full
```

**Response:**
```json
{
  "summary": "5 tests run: 4 passed, 0 warnings, 1 failed",
  "allPassed": false,
  "tests": [
    {
      "test": "ORB Initialization",
      "success": true,
      "message": "ORB initialized successfully"
    },
    {
      "test": "Vendor Detection",
      "success": true,
      "message": "Detected ORB vendor: JacORB"
    },
    {
      "test": "Network Connectivity",
      "success": true,
      "message": "TCP connection successful to localhost:900"
    },
    {
      "test": "NameService Connection",
      "success": true,
      "message": "Connected to NameService at localhost:900"
    },
    {
      "test": "List Services",
      "success": false,
      "message": "No services registered in NameService"
    }
  ]
}
```

### Show Configuration

Displays current CORBA configuration:

```bash
curl http://localhost:8080/api/corba/diagnostics/config
```

**Response:**
```
=== CORBA Configuration ===
Active Profile: jacorb
ORB Vendor: JacORB
Initial Host: localhost
Initial Port: 900
Services Configured:
  - LifeService -> LifeService
```

### Test Specific Service

Check if a specific service is registered:

```bash
curl -X POST http://localhost:8080/api/corba/diagnostics/test-service \
  -H "Content-Type: application/json" \
  -d '{"serviceName": "LifeService"}'
```

**Response:**
```json
{
  "serviceName": "LifeService",
  "result": {
    "success": true,
    "warning": false,
    "message": "Service 'LifeService' is available"
  }
}
```

### Test IOR String

Validate and test connection using an IOR string:

```bash
curl -X POST http://localhost:8080/api/corba/diagnostics/test-ior \
  -H "Content-Type: application/json" \
  -d '{"ior": "IOR:000000000000001349444C..."}'
```

**Response:**
```json
{
  "ior": "IOR:000000000000001349444C...",
  "result": {
    "success": true,
    "warning": false,
    "message": "IOR is valid and object is reachable"
  }
}
```

### List All Services

List all services registered in NameService:

```bash
curl http://localhost:8080/api/corba/diagnostics/services
```

**Response:**
```json
{
  "result": {
    "success": true,
    "warning": false,
    "message": "Found 3 services: [LifeService, TransactionService, NameService]"
  }
}
```

## Programmatic Usage

### Java API

You can also use the diagnostics component directly in your code:

```java
import com.yourorg.corba.adapter.diagnostics.CorbaConnectivityDiagnostics;
import com.yourorg.corba.adapter.diagnostics.CorbaConnectivityDiagnostics.DiagnosticReport;
import org.springframework.beans.factory.annotation.Autowired;

@Component
public class MyStartupChecker {
    
    @Autowired
    private CorbaConnectivityDiagnostics diagnostics;
    
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        // Run full diagnostics
        DiagnosticReport report = diagnostics.runFullDiagnostics();
        
        if (!report.allPassed()) {
            log.error("CORBA diagnostics failed: {}", report.getSummary());
            // Handle failure...
        }
        
        // Test specific service
        DiagnosticResult result = diagnostics.testServiceAvailability("LifeService");
        if (result.isSuccess()) {
            log.info("LifeService is available");
        }
    }
}
```

## Integration with Spring Boot Actuator

You can expose diagnostics as a health indicator:

```java
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class CorbaHealthIndicator implements HealthIndicator {
    
    @Autowired
    private CorbaConnectivityDiagnostics diagnostics;
    
    @Override
    public Health health() {
        DiagnosticResult orb = diagnostics.testOrbInitialization();
        DiagnosticResult ns = diagnostics.testNameServiceConnection();
        
        if (orb.isSuccess() && ns.isSuccess()) {
            return Health.up()
                .withDetail("orb", orb.getMessage())
                .withDetail("nameService", ns.getMessage())
                .build();
        }
        
        return Health.down()
            .withDetail("orb", orb.getMessage())
            .withDetail("nameService", ns.getMessage())
            .build();
    }
}
```

Then access via: `GET http://localhost:8080/actuator/health`

## Troubleshooting Guide

### Problem: "Network Connectivity Test Failed"

**Symptom:**
```json
{
  "test": "Network Connectivity",
  "success": false,
  "message": "Cannot connect to localhost:900 - Connection refused"
}
```

**Solutions:**
1. Check if NameService is running on the specified host/port
2. Verify firewall rules allow connections
3. Check host/port configuration in `application-jacorb.yml`:
   ```yaml
   corba:
     orb:
       initial-host: localhost
       initial-port: 900
   ```

### Problem: "NameService Connection Failed"

**Symptom:**
```json
{
  "test": "NameService Connection",
  "success": false,
  "message": "Failed to resolve NameService: org.omg.CORBA.TRANSIENT"
}
```

**Solutions:**
1. Ensure NameService is running and accessible
2. For JacORB, start NameService:
   ```bash
   java -cp jacorb.jar org.jacorb.naming.NameServer -DOAPort=900
   ```
3. For Orbix, check `IONA` environment variables

### Problem: "No Services Registered"

**Symptom:**
```json
{
  "test": "List Services",
  "success": false,
  "message": "No services registered in NameService"
}
```

**Solutions:**
1. This is expected if no CORBA services have registered themselves yet
2. Start your CORBA server to register services
3. Verify remote CORBA servers are running and have registered

### Problem: "Service Not Found"

**Symptom:**
```json
{
  "serviceName": "LifeService",
  "result": {
    "success": false,
    "message": "Service 'LifeService' not found in NameService"
  }
}
```

**Solutions:**
1. Check service name matches what's registered (case-sensitive)
2. Verify service registration in server code:
   ```java
   nameServiceClient.bind("LifeService", servant._this(orb));
   ```
3. List all services to see what's actually registered:
   ```bash
   curl http://localhost:8080/api/corba/diagnostics/services
   ```

### Problem: "Invalid IOR String"

**Symptom:**
```json
{
  "result": {
    "success": false,
    "message": "Invalid IOR string format"
  }
}
```

**Solutions:**
1. Ensure IOR string starts with "IOR:"
2. Check for line breaks or whitespace in IOR string
3. Get fresh IOR from server (IORs can expire)

## Development Workflow

### Before Deploying

1. **Test network connectivity:**
   ```bash
   curl http://localhost:8080/api/corba/diagnostics/health
   ```

2. **Verify configuration:**
   ```bash
   curl http://localhost:8080/api/corba/diagnostics/config
   ```

3. **Check NameService connection:**
   ```bash
   curl http://localhost:8080/api/corba/diagnostics/full | jq '.tests[] | select(.test == "NameService Connection")'
   ```

### During Deployment

1. **Monitor health endpoint:**
   ```bash
   watch -n 5 'curl -s http://localhost:8080/api/corba/diagnostics/health | jq .status'
   ```

2. **Alert on failures:**
   ```bash
   STATUS=$(curl -s http://localhost:8080/api/corba/diagnostics/health | jq -r .status)
   if [ "$STATUS" != "UP" ]; then
     echo "ALERT: CORBA infrastructure is DOWN"
   fi
   ```

### Testing Remote Servers

1. **Configure remote host in application-jacorb.yml:**
   ```yaml
   corba:
     orb:
       initial-host: prod-corba-server.example.com
       initial-port: 900
   ```

2. **Test connectivity:**
   ```bash
   curl http://localhost:8080/api/corba/diagnostics/full
   ```

3. **Verify specific service:**
   ```bash
   curl -X POST http://localhost:8080/api/corba/diagnostics/test-service \
     -H "Content-Type: application/json" \
     -d '{"serviceName": "YourActualServiceName"}'
   ```

## CI/CD Integration

### Docker Health Check

```dockerfile
FROM openjdk:8-jre-alpine
COPY target/corba-adapter.jar /app.jar
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s \
  CMD curl -f http://localhost:8080/api/corba/diagnostics/health || exit 1
CMD ["java", "-jar", "/app.jar"]
```

### Kubernetes Liveness Probe

```yaml
livenessProbe:
  httpGet:
    path: /api/corba/diagnostics/health
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 30
  timeoutSeconds: 5
  failureThreshold: 3
```

### Startup Script

```bash
#!/bin/bash
echo "Starting CORBA application..."
java -jar corba-adapter.jar &
APP_PID=$!

echo "Waiting for startup..."
sleep 10

echo "Running diagnostics..."
HEALTH=$(curl -s http://localhost:8080/api/corba/diagnostics/health)
STATUS=$(echo $HEALTH | jq -r .status)

if [ "$STATUS" = "UP" ]; then
  echo "✓ CORBA infrastructure is healthy"
  exit 0
else
  echo "✗ CORBA infrastructure check failed:"
  echo $HEALTH | jq .
  kill $APP_PID
  exit 1
fi
```

## Next Steps

1. **Configure real CORBA servers** in `application-jacorb.yml`
2. **Add actual IDL files** to `corba-idl/src/main/resources/idl/`
3. **Implement servants** extending generated POA classes
4. **Monitor diagnostics** in production via REST API
5. **Integrate with monitoring tools** (Prometheus, Grafana, etc.)

---

**Key Benefit:** These diagnostics validate your CORBA infrastructure configuration **before** you deploy actual business services, saving debugging time and catching environment issues early.

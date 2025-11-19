# Configuring Remote CORBA Server Connection

## 📍 Configuration Files

### 1. **Main Configuration** (NameService Connection)

**File**: `corba-adapter/src/main/resources/application-jacorb.yml`

```yaml
# CORBA ORB settings for JacORB
corba:
  orb:
    initial-host: YOUR_CORBA_SERVER_IP    # e.g., 192.168.1.100 or corba.example.com
    initial-port: YOUR_NAMESERVICE_PORT   # e.g., 900, 2809, 1570
```

### 2. **Service Names Configuration**

**File**: `corba-adapter/src/main/resources/application.yml` (create this file)

```yaml
# CORBA service names registered in NameService
corba:
  services:
    life-service:
      name: "LifeService"              # Name as registered in NameService
    another-service:
      name: "AnotherService"
```

---

## 🔧 Configuration Examples

### **Example 1: Local Development**

```yaml
# application-jacorb.yml
corba:
  orb:
    initial-host: localhost
    initial-port: 900
```

### **Example 2: Remote Production Server**

```yaml
# application-jacorb.yml
corba:
  orb:
    initial-host: corba-prod.example.com
    initial-port: 2809
```

### **Example 3: Multiple Environments**

Create environment-specific files:

**`application-dev.yml`**
```yaml
corba:
  orb:
    initial-host: localhost
    initial-port: 900
```

**`application-prod.yml`**
```yaml
corba:
  orb:
    initial-host: 10.20.30.40
    initial-port: 2809
```

Run with:
```bash
# Dev
mvn spring-boot:run -Dspring.profiles.active=jacorb,dev

# Prod
mvn spring-boot:run -Dspring.profiles.active=jacorb,prod
```

---

## 📞 How to Call Remote CORBA Methods

### **Step 1: Lookup Remote Service**

The `NameServiceClient` connects to your configured NameService:

```java
@Autowired
private NameServiceClient nameServiceClient;

// Lookup by name (as registered in NameService)
org.omg.CORBA.Object objRef = nameServiceClient.lookup("LifeService");

// Narrow to specific type
LifeService lifeService = LifeServiceHelper.narrow(objRef);
```

### **Step 2: Call Remote Methods**

```java
// Call remote CORBA method
LifeInfo info = lifeService.getLifeInfo("12345");

// The call goes to your remote server configured in application-jacorb.yml
```

### **Step 3: Handle Exceptions**

```java
try {
    LifeInfo info = lifeService.getLifeInfo("12345");
} catch (LifeException e) {
    // Handle CORBA exception
    logger.error("CORBA error: {} (code: {})", e.reason, e.errorCode);
} catch (org.omg.CORBA.SystemException e) {
    // Handle CORBA system errors (network, timeout, etc.)
    logger.error("CORBA system error", e);
}
```

---

## 🏗️ Complete Example: Outbound Adapter

**Location**: `corba-adapter/src/main/java/com/yourorg/corba/adapter/outbound/`

```java
@Component
public class LifeServiceOutboundAdapter {
    
    @Autowired
    private NameServiceClient nameServiceClient;
    
    @Value("${corba.services.life-service.name:LifeService}")
    private String serviceName;
    
    private LifeService remoteService;
    
    /**
     * Lazy connect to remote CORBA service
     */
    private LifeService getRemoteService() {
        if (remoteService == null) {
            // Lookup from configured NameService
            org.omg.CORBA.Object objRef = nameServiceClient.lookup(serviceName);
            remoteService = LifeServiceHelper.narrow(objRef);
        }
        return remoteService;
    }
    
    /**
     * Call remote method
     */
    public LifeDto getLifeInfo(String id) {
        // Call remote CORBA server
        LifeInfo corbaInfo = getRemoteService().getLifeInfo(id);
        
        // Convert CORBA type → Business DTO
        return mapToDto(corbaInfo);
    }
}
```

**The adapter automatically uses your configured NameService** from `application-jacorb.yml`!

---

## 🌐 Connection Flow

```
Your Application
       ↓
   OrbManager (uses application-jacorb.yml config)
       ↓
   ORB connects to: corba.orb.initial-host:corba.orb.initial-port
       ↓
   NameService on remote server
       ↓
   Lookup "LifeService"
       ↓
   Get object reference (IOR)
       ↓
   Call remote methods → Remote CORBA Server
```

---

## 🔍 Finding Your Server Details

### **1. Find NameService Host/Port**

Ask your CORBA server admin for:
- **Host**: IP address or hostname where NameService runs
- **Port**: Usually `900` (JacORB), `2809` (WebSphere), or `1570` (Orbix)

### **2. Find Service Names**

Services are registered with names in NameService. Common ways to find them:

**Option A**: Ask your admin

**Option B**: Use NameService browser
```bash
# JacORB NameService browser
java -classpath ~/.m2/repository/org/jacorb/jacorb/3.9/jacorb-3.9.jar \
     org.jacorb.naming.NameServerGUI -ORBInitRef NameService=corbaloc::YOUR_HOST:YOUR_PORT/NameService
```

**Option C**: Check existing code for `bind()` or `rebind()` calls

---

## 🔐 Additional Configuration Options

### **Timeouts**

```yaml
corba:
  orb:
    initial-host: corba.example.com
    initial-port: 900
  connection:
    timeout: 30000        # 30 seconds
    retry-attempts: 3
```

### **Security (if using SSL/TLS)**

```yaml
corba:
  orb:
    initial-host: secure-corba.example.com
    initial-port: 9443
  ssl:
    enabled: true
    keystore: /path/to/keystore.jks
    keystore-password: changeit
```

### **IOR String Direct Connection (bypass NameService)**

If you have the IOR string directly:

```java
// In OrbManager or custom component
String iorString = "IOR:000000000000001C49444C...";
org.omg.CORBA.Object objRef = orb.string_to_object(iorString);
LifeService service = LifeServiceHelper.narrow(objRef);
```

Configure IOR in YAML:
```yaml
corba:
  services:
    life-service:
      ior: "IOR:000000000000001C49444C..."
```

---

## ✅ Quick Setup Checklist

- [ ] Update `corba.orb.initial-host` in `application-jacorb.yml`
- [ ] Update `corba.orb.initial-port` in `application-jacorb.yml`
- [ ] Add service names in `application.yml` (if needed)
- [ ] Create outbound adapter in `corba-adapter/src/main/java/.../outbound/`
- [ ] Inject `NameServiceClient` in your adapter
- [ ] Call `nameServiceClient.lookup("YourServiceName")`
- [ ] Narrow to your service type
- [ ] Call remote methods!

---

## 🧪 Testing Connection

### **Quick Test**

Create a test that verifies connection:

```java
@Test
public void testRemoteConnection() {
    // This will use your configured host:port
    NamingContextExt rootContext = nameServiceClient.getRootContext();
    assertNotNull(rootContext);
    
    // Try to lookup your service
    org.omg.CORBA.Object objRef = nameServiceClient.lookup("LifeService");
    assertNotNull(objRef);
}
```

### **Run Test**

```bash
mvn test -Dspring.profiles.active=jacorb -Dtest=RemoteConnectionTest
```

---

## 🚀 Summary

1. **Configure server** → `application-jacorb.yml`
2. **Configure service names** → `application.yml`
3. **Create adapter** → Uses `NameServiceClient` to lookup remote services
4. **Call methods** → Adapter automatically connects to your configured server

**The configuration in `application-jacorb.yml` is automatically picked up by `OrbManager`**, which initializes the ORB with your remote server details!

# CORBA Migration Project

## Overview

This project provides a structured migration path from legacy **Orbix Web 3.2** to **Java 1.8+/Spring Boot** with **JacORB** as the primary ORB. The architecture includes a **vendor adapter pattern** to easily switch between JacORB and Orbix if needed.

### Key Principles

✅ **Business logic is 100% CORBA-free** - all CORBA types are isolated in adapter/server layers  
✅ **Vendor switching via Spring profiles** - switch between JacORB and Orbix without code changes  
✅ **Clean architecture** - strict dependency direction prevents CORBA leakage  
✅ **Architecture enforcement** - ArchUnit tests ensure business layer stays CORBA-free  

---

## Project Structure

```
corba-migration-parent/
├── corba-idl/            # IDL files as versioned resources
├── corba-api/            # Generated CORBA stubs, helpers, holders, POA skeletons
├── corba-adapter/        # Spring ACL, vendor switching (JacORB/Orbix), NameService client
├── corba-server/         # CORBA server bootstrap, servants, inbound adapters
├── business-core/        # Pure domain logic (CORBA-free)
└── corba-smoke/          # Integration & architecture tests
```

### Module Responsibilities

| Module | Purpose | Dependencies |
|--------|---------|--------------|
| **corba-idl** | Stores `.idl` files | None |
| **corba-api** | Generated Java classes from IDL | corba-idl |
| **corba-adapter** | Vendor switching, outbound CORBA calls, ACL | corba-api |
| **corba-server** | Inbound CORBA services, servants | corba-adapter |
| **business-core** | Domain logic, services, DTOs (NO CORBA) | None |
| **corba-smoke** | Integration & architecture tests | All |

### Dependency Direction

```
business-core ← corba-adapter ← corba-api ← corba-idl
                      ↑
                corba-server
```

---

## Quick Start

### Prerequisites

- Java 8+ (Java 1.8 compatible)
- Maven 3.6+
- (Optional) CORBA NameService running on `localhost:900` for full testing

### Build Project

```bash
cd corba-migration-parent
mvn clean install
```

This will:
1. Package IDL files from `corba-idl`
2. Generate Java classes in `corba-api`
3. Compile all modules
4. Run smoke tests with JacORB profile

### Run with JacORB (Primary)

```bash
mvn spring-boot:run -Dspring.profiles.active=jacorb
```

### Run with Orbix (Optional)

```bash
mvn spring-boot:run -Dspring.profiles.active=orbix
```

### Run Tests

```bash
# Test with JacORB (default)
mvn test -P test-jacorb

# Test with Orbix
mvn test -P test-orbix

# Run architecture tests
mvn test -Dtest=ArchitectureTest
```

---

## Vendor Switching

The adapter pattern allows switching between ORBs **without changing code**, only configuration:

### How It Works

1. **VendorAdapter Interface** - abstracts ORB initialization
2. **JacorbVendorAdapter** - JacORB implementation (`@Profile("jacorb")`)
3. **OrbixVendorAdapter** - Orbix implementation (`@Profile("orbix")`)
4. **OrbManager** - Spring singleton managing ORB lifecycle

### Configuration Files

- `corba-adapter/src/main/resources/application-jacorb.yml` - JacORB settings
- `corba-adapter/src/main/resources/application-orbix.yml` - Orbix settings

### Switching Vendors

Change the active profile in your application:

```yaml
spring:
  profiles:
    active: jacorb  # or orbix
```

Or via command line:

```bash
java -jar app.jar --spring.profiles.active=jacorb
```

---

## Working with IDL Files

### Adding New IDL

1. Place `.idl` files in `corba-idl/src/main/resources/idl/`
2. Run `mvn clean install` to regenerate Java classes
3. Generated files will be in `corba-api/target/generated-sources/idl/`

### Example IDL

See `corba-idl/src/main/resources/idl/LifeService.idl` for a simple example.

---

## Architecture Rules

### Business Layer (business-core)

❌ **NEVER** import:
- `org.omg.*`
- `com.att.corba.*`
- `org.jacorb.*`
- `com.iona.*`

✅ **ONLY** use:
- Domain DTOs
- Service ports (interfaces)
- Standard Java/Spring classes

### Enforcement

ArchUnit tests automatically fail the build if business layer imports CORBA types:

```java
@Test
void businessCoreShouldNotDependOnCorba() {
    // Enforces architectural boundaries
}
```

---

## Migration Workflow

When migrating your actual code:

### Step 1: Place Your IDL Files

```bash
cp your_existing.idl corba-idl/src/main/resources/idl/
```

### Step 2: Generate CORBA API

```bash
cd corba-migration-parent
mvn clean install -DskipTests
```

### Step 3: Create Business DTOs

In `business-core/src/main/java/com/yourorg/business/dto/`, create CORBA-free DTOs matching your IDL structs.

### Step 4: Create Service Ports

In `business-core/src/main/java/com/yourorg/business/ports/`, define interfaces for your business operations.

### Step 5: Implement Business Services

In `business-core/src/main/java/com/yourorg/business/service/`, implement the ports with pure domain logic.

### Step 6: Create CORBA Servants

In `corba-server/src/main/java/com/yourorg/corba/server/servants/`:
- Extend generated POA classes
- Map CORBA types ↔ DTOs
- Delegate to business services

### Step 7: Register Servants

Update `ServerBootstrap.registerServants()` to register your servants with the NameService.

### Step 8: Test

```bash
mvn test
```

---

## Configuration

### JacORB Configuration

Edit `corba-adapter/src/main/resources/application-jacorb.yml`:

```yaml
corba:
  orb:
    initial-host: localhost
    initial-port: 900

jacorb:
  log:
    default:
      verbosity: 3
```

### Orbix Configuration

Edit `corba-adapter/src/main/resources/application-orbix.yml`:

```yaml
corba:
  orb:
    initial-host: localhost
    initial-port: 1570

# Add Orbix-specific properties as needed
```

---

## Troubleshooting

### IDL Compilation Fails

- Ensure JacORB dependencies are correctly resolved
- Check IDL syntax
- Verify IDL files are in `corba-idl/src/main/resources/idl/`

### NameService Connection Fails

- Verify NameService is running: `ps aux | grep NameService`
- Check host/port in `application-*.yml`
- For JacORB: default is `localhost:900`
- For Orbix: typically `localhost:1570`

### Business Layer Importing CORBA Types

- Run `mvn test -Dtest=ArchitectureTest` to identify violations
- Move CORBA type handling to adapter/server layers
- Use DTOs to pass data across boundaries

---

## Next Steps

1. ✅ **Replace sample IDL** - Add your actual IDL files
2. ✅ **Implement real business logic** - Move domain code to `business-core`
3. ✅ **Create servants** - Implement CORBA server-side handlers
4. ✅ **Add outbound adapters** - Implement CORBA client calls if needed
5. ✅ **Configure CI/CD** - Run tests with both profiles
6. ✅ **Production deployment** - Start with JacORB profile

---

## Key Files to Review

- `corba-adapter/src/main/java/com/yourorg/corba/adapter/VendorAdapter.java` - Vendor abstraction
- `corba-adapter/src/main/java/com/yourorg/corba/adapter/OrbManager.java` - ORB lifecycle
- `corba-server/src/main/java/com/yourorg/corba/server/ServerBootstrap.java` - Server initialization
- `corba-smoke/src/test/java/com/yourorg/corba/smoke/ArchitectureTest.java` - Architecture enforcement

---

## Support

For issues or questions about the migration:
1. Check ArchUnit tests for architectural violations
2. Review vendor-specific logs in `application-*.yml`
3. Verify IDL generation in `corba-api/target/generated-sources/`

---

## License

[Your License Here]

---

**Ready to migrate!** 🚀

Start by replacing the sample IDL file with your actual IDL files and building the project.

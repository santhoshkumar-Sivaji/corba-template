# CORBA Migration Project Structure (Final - no corba-client)

**Goal:** Migrate legacy Orbix Web 3.2 Java application to Java 1.8+/Spring Boot with JacORB as the target ORB. Keep the migration minimal for a small-to-medium project (3 IDLs), ensure vendor-switching via the adapter, and keep business logic CORBA-free.

---

## High-level modules (minimal, with CORBA server support)

```
corba-migration-parent/ (pom)
├─ corba-idl/            (jar - resources only)
├─ corba-api/            (jar - generated stubs, helpers, holders, server skeletons)
├─ corba-adapter/        (jar - Spring ACL, outbound CORBA calls, VendorAdapter, OrbManager)
├─ corba-server/         (jar - Spring CORBA server bootstrap + servant adapters)
├─ business-core/        (jar/war - domain logic, REST controllers, DTOs, service ports)
├─ corba-smoke/          (jar - integration/smoke tests for both vendor profiles)
└─ README.md
```

**Principles**
- Strict dependency direction: `business-core` ← `corba-adapter` ← `corba-api` ← `corba-idl`.
- CORBA server-side inbound logic lives in **corba-server**, not in business code.
- Business layer remains 100% CORBA-free — both inbound servants and outbound adapters delegate to **business-core ports**.
- `corba-adapter` handles vendor switching (Orbix ↔ JacORB) for outbound calls; `corba-server` uses the same `OrbManager` for hosting inbound services.
- Map CORBA-generated types to domain DTOs at the adapter/server boundary — **never** expose `org.omg.*` or generated types to `business-core`.

---

## Module responsibilities (concise)

### `corba-idl`
- Stores `.idl` files in `src/main/resources/idl/`.
- Provides IDLs as versioned resources.

### `corba-api`
- Generates Java classes from IDL (stubs, helpers, holders, and server skeletons such as `_POA`/`_Tie`).
- Prefer generation during CI (`generate-sources`) with `idlj` or JacORB `idl` tool. If CI can't run native tools, commit generated sources but mark them clearly.

### `corba-adapter`
- Outbound CORBA calls (your JVM acting as CORBA **client**).
- Spring Boot Anti-Corruption Layer (ACL).
- `VendorAdapter` implementations (Orbix / JacORB).
- `OrbManager` singleton managing ORB lifecycle.
- `NameServiceClient` for lookup & narrow.
- Outbound adapter classes mapping CORBA types ↔ DTOs and implementing business ports.
- Exception translation, retries, metrics, profiles for vendor switching.

### `corba-server`
- Inbound CORBA services (your JVM acting as a CORBA **server**).
- Contains:
  - `ServerBootstrap`: initializes ORB, activates RootPOA, registers servants.
  - Servant classes extending generated skeletons (e.g., `*_POA` or `_Tie`).
  - ServantAdapters that convert CORBA types ↔ DTOs and delegate to `business-core`.
- Uses the same `OrbManager` & `VendorAdapter` so vendor switching works both inbound & outbound.
- No business logic inside servants — only delegation.

### `business-core`
- Pure domain logic (services, controllers, repositories) and interfaces (ports) that `corba-adapter` and `corba-server` use.
- Must not import CORBA types.

### `corba-smoke`
- Lightweight integration harness to validate ORB init, NameService lookup, servant registration, and narrow operations for each vendor profile.
- Run as part of CI to detect vendor behavior differences early.

---

## How vendor switching works (adapter pattern)

**Key classes & pattern:**
- `VendorAdapter` (interface)
- `OrbManager` (Spring singleton) — created with a `VendorAdapter` at startup
- `JacorbVendorAdapter` and `OrbixVendorAdapter` annotated with `@Profile` to load the correct one

**Runtime flow:**
- Spring starts with profile `jacorb` or `orbix`.
- Spring injects the corresponding `VendorAdapter` into `OrbManager`.
- `OrbManager` calls `vendorAdapter.initOrb(...)` and stores the ORB instance for other beans (NameServiceClient, adapters, server bootstrap).
- All code that previously called `ORB.init()` or used Orbix-specific features must be replaced to call `OrbManager.getOrb()` or `NameServiceClient`.

This isolates vendor differences entirely inside `corba-adapter` and `corba-server` wiring. Switching from Orbix to JacORB is just a matter of changing the active Spring profile and any small vendor-specific property values.

---

## Minimal example POM and profile hint (parent)

Inside `corba-adapter` or application packaging, use Spring profiles to activate vendor adapters. Example `application-jacorb.yml` and `application-orbix.yml` should contain vendor-specific properties. No code change required to switch vendor.

**Tip:** Add an environment variable or Maven profile to run tests with `-Dspring.profiles.active=jacorb`.

---

## Suggested directory layout (quick)

```
corba-migration-parent/
  pom.xml
  corba-idl/
    src/main/resources/idl/Wrap.idl
  corba-api/
    pom.xml
    target/generated-sources/idl/...
  corba-adapter/
    pom.xml
    src/main/java/com/yourorg/corba/adapter/
      OrbManager.java
      VendorAdapter.java
      JacorbVendorAdapter.java
      OrbixVendorAdapter.java
      NameServiceClient.java
      mappers/CorbaMapper.java
      adapters/LifeServiceAdapter.java
    src/main/resources/application-jacorb.yml
    src/main/resources/application-orbix.yml
  corba-server/
    pom.xml
    src/main/java/com/yourorg/corba/server/
      ServerBootstrap.java
      servants/LifeServant.java
  business-core/
    pom.xml
    src/main/java/com/yourorg/business/
      ports/LifeServicePort.java
      dto/LifeDto.java
  corba-smoke/
    pom.xml
    src/test/java/...  # smoke tests run with each profile
```

---

## Quick enforcement & safety rules (apply now)
- Add ArchUnit or a build-time rule to **fail build** if `business-core` imports `org.omg.*` or `com.att.corba.*`.
- Flag any edited generated files (`@Generated` but modified) as `modified-generated` — extract changes first.
- Add `corba-smoke` to CI to compare Orbix vs JacORB behavior early.

---

## Migration checklist (small project, 3 IDLs)
1. Put IDLs into `corba-idl`.
2. Generate `corba-api` with `idlj`/JacORB idl during `generate-sources`.
3. Implement `VendorAdapter` + `OrbManager` in `corba-adapter` and move any `ORB.init()` usages to `OrbManager`.
4. Implement `ServerBootstrap` and servant adapters in `corba-server`, ensuring servants delegate to `business-core`.
5. Implement `NameServiceClient` and outbound adapters for business ports, mapping CORBA→DTO.
6. Move domain logic into `business-core` and ensure it compiles without CORBA imports.
7. Run `corba-smoke` tests with both `orbix` and `jacorb` profiles. Fix behavioral diffs.
8. Harden CI, add ArchUnit rule, and finalize.

---

## Final confirmation
Yes — **the adapter (corba-adapter) is the single place that handles switching between Orbix and JacORB for outbound calls** and `corba-server` uses the same `OrbManager`/`VendorAdapter` for inbound/server functionality. Implement `VendorAdapter` + `OrbManager` with Spring Profiles and you can run the same business code against either ORB simply by changing the active profile and vendor-specific configuration.

---

If you want I can now:
- generate the starter repo skeleton (pom files + minimal Java classes) as a zip you can download, or
- produce the `VendorAdapter` + `OrbManager` Java source files and sample `application-*.yml` for both Orbix and JacORB, or
- add an ArchUnit rule snippet and a GitHub Actions workflow that runs `corba-smoke` with both profiles.

Which one should I produce now?


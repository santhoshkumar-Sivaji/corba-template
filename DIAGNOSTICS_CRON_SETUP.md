# CORBA Diagnostics - Cron Job Setup

## Overview

Run CORBA diagnostics as a **lightweight CLI tool** for cron jobs - **no REST API overhead, no web server**.

✅ **Size**: Only 12 MB (vs 30+ MB with REST API)  
✅ **Memory**: ~50-100 MB (vs 200-300 MB with Tomcat)  
✅ **Startup**: 1-2 seconds (vs 5-10 seconds with web server)

## Build Executable JAR

```bash
cd corba-migration-parent
mvn clean install -DskipTests

# Two JARs are created:
# 1. corba-adapter-1.0.0-SNAPSHOT.jar (22KB, for dependencies)
# 2. corba-adapter-1.0.0-SNAPSHOT-cli.jar (12MB, executable fat JAR)

ls -lh corba-adapter/target/*.jar
```

## CLI Usage

```bash
java -jar corba-adapter/target/corba-adapter-1.0.0-SNAPSHOT.jar [command] [args]
```

### Commands

| Command | Description | Exit Code |
|---------|-------------|-----------|
| `health` | Quick check (ORB + NameService) | 0=healthy, 1=failed |
| `full` | Run all 5 diagnostic tests | 0=all pass, 1=some fail |
| `config` | Show current configuration | 0=always |
| `test-service <name>` | Test specific service | 0=available, 1=not found |
| `test-ior <ior>` | Validate IOR string | 0=valid, 1=invalid |
| `list-services` | List registered services | 0=found, 1=none |

### Examples

```bash
# Quick health check
java -jar corba-adapter.jar health

# Output:
# === CORBA Health Check ===
# 
# ✓ [PASS] ORB Initialization
#   ORB initialized successfully
# ✓ [PASS] NameService Connection
#   Connected to NameService at localhost:900
# 
# ✓ Status: UP

# Full diagnostics
java -jar corba-adapter.jar full

# Test specific service
java -jar corba-adapter.jar test-service LifeService

# Show config
java -jar corba-adapter.jar config
```

## Cron Job Setup

### 1. Health Check Every 5 Minutes

```bash
*/5 * * * * /usr/bin/java -jar /opt/app/corba-adapter.jar health >> /var/log/corba-health.log 2>&1 || echo "ALERT: CORBA DOWN" | mail -s "CORBA Health Failed" admin@example.com
```

### 2. Full Diagnostics Daily at 2 AM

```bash
0 2 * * * /usr/bin/java -jar /opt/app/corba-adapter.jar full >> /var/log/corba-diagnostics-$(date +\%Y\%m\%d).log 2>&1
```

### 3. Check Service Availability Every 10 Minutes

```bash
*/10 * * * * /usr/bin/java -jar /opt/app/corba-adapter.jar test-service LifeService >> /var/log/corba-service-check.log 2>&1 || /opt/scripts/restart-service.sh
```

### 4. Alert on Failure with Exit Code

```bash
*/5 * * * * /usr/bin/java -jar /opt/app/corba-adapter.jar health > /dev/null 2>&1; if [ $? -ne 0 ]; then /opt/scripts/send-alert.sh "CORBA health check failed"; fi
```

## Advanced Cron Examples

### With Profile Selection

```bash
# Use JacORB profile (IMPORTANT: -D flags must come BEFORE -jar)
*/5 * * * * /usr/bin/java -Dspring.profiles.active=jacorb -jar /opt/app/corba-adapter-cli.jar health

# Use Orbix profile
*/5 * * * * /usr/bin/java -Dspring.profiles.active=orbix -jar /opt/app/corba-adapter-cli.jar health
```

### With Custom Configuration

```bash
# Override host/port via environment variables
*/5 * * * * CORBA_ORB_INITIAL_HOST=prod-server.example.com CORBA_ORB_INITIAL_PORT=900 /usr/bin/java -jar /opt/app/corba-adapter.jar health
```

### Rotate Logs

```bash
# Run diagnostics and rotate logs (keep last 7 days)
0 2 * * * /usr/bin/java -jar /opt/app/corba-adapter.jar full >> /var/log/corba-diagnostics.log 2>&1 && find /var/log -name "corba-diagnostics-*.log" -mtime +7 -delete
```

## Shell Script Wrapper

Create `/opt/scripts/corba-health-check.sh`:

```bash
#!/bin/bash
set -e

LOG_DIR="/var/log/corba"
JAR_PATH="/opt/app/corba-adapter.jar"
TIMESTAMP=$(date '+%Y-%m-%d %H:%M:%S')

mkdir -p "$LOG_DIR"

echo "[$TIMESTAMP] Running CORBA health check..." >> "$LOG_DIR/health.log"

if java -jar "$JAR_PATH" health >> "$LOG_DIR/health.log" 2>&1; then
    echo "[$TIMESTAMP] ✓ Health check passed" >> "$LOG_DIR/health.log"
    exit 0
else
    echo "[$TIMESTAMP] ✗ Health check FAILED" >> "$LOG_DIR/health.log"
    
    # Send alert
    echo "CORBA health check failed at $TIMESTAMP" | \
        mail -s "ALERT: CORBA DOWN" admin@example.com
    
    # Optional: Run full diagnostics for debugging
    java -jar "$JAR_PATH" full >> "$LOG_DIR/failure-$TIMESTAMP.log" 2>&1
    
    exit 1
fi
```

Then in crontab:

```bash
*/5 * * * * /opt/scripts/corba-health-check.sh
```

## Exit Code Handling

The CLI uses standard exit codes for easy cron integration:

```bash
java -jar corba-adapter.jar health
echo $?  # 0 = success, 1 = failure, 2 = invalid args

# Use in scripts
if java -jar corba-adapter.jar health; then
    echo "CORBA is healthy"
else
    echo "CORBA has issues"
fi
```

## Monitoring Integration

### Nagios/Icinga

```bash
# /usr/lib/nagios/plugins/check_corba.sh
#!/bin/bash
OUTPUT=$(java -jar /opt/app/corba-adapter.jar health 2>&1)
EXIT_CODE=$?

if [ $EXIT_CODE -eq 0 ]; then
    echo "OK - CORBA infrastructure is healthy | corba=1"
    exit 0
else
    echo "CRITICAL - CORBA infrastructure check failed | corba=0"
    echo "$OUTPUT"
    exit 2
fi
```

### Prometheus Node Exporter

```bash
# Run diagnostics and write metrics
*/1 * * * * /usr/bin/java -jar /opt/app/corba-adapter.jar health > /dev/null 2>&1 && echo "corba_health 1" > /var/lib/node_exporter/corba_health.prom || echo "corba_health 0" > /var/lib/node_exporter/corba_health.prom
```

### Zabbix

```bash
# Create UserParameter in zabbix_agentd.conf
UserParameter=corba.health,java -jar /opt/app/corba-adapter.jar health > /dev/null 2>&1 && echo 1 || echo 0
```

## Configuration Files

The CLI reads from `application.yml` and `application-{profile}.yml`.

### Option 1: Package Config in JAR

Place `application-jacorb.yml` in `src/main/resources/`:

```yaml
corba:
  orb:
    initial-host: prod-server.example.com
    initial-port: 900
```

### Option 2: External Config File

```bash
# Run with external config
java -jar corba-adapter.jar --spring.config.location=/etc/corba/application-jacorb.yml health
```

### Option 3: Environment Variables

```bash
export CORBA_ORB_INITIAL_HOST=prod-server.example.com
export CORBA_ORB_INITIAL_PORT=900
java -jar corba-adapter.jar health
```

## Production Deployment

### 1. Install JAR

```bash
sudo mkdir -p /opt/corba
sudo cp corba-adapter/target/corba-adapter-1.0.0-SNAPSHOT.jar /opt/corba/corba-adapter.jar
sudo chmod 755 /opt/corba/corba-adapter.jar
```

### 2. Create Service User

```bash
sudo useradd -r -s /bin/false corba-monitor
sudo chown corba-monitor:corba-monitor /opt/corba/corba-adapter.jar
```

### 3. Setup Cron (as service user)

```bash
sudo -u corba-monitor crontab -e

# Add:
*/5 * * * * /usr/bin/java -jar /opt/corba/corba-adapter.jar health >> /var/log/corba/health.log 2>&1
0 2 * * * /usr/bin/java -jar /opt/corba/corba-adapter.jar full >> /var/log/corba/diagnostics.log 2>&1
```

### 4. Log Rotation

Create `/etc/logrotate.d/corba`:

```
/var/log/corba/*.log {
    daily
    rotate 7
    compress
    delaycompress
    missingok
    notifempty
    create 0644 corba-monitor corba-monitor
}
```

## Performance & Resources

### Execution Time

- **health**: ~1-2 seconds (quick ORB + NameService check)
- **full**: ~3-5 seconds (all 5 tests)
- **test-service**: ~1 second (single service lookup)

### Memory Usage

- **Heap**: ~50-100 MB (Spring Boot with minimal dependencies)
- **No web server** = no Tomcat overhead (~200 MB saved)

### CPU Usage

- Negligible (<1% during execution)
- No background threads (exits after completion)

## Troubleshooting

### Issue: "Command not found"

Ensure Java is in PATH:

```bash
which java
# Add to crontab if needed:
PATH=/usr/bin:/bin:/usr/local/bin
*/5 * * * * /usr/bin/java -jar /opt/corba/corba-adapter.jar health
```

### Issue: "Class not found"

Verify JAR includes all dependencies:

```bash
# Check if it's a fat JAR
unzip -l corba-adapter.jar | grep -i jacorb
```

Ensure parent POM has:

```xml
<plugin>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-maven-plugin</artifactId>
    <configuration>
        <mainClass>com.yourorg.corba.adapter.diagnostics.CorbaDiagnosticsCli</mainClass>
    </configuration>
</plugin>
```

### Issue: "Connection refused"

```bash
# Test manually first
java -jar corba-adapter.jar config
# Verify host/port settings

# Test network connectivity
telnet prod-server.example.com 900
```

## Comparison: CLI vs REST API

| Feature | CLI (Cron Job) | REST API |
|---------|---------------|----------|
| **Dependencies** | Spring Boot Core only | + Spring Web + Tomcat |
| **JAR Size** | ~15 MB | ~30 MB |
| **Memory** | ~50-100 MB | ~200-300 MB |
| **Startup Time** | 1-2 seconds | 5-10 seconds |
| **CPU Usage** | Minimal (runs & exits) | Persistent (web server) |
| **Best For** | Cron jobs, CI/CD, scripts | Real-time monitoring, dashboards |

## Recommendation

✅ **Use CLI** if you:
- Run diagnostics periodically (cron)
- Want minimal resource usage
- Need exit codes for scripting
- Don't need real-time API access

❌ **Use REST API** if you:
- Need dashboard integration
- Want real-time health endpoints
- Use Kubernetes liveness probes
- Require remote monitoring tools

---

**For cron jobs, the CLI approach is significantly more efficient.**

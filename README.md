# Flash Sale Concurrency System

A thesis project analyzing concurrency control strategies in flash sale e-commerce systems. Implements and compares three approaches: no locking (baseline), optimistic locking, and Redis atomic operations.

## Table of Contents

- [Overview](#overview)
- [Architecture](#architecture)
- [Prerequisites](#prerequisites)
- [Setup Instructions](#setup-instructions)
- [Running the Application](#running-the-application)
- [API Documentation](#api-documentation)
- [Load Testing](#load-testing)
- [Results Analysis](#results-analysis)
- [Project Structure](#project-structure)
- [Technologies Used](#technologies-used)

## Overview

This system demonstrates the challenges and solutions for handling high-concurrency stock management in flash sale scenarios. It implements three concurrency control strategies:

1. **NO_LOCK**: Baseline implementation with no concurrency control (demonstrates race conditions)
2. **OPTIMISTIC**: JPA optimistic locking with version-based conflict detection and retry mechanism
3. **REDIS**: Redis atomic operations (DECR) for high-performance stock management

## Architecture
```
┌─────────────────┐
│  JMeter Client  │
└────────┬────────┘
         │ HTTP
         ↓
┌─────────────────────────────┐
│   Spring Boot Application   │
│  ┌──────────────────────┐   │
│  │  OrderController     │   │
│  └──────────┬───────────┘   │
│             ↓               │
│  ┌──────────────────────┐   │
│  │   OrderService       │   │
│  │  - NoLock            │   │
│  │  - Optimistic        │   │
│  │  - RedisAtomic       │   │
│  └──────────┬───────────┘   │
└─────────────┼───────────────┘
              │
     ┌────────┴────────┐
     ↓                 ↓
┌──────────┐    ┌──────────┐
│PostgreSQL│    │  Redis   │
└──────────┘    └──────────┘
```

## Prerequisites

### Required Software

- **Java 17** or higher
- **Maven 3.8+**
- **Docker Desktop** (for PostgreSQL and Redis)
- **Apache JMeter 5.6** (for load testing)
- **Python 3.8+** (for results analysis)

### Verify Installation
```bash
# Check Java version
java -version

# Check Maven version
mvn -version

# Check Docker
docker --version
docker-compose --version
```

## Setup Instructions

### Step 1: Clone Repository
```bash
git clone <repository-url>
cd flash-sale-system
```

### Step 2: Start Database and Redis
```bash
cd docker
docker-compose up -d

# Verify containers are running
docker ps

# Expected output:
# - flashsale-postgres (port 5432)
# - flashsale-redis (port 6379)
```

### Step 3: Wait for Services to be Ready
```bash
# Check PostgreSQL health
docker exec flashsale-postgres pg_isready -U admin -d flashsale

# Check Redis health
docker exec flashsale-redis redis-cli ping
```

### Step 4: Initialize Redis Stock
```bash
# Connect to Redis
docker exec -it flashsale-redis redis-cli

# Set initial stock
SET stock:product:1 10000

# Verify
GET stock:product:1

# Exit
exit
```

### Step 5: Build Application
```bash
cd ..
mvn clean install

# Skip tests for faster build
mvn clean install -DskipTests
```

### Step 6: Run Application
```bash
mvn spring-boot:run

# Or run the JAR directly
java -jar target/flash-sale-system-1.0.0.jar
```

Application will start on `http://localhost:8080`

### Step 7: Verify Application is Running
```bash
# Check health endpoint
curl http://localhost:8080/actuator/health

# Expected output:
# {"status":"UP","components":{"db":{"status":"UP"},"redis":{"status":"UP"}}}
```

## Running the Application

### Development Mode
```bash
mvn spring-boot:run
```

### Production Mode
```bash
# Build JAR
mvn clean package -DskipTests

# Run with production profile
java -jar target/flash-sale-system-1.0.0.jar --spring.profiles.active=prod
```

### Adjust JVM Settings (8GB RAM)
```bash
java -Xms256m -Xmx512m -jar target/flash-sale-system-1.0.0.jar
```

## API Documentation

### Access Swagger UI

Open browser: `http://localhost:8080/swagger-ui.html`

### Key Endpoints

#### 1. Create Order
```http
POST /api/v1/orders
Content-Type: application/json

{
  "productId": 1,
  "userId": "user_123",
  "quantity": 1,
  "strategy": "OPTIMISTIC"
}
```

**Strategies**: `NO_LOCK`, `OPTIMISTIC`, `REDIS`

**Response (201 Created)**:
```json
{
  "orderId": 1,
  "status": "SUCCESS",
  "message": "Order created successfully",
  "timestamp": "2025-01-27T10:30:00"
}
```

**Response (409 Conflict - Out of Stock)**:
```json
{
  "error": "OUT_OF_STOCK",
  "message": "Product out of stock",
  "timestamp": "2025-01-27T10:30:00"
}
```

#### 2. Get Product
```http
GET /api/v1/products/1
```

**Response**:
```json
{
  "id": 1,
  "name": "Flash Sale Product",
  "stock": 9850,
  "version": 150
}
```

#### 3. Reset Stock (Admin)
```http
POST /api/v1/admin/reset
Content-Type: application/json

{
  "productId": 1,
  "stock": 10000
}
```

#### 4. Get Metrics (Admin)
```http
GET /api/v1/admin/metrics
```

## Load Testing

### Prerequisites

Download Apache JMeter from: https://jmeter.apache.org/download_jmeter.cgi

Extract to a directory (e.g., `/opt/apache-jmeter-5.6`)

### Manual Testing

#### Run Single Test
```bash
# Set JMeter home
export JMETER_HOME=/path/to/apache-jmeter-5.6

# Run test with 100 threads
$JMETER_HOME/bin/jmeter -n \
  -t jmeter/scenarios/flash-sale-test-100.jmx \
  -Jstrategy=OPTIMISTIC \
  -l results/optimistic_100_results.jtl \
  -e -o results/optimistic_100_report
```

#### View Results
```bash
# Open HTML report
open results/optimistic_100_report/index.html
```

### Automated Testing

#### Run All Tests
```bash
# Make script executable
chmod +x scripts/run-test.sh

# Edit script to set JMETER_HOME
nano scripts/run-test.sh

# Run all tests
./scripts/run-test.sh
```

This will:
1. Reset stock to 10,000
2. Run JMeter test
3. Verify consistency
4. Repeat for all strategies (NO_LOCK, OPTIMISTIC, REDIS) and thread counts (100, 500, 1000)

### Test Scenarios

| Scenario | Threads | Ramp-up | Duration |
|----------|---------|---------|----------|
| Low Load | 100 | 30s | 60s |
| Medium Load | 500 | 30s | 60s |
| High Load | 1000 | 30s | 60s |

## Results Analysis

### Install Python Dependencies
```bash
pip install pandas matplotlib tabulate
```

### Generate Analysis
```bash
# Make script executable
chmod +x scripts/analyze-results.py

# Run analysis
python3 scripts/analyze-results.py
```

### Output Files

Results are saved in `jmeter/results/analysis/`:

- `throughput_comparison.png` - Bar chart comparing throughput
- `latency_comparison.png` - Line chart comparing p95 latency
- `error_rate_comparison.png` - Bar chart comparing error rates
- `summary.md` - Markdown table with all metrics

### Manual Consistency Check
```bash
# Connect to PostgreSQL
docker exec -it flashsale-postgres psql -U admin -d flashsale

# Check consistency
SELECT 
    10000 - (SELECT stock FROM products WHERE id=1) as expected_sold,
    (SELECT COUNT(*) FROM orders WHERE product_id=1) as actual_sold,
    ABS(10000 - (SELECT stock FROM products WHERE id=1) - 
        (SELECT COUNT(*) FROM orders WHERE product_id=1)) as discrepancy;

# Expected:
# NO_LOCK: discrepancy > 0 (overselling)
# OPTIMISTIC: discrepancy = 0 (consistent)
# REDIS: discrepancy = 0 (consistent)
```

## Project Structure
```
flash-sale-system/
├── src/
│   ├── main/
│   │   ├── java/com/thesis/flashsale/
│   │   │   ├── config/           # Configuration classes
│   │   │   ├── controller/       # REST controllers
│   │   │   ├── dto/              # Data transfer objects
│   │   │   ├── entity/           # JPA entities
│   │   │   ├── exception/        # Custom exceptions
│   │   │   ├── repository/       # Data access layer
│   │   │   ├── service/          # Business logic (3 strategies)
│   │   │   └── FlashSaleApplication.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-test.yml
│   │       └── schema.sql
│   └── test/
│       └── java/com/thesis/flashsale/
│           ├── service/          # Unit tests
│           └── integration/      # Integration tests
├── docker/
│   ├── docker-compose.yml
│   └── init.sql
├── jmeter/
│   ├── scenarios/               # Test plans
│   │   ├── flash-sale-test-100.jmx
│   │   ├── flash-sale-test-500.jmx
│   │   └── flash-sale-test-1000.jmx
│   └── results/                 # Test results
├── scripts/
│   ├── run-test.sh             # Automated testing
│   └── analyze-results.py      # Results analysis
├── docs/
│   ├── architecture.md
│   └── api-spec.yaml
├── pom.xml
└── README.md
```

## Technologies Used

### Backend
- **Spring Boot 3.2.1** - Application framework
- **Spring Data JPA** - Database access
- **Spring Data Redis** - Redis integration
- **Hibernate** - ORM with optimistic locking
- **Lettuce** - Redis client
- **PostgreSQL 15** - Relational database
- **Redis 7.2** - In-memory cache

### Testing
- **JUnit 5** - Unit testing
- **Mockito** - Mocking framework
- **Spring Boot Test** - Integration testing
- **Apache JMeter 5.6** - Load testing

### Tools
- **Maven** - Build tool
- **Docker** - Containerization
- **Swagger/OpenAPI** - API documentation
- **Lombok** - Boilerplate reduction
- **Micrometer** - Metrics collection

## Running Tests

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify
```

### Specific Test Class
```bash
mvn test -Dtest=OptimisticOrderServiceTest
```

### With Coverage
```bash
mvn clean verify jacoco:report

# View report
open target/site/jacoco/index.html
```

## Troubleshooting

### PostgreSQL Connection Refused
```bash
# Check if container is running
docker ps | grep postgres

# Restart container
docker-compose restart postgres

# Check logs
docker logs flashsale-postgres
```

### Redis Connection Error
```bash
# Check if container is running
docker ps | grep redis

# Test connection
docker exec flashsale-redis redis-cli ping

# Restart container
docker-compose restart redis
```

### Port Already in Use
```bash
# Check what's using port 8080
lsof -i :8080

# Kill process
kill -9 <PID>

# Or change application port in application.yml
server:
  port: 8081
```

### Out of Memory
```bash
# Increase heap size
java -Xms512m -Xmx1024m -jar target/flash-sale-system-1.0.0.jar
```

### JMeter Test Failed
```bash
# Check application is running
curl http://localhost:8080/actuator/health

# Reset stock before test
curl -X POST http://localhost:8080/api/v1/admin/reset \
  -H "Content-Type: application/json" \
  -d '{"productId":1,"stock":10000}'

# Check JMeter logs
cat jmeter.log
```

## Database Queries for Analysis

### View All Orders
```sql
SELECT * FROM orders 
ORDER BY created_at DESC 
LIMIT 100;
```

### Orders by Strategy
```sql
SELECT strategy, COUNT(*) as total, 
       MIN(created_at) as first_order,
       MAX(created_at) as last_order
FROM orders 
GROUP BY strategy;
```

### Check for Overselling
```sql
SELECT 
    (SELECT stock FROM products WHERE id=1) as current_stock,
    COUNT(*) as total_orders,
    10000 - (SELECT stock FROM products WHERE id=1) as stock_consumed,
    COUNT(*) - (10000 - (SELECT stock FROM products WHERE id=1)) as oversold
FROM orders 
WHERE product_id = 1;
```

### Query Performance Stats
```sql
SELECT query, calls, mean_exec_time, stddev_exec_time
FROM pg_stat_statements
WHERE query LIKE '%UPDATE products%'
ORDER BY mean_exec_time DESC
LIMIT 10;
```

## Performance Tuning

### Database Connection Pool

Edit `application.yml`:
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 50    # Increase for more concurrency
      minimum-idle: 10
      connection-timeout: 30000
```

### Redis Connection Pool
```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 100      # Increase for high load
          max-idle: 20
```

### Tomcat Threads
```yaml
server:
  tomcat:
    threads:
      max: 200               # Increase for more concurrent requests
```

## Development

### Run in Debug Mode
```bash
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"
```

### Connect Debugger

IntelliJ IDEA: Run > Edit Configurations > Add Remote JVM Debug > Port 5005

### Hot Reload (Spring DevTools)

Add to `pom.xml`:
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <optional>true</optional>
</dependency>
```

## Clean Up

### Stop Application
```bash
# Ctrl+C in terminal running the app

# Or find and kill process
ps aux | grep flash-sale
kill <PID>
```

### Stop Docker Containers
```bash
cd docker
docker-compose down

# Remove volumes (WARNING: deletes all data)
docker-compose down -v
```

### Clean Maven Build
```bash
mvn clean
```

## License

This project is developed for academic purposes as part of a thesis on concurrency control in e-commerce systems.

## Author

Thesis Project - Informatics S1
University Name
2025

## Support

For questions or issues:
- Check troubleshooting section
- Review application logs: `logs/spring.log`
- Check Docker logs: `docker logs <container-name>`
```

---

### File 38: `.gitignore`
```
# Maven
target/
pom.xml.tag
pom.xml.releaseBackup
pom.xml.versionsBackup
pom.xml.next
release.properties
dependency-reduced-pom.xml
buildNumber.properties
.mvn/timing.properties
.mvn/wrapper/maven-wrapper.jar

# IntelliJ IDEA
.idea/
*.iws
*.iml
*.ipr
out/

# Eclipse
.classpath
.project
.settings/
bin/

# VSCode
.vscode/

# Logs
*.log
logs/

# OS Files
.DS_Store
Thumbs.db

# Application specific
application-local.yml
application-dev.yml

# JMeter Results
jmeter/results/*.jtl
jmeter/results/*_report/
jmeter/results/*.csv

# Test output
*.class
*.jar
*.war
*.ear

# Temporary files
*.tmp
*.temp
*.swp
*~

# Python
__pycache__/
*.py[cod]
*$py.class
.Python
venv/
env/
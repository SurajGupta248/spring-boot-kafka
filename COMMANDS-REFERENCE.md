# COMMANDS-REFERENCE.md - Common Commands

## Table of Contents
1. [Docker Compose Commands](#docker-compose-commands)
2. [Kafka CLI Commands](#kafka-cli-commands)
3. [Maven Commands](#maven-commands)
4. [MySQL Commands](#mysql-commands)
5. [Troubleshooting Commands](#troubleshooting-commands)
6. [Development Workflow](#development-workflow)

---

## Docker Compose Commands

### Service Management
```bash
# Start all services
docker-compose up -d

# Start specific service
docker-compose up -d order-service

# Stop all services
docker-compose down

# Stop specific service
docker-compose stop order-service

# Restart all services
docker-compose restart

# Restart specific service
docker-compose restart notification-service

# View running services
docker-compose ps

# Remove stopped containers
docker-compose rm

# Remove volumes (data)
docker-compose down -v

# Remove images
docker-compose down --rmi all

# Rebuild images
docker-compose build

# Rebuild specific service
docker-compose build order-service

# Scale service
docker-compose up -d --scale inventory-service=3
```

### Logs & Monitoring
```bash
# View logs all services
docker-compose logs

# View logs specific service (real-time)
docker-compose logs -f order-service

# View last N lines
docker-compose logs --tail=100 order-service

# View logs since time
docker-compose logs --since 2024-01-01T00:00:00 order-service

# View logs until time
docker-compose logs --until 2024-01-02T00:00:00 order-service
```

### Debugging
```bash
# Execute command in container
docker-compose exec order-service bash

# Execute specific command
docker-compose exec order-service curl http://localhost:8081/health

# View resource usage
docker stats

# Inspect service logs for errors
docker-compose logs order-service | grep -i error

# Check service health
docker-compose exec order-service curl -f http://localhost:8081/api/v1/orders/health
```

---

## Kafka CLI Commands

### Connection Setup
```bash
# Set Kafka bootstrap server (if not in container)
KAFKA_BOOTSTRAP_SERVER="localhost:9092"

# For Docker containers, use internal hostname
KAFKA_BOOTSTRAP_SERVER="kafka:29092"
```

### Topic Operations
```bash
# List all topics
docker exec -it kafka kafka-topics.sh \
  --list --bootstrap-server kafka:29092

# Create topic
docker exec -it kafka kafka-topics.sh \
  --create --topic order-topic \
  --bootstrap-server kafka:29092 \
  --partitions 3 \
  --replication-factor 1

# Describe topic
docker exec -it kafka kafka-topics.sh \
  --describe --topic order-topic \
  --bootstrap-server kafka:29092

# Alter topic (add partitions)
docker exec -it kafka kafka-topics.sh \
  --alter --topic order-topic \
  --partitions 6 \
  --bootstrap-server kafka:29092

# Delete topic
docker exec -it kafka kafka-topics.sh \
  --delete --topic order-topic \
  --bootstrap-server kafka:29092

# Get topic configuration
docker exec -it kafka kafka-configs.sh \
  --describe --entity-type topics \
  --entity-name order-topic \
  --bootstrap-server kafka:29092
```

### Producer Operations
```bash
# Produce messages interactively
docker exec -it kafka kafka-console-producer.sh \
  --topic order-topic \
  --broker-list kafka:29092

# Produce from file
docker exec -it kafka kafka-console-producer.sh \
  --topic order-topic \
  --broker-list kafka:29092 \
  < orders.json

# Produce with key
docker exec -it kafka kafka-console-producer.sh \
  --topic order-topic \
  --property "key.separator=:" \
  --broker-list kafka:29092

# Send message with key
# ORD-123:{"orderId":1,"customerId":42}
```

### Consumer Operations
```bash
# Consume from beginning
docker exec -it kafka kafka-console-consumer.sh \
  --topic order-topic \
  --from-beginning \
  --bootstrap-server kafka:29092

# Consume only new messages
docker exec -it kafka kafka-console-consumer.sh \
  --topic order-topic \
  --bootstrap-server kafka:29092

# Consume with consumer group
docker exec -it kafka kafka-console-consumer.sh \
  --topic order-topic \
  --group notification-group \
  --bootstrap-server kafka:29092

# Display key and value
docker exec -it kafka kafka-console-consumer.sh \
  --topic order-topic \
  --property print.key=true \
  --from-beginning \
  --bootstrap-server kafka:29092

# Consume specific number of messages
docker exec -it kafka kafka-console-consumer.sh \
  --topic order-topic \
  --max-messages 10 \
  --from-beginning \
  --bootstrap-server kafka:29092

# Consume with timeout (exit after no messages for X milliseconds)
docker exec -it kafka kafka-console-consumer.sh \
  --topic order-topic \
  --bootstrap-server kafka:29092 \
  --timeout-ms 5000
```

### Consumer Group Operations
```bash
# List consumer groups
docker exec -it kafka kafka-consumer-groups.sh \
  --list --bootstrap-server kafka:29092

# Describe consumer group
docker exec -it kafka kafka-consumer-groups.sh \
  --describe --group notification-service-group \
  --bootstrap-server kafka:29092

# Check consumer lag
docker exec -it kafka kafka-consumer-groups.sh \
  --group notification-service-group \
  --bootstrap-server kafka:29092 \
  --describe

# Reset consumer offset to earliest
docker exec -it kafka kafka-consumer-groups.sh \
  --reset-offsets --to-earliest \
  --group notification-service-group \
  --topic order-topic \
  --bootstrap-server kafka:29092 \
  --execute

# Reset offset to latest
docker exec -it kafka kafka-consumer-groups.sh \
  --reset-offsets --to-latest \
  --group notification-service-group \
  --topic order-topic \
  --bootstrap-server kafka:29092 \
  --execute

# Reset offset to specific offset
docker exec -it kafka kafka-consumer-groups.sh \
  --reset-offsets --to-offset 100 \
  --group notification-service-group \
  --topic order-topic \
  --bootstrap-server kafka:29092 \
  --execute

# Delete consumer group
docker exec -it kafka kafka-consumer-groups.sh \
  --delete --group notification-service-group \
  --bootstrap-server kafka:29092
```

### Broker Operations
```bash
# Describe broker
docker exec -it kafka kafka-broker-api-versions.sh \
  --bootstrap-server kafka:29092

# View broker config
docker exec -it kafka kafka-config.sh \
  --describe --entity-type brokers \
  --entity-name 0 \
  --bootstrap-server kafka:29092

# View replication status
docker exec -it kafka kafka-replica-verification.sh \
  --broker-list kafka:29092 \
  --topic-white-list ".*"
```

---

## Maven Commands

### Build Commands
```bash
# Clean and build
mvn clean build

# Build without tests
mvn clean package -DskipTests

# Build with tests
mvn clean package

# Build specific module
cd order-service && mvn clean package

# Compile only (don't package)
mvn clean compile

# Build and install to local repo
mvn clean install

# Build with specific profile
mvn clean package -Pproduction

# Build with custom properties
mvn clean package -Ddb.url=jdbc:mysql://prod-db:3306/order
```

### Running Applications
```bash
# Run Spring Boot application
mvn spring-boot:run

# Run with JVM arguments
mvn spring-boot:run \
  -Dspring-boot.run.jvmArguments="-Xmx1024m -Xms512m"

# Run with debug port
mvn spring-boot:run \
  -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=n,address=5005"

# Run with custom port
mvn spring-boot:run \
  -Dspring-boot.run.arguments="--server.port=9090"

# Run with custom profile
mvn spring-boot:run \
  -Dspring-boot.run.arguments="--spring.profiles.active=dev"
```

### Testing
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=OrderServiceTest

# Run specific test method
mvn test -Dtest=OrderServiceTest#testCreateOrder

# Run integration tests
mvn verify

# Generate code coverage
mvn jacoco:report

# Run with coverage
mvn clean test jacoco:report
```

### Dependency Operations
```bash
# Show dependency tree
mvn dependency:tree

# Show dependency tree for specific scope
mvn dependency:tree -Dscope=test

# Check for updates
mvn versions:display-dependency-updates

# Check for plugin updates
mvn versions:display-plugin-updates

# Analyze dependencies
mvn dependency:analyze

# Download sources
mvn dependency:sources

# Download javadocs
mvn dependency:resolve -Dclassifier=javadoc
```

### Deployment
```bash
# Build Docker image (using spotify-docker-maven-plugin)
mvn clean package docker:build

# Build and push to registry
mvn clean package docker:build docker:push

# Deploy to Docker
mvn docker:run
```

---

## MySQL Commands

### Container Management
```bash
# Start MySQL container
docker run -d -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=order_db \
  --name mysql-order \
  mysql:8.0

# Execute MySQL CLI in container
docker exec -it mysql-order mysql -u root -proot

# View container status
docker ps -a | grep mysql

# Stop container
docker stop mysql-order

# Start stopped container
docker start mysql-order
```

### Database Operations
```bash
# Connect to database
mysql -h localhost -u root -proot -D order_db

# Connect via docker-compose
docker-compose exec mysql-order-db mysql -u root -proot

# Show databases
SHOW DATABASES;

# Use database
USE order_db;

# Show tables
SHOW TABLES;

# Show table structure
DESCRIBE orders;
SHOW CREATE TABLE orders;

# Show character set
SHOW CHARACTER SET;

# Change character set
ALTER DATABASE order_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### Query Operations
```bash
# Show all records
SELECT * FROM orders;

# Show recent records
SELECT * FROM orders ORDER BY created_at DESC LIMIT 10;

# Show with filtering
SELECT * FROM orders WHERE customer_id = 1;

# Count records
SELECT COUNT(*) FROM orders;

# Show with aggregation
SELECT status, COUNT(*) as count FROM orders GROUP BY status;

# Show table size
SELECT 
  TABLE_NAME,
  ROUND(((DATA_LENGTH + INDEX_LENGTH) / 1024 / 1024), 2) AS size_mb
FROM INFORMATION_SCHEMA.TABLES
WHERE TABLE_SCHEMA = 'order_db';

# Show slow queries
SHOW PROCESSLIST;

# Show query execution plan
EXPLAIN SELECT * FROM orders WHERE customer_id = 1;
```

### Backup & Restore
```bash
# Dump database
mysqldump -u root -proot order_db > order_db_backup.sql

# Dump all databases
mysqldump -u root -proot --all-databases > all_databases_backup.sql

# Dump with compression
mysqldump -u root -proot order_db | gzip > order_db_backup.sql.gz

# Restore database
mysql -u root -proot order_db < order_db_backup.sql

# Restore from compressed file
gunzip < order_db_backup.sql.gz | mysql -u root -proot order_db

# Incremental backup
mysqldump -u root -proot order_db --single-transaction --flush-logs --master-data=2 > order_db_incremental.sql
```

---

## Troubleshooting Commands

### Network Diagnostics
```bash
# Test connectivity
curl -v http://localhost:8081/api/v1/orders/health

# Test with timeout
curl --connect-timeout 5 http://localhost:8081/api/v1/orders/health

# Check which service is listening on port
netstat -tuln | grep 8081  # Linux/macOS
netstat -ano | findstr :8081  # Windows

# Check DNS resolution
nslookup localhost
```

### Container Diagnostics
```bash
# View container resource usage
docker stats

# View container network
docker network ls
docker network inspect microservices-network

# View container logs errors only
docker-compose logs order-service | grep -i error

# View container environmental variables
docker exec order-service env

# Check container connectivity
docker exec order-service ping kafka

# Test Kafka connectivity from service
docker exec order-service nc -zv kafka 29092
```

### Database Diagnostics
```bash
# Check MySQL connectivity
docker exec mysql-order-db mysql -u root -proot -e "SELECT 1;"

# Check MySQL version
docker exec mysql-order-db mysql -u root -proot -e "SELECT VERSION();"

# Check MySQL processes
docker exec mysql-order-db mysql -u root -proot -e "SHOW PROCESSLIST;"

# Check MySQL variables
docker exec mysql-order-db mysql -u root -proot -e "SHOW VARIABLES LIKE 'max%';"

# Monitor MySQL in real-time
docker exec -it mysql-order-db mysqladmin -u root -proot -i 1 status
```

### Kafka Diagnostics
```bash
# Check Kafka broker is running
docker exec kafka kafka-broker-api-versions.sh --bootstrap-server kafka:29092

# Check topic exists
docker exec kafka kafka-topics.sh --list --bootstrap-server kafka:29092

# Check consumer group lag
docker exec kafka kafka-consumer-groups.sh \
  --describe --group notification-service-group \
  --bootstrap-server kafka:29092

# Monitor topic in real-time
docker exec kafka kafka-console-consumer.sh \
  --topic order-topic \
  --from-beginning \
  --bootstrap-server kafka:29092

# Check broker configuration
docker exec kafka kafka-broker-api-versions.sh --bootstrap-server kafka:29092
```

---

## Development Workflow

### Quick Development Setup
```bash
# Start only dependencies
docker-compose up -d kafka zookeeper mysql-order-db mysql-notification-db mysql-inventory-db

# Run service from IDE in development mode
cd order-service
mvn spring-boot:run -Dspring.profiles.active=dev

# In another terminal, run notification service
cd notification-service
mvn spring-boot:run -Dspring.profiles.active=dev

# In another terminal, run inventory service
cd inventory-service
mvn spring-boot:run -Dspring.profiles.active=dev
```

### Testing Workflow
```bash
# Run all tests
mvn clean test

# Run tests with coverage
mvn clean test jacoco:report

# View coverage report
open target/site/jacoco/index.html  # macOS
firefox target/site/jacoco/index.html  # Linux
start target/site/jacoco/index.html  # Windows
```

### Production Deployment
```bash
# Build all services
./build-all.sh  # or build-all.bat on Windows

# Build Docker images
docker-compose build

# Start all services
docker-compose up -d

# Verify all services are healthy
docker-compose ps

# Check logs for errors
docker-compose logs | grep -i error

# Push to registry
docker tag order-service:latest myregistry/order-service:1.0.0
docker push myregistry/order-service:1.0.0
```



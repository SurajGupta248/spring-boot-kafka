# Spring Boot Kafka Microservices - Complete Documentation

## Table of Contents
1. [Project Overview](#project-overview)
2. [Architecture](#architecture)
3. [Prerequisites](#prerequisites)
4. [Project Setup](#project-setup)
5. [Running the Project](#running-the-project)
6. [API Endpoints](#api-endpoints)
7. [Kafka Concepts](#kafka-concepts)
8. [Advanced Features](#advanced-features)
9. [Troubleshooting](#troubleshooting)
10. [Interview Questions](#interview-questions)

---

## Project Overview

This is a **production-grade microservices architecture** built with:
- **Java 17** with Spring Boot 3.2.0
- **Apache Kafka** for asynchronous event-driven communication
- **MySQL 8.0** for data persistence
- **Docker & Docker Compose** for containerization
- **Spring Data JPA** for database access
- **REST APIs** with OpenAPI/Swagger documentation

### Business Flow

```
Client → Order Service → MySQL DB ↘
                                    Kafka Topic (order-topic) → Notification Service
                                                              → Inventory Service
```

### Services

1. **Order Service** (Port: 8081)
   - Accepts customer orders via REST API
   - Stores orders in MySQL database
   - Publishes `OrderCreatedEvent` to Kafka

2. **Notification Service** (Port: 8082)
   - Consumes `OrderCreatedEvent` from Kafka
   - Sends Email and SMS notifications
   - Logs notification delivery status

3. **Inventory Service** (Port: 8083)
   - Consumes `OrderCreatedEvent` from Kafka
   - Updates product stock quantity
   - Logs inventory updates

---

## Architecture

### High-Level Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         API CLIENT                               │
└────────────────────────────┬────────────────────────────────────┘
                             │
                    POST /api/v1/orders
                             │
    ┌────────────────────────▼────────────────────────────────────┐
    │                   ORDER SERVICE (8081)                       │
    │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────┐  │
    │  │  Controller  │→ │  Service     │→ │  Repository      │  │
    │  └──────────────┘  └──────────────┘  └──────────┬───────┘  │
    │                                                   │          │
    │                                          ┌────────▼────────┐ │
    │                                          │  MySQL (order)  │ │
    │                                          └─────────────────┘ │
    │                                                   │          │
    │                          ┌────────────────────────┘          │
    │                          │ Publishes Event                   │
    │                          ▼                                   │
    │                    KafkaTemplate                            │
    └─────────────────────────┬───────────────────────────────────┘
                              │
                ┌─────────────┴─────────────┐
    ┌───────────▼─────────┐    ┌───────────▼─────────────┐
    │   Kafka Broker      │    │   Zookeeper             │
    │   (Topic: order)    │    │   (Coordination)        │
    └─────────┬───────────┘    └─────────────────────────┘
              │
    ┌─────────┴────────────────────────────────────────┐
    │                                                  │
    │  ┌──────────────────────┐  ┌──────────────────────────┐
    │  │ NOTIFICATION SERVICE │  │ INVENTORY SERVICE       │
    │  │ (Port: 8082)         │  │ (Port: 8083)            │
    │  │                      │  │                         │
    │  │ @KafkaListener       │  │ @KafkaListener          │
    │  │ ┌────────────────┐   │  │ ┌────────────────────┐   │
    │  │ │SendEmail/SMS   │   │  │ │UpdateInventory     │   │
    │  │ └────────────────┘   │  │ └────────────────────┘   │
    │  │      │               │  │      │                   │
    │  │      ▼               │  │      ▼                   │
    │  │ MySQL (notification) │  │ MySQL (inventory)       │
    │  └──────────────────────┘  └──────────────────────────┘
    │
    └──────────────────────────────────────────────────────────┘
```

### Layered Architecture (Per Service)

```
┌─────────────────────────────────┐
│    REST Controller Layer        │  (HTTP endpoints)
├─────────────────────────────────┤
│    Service Layer                │  (Business Logic)
├─────────────────────────────────┤
│    Repository Layer             │  (Data Access)
├─────────────────────────────────┤
│    Entity & Domain Layer        │  (Data Models)
├─────────────────────────────────┤
│    Database (MySQL)             │  (Persistence)
└─────────────────────────────────┘
```

---

## Prerequisites

- Java 17 or higher
- Maven 3.8.1 or higher
- Docker & Docker Compose
- MySQL 8.0
- Apache Kafka 7.5.0
- Git

---

## Project Setup

### Step 1: Clone/Download the Project

```bash
cd D:\workspace\spring-boot-kafka
```

### Step 2: Project Structure

```
spring-boot-kafka/
├── pom.xml                              # Parent POM
├── docker-compose.yml                   # Docker Compose configuration
├── scripts/
│   ├── init-order-db.sql               # Order database initialization
│   ├── init-notification-db.sql        # Notification database initialization
│   └── init-inventory-db.sql           # Inventory database initialization
├── order-service/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── src/main/java/com/ecommerce/orderservice/
│   │   ├── OrderServiceApplication.java
│   │   ├── controller/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── entity/
│   │   ├── dto/
│   │   ├── exception/
│   │   ├── enums/
│   │   └── config/
│   └── src/main/resources/
│       └── application.yml
├── notification-service/
│   ├── pom.xml
│   ├── Dockerfile
│   ├── src/main/java/com/ecommerce/notificationservice/
│   └── src/main/resources/
│       └── application.yml
└── inventory-service/
    ├── pom.xml
    ├── Dockerfile
    ├── src/main/java/com/ecommerce/inventoryservice/
    └── src/main/resources/
        └── application.yml
```

### Step 3: Build the Project

**Option 1: Using Docker Compose (Recommended)**

```bash
# Navigate to project root
cd D:\workspace\spring-boot-kafka

# Run all services with Docker Compose
docker-compose up -d

# Check status
docker-compose ps
```

**Option 2: Build Services Individually**

```bash
# Build parent POM
cd D:\workspace\spring-boot-kafka
mvn clean install

# Build individual services
cd order-service
mvn clean package

cd ../notification-service
mvn clean package

cd ../inventory-service
mvn clean package
```

---

## Running the Project

### Option 1: Using Docker Compose (Easiest)

```bash
# Start all services
docker-compose up -d

# View logs
docker-compose logs -f order-service
docker-compose logs -f notification-service
docker-compose logs -f inventory-service

# Stop all services
docker-compose down

# Remove volumes
docker-compose down -v
```

### Option 2: Running Services Locally

#### Terminal 1: Start Zookeeper
```bash
# Windows - Using Docker
docker run -d -p 2181:2181 --name zookeeper confluentinc/cp-zookeeper:7.5.0 \
  -e ZOOKEEPER_CLIENT_PORT=2181
```

#### Terminal 2: Start Kafka
```bash
# Windows - Using Docker
docker run -d -p 9092:9092 --name kafka \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  -e KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=PLAINTEXT:PLAINTEXT \
  -e KAFKA_INTER_BROKER_LISTENER_NAME=PLAINTEXT \
  confluentinc/cp-kafka:7.5.0
```

#### Terminal 3: Start MySQL Databases
```bash
# Docker
docker run -d -p 3306:3306 --name mysql-order \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=order_db \
  mysql:8.0

docker run -d -p 3307:3306 --name mysql-notification \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=notification_db \
  mysql:8.0

docker run -d -p 3308:3306 --name mysql-inventory \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=inventory_db \
  mysql:8.0
```

#### Terminal 4: Start Order Service
```bash
cd order-service
mvn spring-boot:run
```

#### Terminal 5: Start Notification Service
```bash
cd notification-service
mvn spring-boot:run
```

#### Terminal 6: Start Inventory Service
```bash
cd inventory-service
mvn spring-boot:run
```

---

## API Endpoints

### Order Service (Port: 8081)

#### 1. Create Order
```bash
POST /api/v1/orders
Content-Type: application/json

{
  "customer_id": 1,
  "customer_email": "customer@example.com",
  "customer_phone": "+1234567890",
  "product_id": 101,
  "product_name": "Laptop",
  "quantity": 2,
  "unit_price": 999.99,
  "shipping_address": "123 Main St, City, State",
  "notes": "First time order"
}
```

**Response:**
```json
{
  "id": 1,
  "customer_id": 1,
  "customer_email": "customer@example.com",
  "order_reference": "ORD-1704067200000-A1B2C3D4",
  "product_name": "Laptop",
  "quantity": 2,
  "unit_price": 999.99,
  "total_amount": 1999.98,
  "status": "PENDING",
  "created_at": "2024-01-01T10:00:00",
  "message": "Order created successfully and sent for processing"
}
```

#### 2. Get Order by ID
```bash
GET /api/v1/orders/{orderId}
```

#### 3. Get Orders by Customer
```bash
GET /api/v1/orders/customer/{customerId}
```

#### 4. Get Order by Reference
```bash
GET /api/v1/orders/ref/{orderReference}
```

#### 5. Health Check
```bash
GET /api/v1/orders/health
```

### Notification Service (Port: 8082)

#### 1. Health Check
```bash
GET /api/v1/notifications/health
```

#### 2. Service Info
```bash
GET /api/v1/notifications/info
```

### Inventory Service (Port: 8083)

#### 1. Get Inventory Quantity
```bash
GET /api/v1/inventory/{productId}
```

#### 2. Health Check
```bash
GET /api/v1/inventory/health
```

#### 3. Service Info
```bash
GET /api/v1/inventory/info
```

---

## Kafka Concepts

### 1. Topics

**What is a Topic?**
- A topic is a category or feed name to which records are published
- Think of it as a queue in a messaging system
- Producers write to topics, consumers read from topics

**In Our Project:**
- Topic Name: `order-topic`
- Partitions: 1 (for simplicity)
- Replication Factor: 1 (for local development)

**Create Topic (Manual):**
```bash
# Inside Kafka container
kafka-topics --create --topic order-topic \
  --bootstrap-server localhost:9092 \
  --partitions 3 \
  --replication-factor 1
```

### 2. Partitions

**What are Partitions?**
- Each topic is divided into partitions
- Partitions allow parallel processing
- Each partition is an ordered sequence of messages
- Partition key determines which partition a message goes to

**Benefits:**
- **Scalability**: Distribute load across multiple partitions
- **Parallelism**: Multiple consumers can process different partitions
- **Performance**: Faster throughput with multiple partitions

**Example:**
```
Topic: order-topic
├── Partition 0: [Msg1, Msg2, Msg3]
├── Partition 1: [Msg4, Msg5, Msg6]
└── Partition 2: [Msg7, Msg8, Msg9]
```

### 3. Offsets

**What is an Offset?**
- Unique sequential ID for each message in a partition
- Identifies the position of a message in a partition
- Consumer keeps track of current offset

**How It Works:**
```
Partition Timeline:
Offset: 0    1    2    3    4    5    6
        │    │    │    │    │    │    │
Msg:    [ORD1][ORD2][ORD3][ORD4][ORD5][ORD6]
                           ▲
                    Consumer Committed Offset (3)
                    = Next message from offset 4
```

**Consumer Offset Management:**
- **auto.offset.reset = earliest**: Start from beginning if no offset
- **auto.offset.reset = latest**: Start from end (skip old messages)
- **auto.offset.reset = none**: Fail if no offset found

### 4. Consumer Groups

**What is a Consumer Group?**
- A logical grouping of consumers that work together
- Each partition is assigned to only ONE consumer in a group
- Multiple groups can read from same topic independently

**Benefits:**
- **Load Distribution**: Messages distributed among group members
- **High Availability**: If one consumer fails, others take over
- **Independent Processing**: Each group maintains own offset

**In Our Project:**
```
Topic: order-topic (3 partitions)

Consumer Group 1: notification-service-group
├── Notification Consumer 1 → Partition 0
├── Notification Consumer 2 → Partition 1
└── Notification Consumer 3 → Partition 2

Consumer Group 2: inventory-service-group
├── Inventory Consumer 1 → Partition 0
├── Inventory Consumer 2 → Partition 1
└── Inventory Consumer 3 → Partition 2
```

### 5. Producer

**What is a Producer?**
- Application that publishes/writes messages to Kafka topics
- Sends messages asynchronously
- Receives acknowledgment after message is stored

**Producer Configuration in Order Service:**
```yaml
spring:
  kafka:
    producer:
      acks: all                    # Wait for all replicas
      retries: 3                   # Retry on failure
      linger-ms: 10               # Wait for batch
      batch-size: 16384           # Batch size
      properties:
        enable.idempotence: true   # Exactly-once semantics
```

**Code Example:**
```java
kafkaTemplate.send(message);  // Asynchronous send
```

### 6. Consumer

**What is a Consumer?**
- Application that reads/subscribes to Kafka topics
- Processes messages in order within partition
- Maintains offset to track progress

**Consumer Configuration in Notification Service:**
```yaml
spring:
  kafka:
    consumer:
      group-id: notification-service-group
      auto-offset-reset: earliest  # Start from beginning
      enable-auto-commit: false    # Manual commit
      max-poll-records: 500        # Batch size
```

**Code Example:**
```java
@KafkaListener(topics = "order-topic", groupId = "notification-service-group")
public void consumeOrderEvent(OrderCreatedEvent event) {
    // Process event
}
```

### 7. Brokers

**What is a Broker?**
- A Kafka server that stores and manages topics/partitions
- Handles producer and consumer requests
- Communicates with Zookeeper for coordination

**Cluster:**
```
Kafka Cluster
├── Broker 1 (localhost:9092)
├── Broker 2 (localhost:9093)
└── Broker 3 (localhost:9094)
```

### 8. Zookeeper

**What is Zookeeper?**
- Coordinates Kafka cluster
- Manages broker leadership
- Maintains consumer group metadata
- Manages configuration

**Responsibilities:**
- Broker election and coordination
- Topic configuration management
- Consumer group management
- Health monitoring

---

## Advanced Features

### 1. Exactly-Once Semantics (Idempotency)

**Why Important?**
Ensures each message is processed exactly once, even if:
- Producer retries
- Consumer retries
- Broker failures

**Implementation in Order Service:**
```java
configProps.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
configProps.put(ProducerConfig.MAX_IN_FLIGHT_REQUESTS_PER_CONNECTION, 5);
```

**How It Works:**
```
Message with ID: ORD-123
├── First Send: Broker stores + returns ACK
├── Timeout, Producer Retries
├── Broker sees same message ID
└── Returns ACK without storing duplicate
```

### 2. Dead Letter Topic (DLT)

**Use Case:**
When a message fails to process after retries

**Implementation:**
```java
factory.setCommonErrorHandler(
    new DeadLetterPublishingRecoverer(
        kafkaTemplate,
        new TopicPartitionOffset("order-topic-dlt", null)
    )
);
```

**Flow:**
```
order-topic → Failed Msg → DLT (order-topic-dlt)
                 ↓
            Max Retries Exceeded
                 ↓
            Move to DLT for debugging
```

### 3. Partitioning Strategy

**Key-Based Partitioning (in Order Service):**
```java
Message<OrderCreatedEvent> message = MessageBuilder
    .withPayload(event)
    .setHeader(KafkaHeaders.MESSAGE_KEY, order.getOrderReference())
    .build();
```

**Benefits:**
- Messages with same key go to same partition
- Maintains order for same customer
- Data locality

### 4. Correlation ID (Distributed Tracing)

**Use Case:**
Track a single order across multiple services

**Implementation:**
```java
String correlationId = UUID.randomUUID().toString();
message.setHeader("correlationId", correlationId);

// Log in all services with correlationId
log.info("Processing order [correlationId: {}]", correlationId);
```

**Benefits:**
- Request tracking across services
- Debugging end-to-end flow
- Performance monitoring

### 5. Manual Acknowledgment

**Why Manual?**
- Ensures message is not lost
- Only commit offset after successful processing

**Implementation:**
```java
@KafkaListener(...)
public void consume(..., Acknowledgment acknowledgment) {
    try {
        // Process message
        processOrder(event);
        
        // Acknowledge only after successful processing
        acknowledgment.acknowledge();
    } catch (Exception e) {
        // Don't acknowledge - message will be retried
        throw e;
    }
}
```

**Flow:**
```
Consumer Receives Message
        ↓
    Process
        ↓
Success? → Yes → Commit Offset → Ready for Next
        ↓       
        No → Requeue Message (retry)
```

### 6. Error Handling with Backoff

**Configuration:**
```java
factory.setCommonErrorHandler(
    new SeekToCurrentErrorHandler(new FixedBackOff(1000, 3))
);
```

**What Happens:**
```
Message Processing Fails
        ↓
Wait 1000ms (Backoff)
        ↓
Retry 1 → Still fails
        ↓
Wait 1000ms
        ↓
Retry 2 → Still fails
        ↓
Wait 1000ms
        ↓
Retry 3 → Still fails
        ↓
Seek to current offset (don't advance) → Will retry on next poll
```

---

## Troubleshooting

### Issue 1: Connection Refused to Kafka

**Error Message:**
```
KafkaProducerCallback - Exception: org.apache.kafka.common.errors.TimeoutException
```

**Solution:**
```bash
# Check Kafka container status
docker-compose ps

# View Kafka logs
docker-compose logs kafka

# Restart Kafka
docker-compose restart kafka

# Verify connection
docker exec -it kafka kafka-broker-api-versions.sh --bootstrap-server kafka:29092
```

### Issue 2: Messages Not Being Consumed

**Causes:**
- Consumer group not created
- Topic doesn't exist
- Consumer not running

**Solution:**
```bash
# List topics
docker exec -it kafka kafka-topics.sh --list --bootstrap-server kafka:29092

# Create topic if missing
docker exec -it kafka kafka-topics.sh --create --topic order-topic \
  --bootstrap-server kafka:29092 --partitions 3

# Check consumer groups
docker exec -it kafka kafka-consumer-groups.sh --list --bootstrap-server kafka:29092

# Check consumer lag
docker exec -it kafka kafka-consumer-groups.sh \
  --group notification-service-group \
  --bootstrap-server kafka:29092 \
  --describe
```

### Issue 3: Database Connection Failed

**Error Message:**
```
java.sql.SQLException: Access denied for user 'root'@'localhost'
```

**Solution:**
```bash
# Check MySQL container
docker-compose logs mysql-order-db

# Verify credentials in application.yml
# Check MySQL port mapping
docker-compose ps

# Try manual connection
mysql -h localhost -P 3306 -u root -proot -D order_db
```

### Issue 4: Duplicate Message Processing

**Cause:**
Idempotency not properly implemented

**Solution:**
```java
// Add unique constraint on order reference
@Column(name = "order_reference", unique = true)
private String orderReference;

// Or use correlation ID for deduplication
Map<String, Boolean> processedMessages = new ConcurrentHashMap<>();

if (processedMessages.containsKey(correlationId)) {
    return; // Already processed
}
processedMessages.put(correlationId, true);
```

---

## Interview Questions

### Kafka Fundamentals

**Q1: What is Apache Kafka?**
A: Apache Kafka is a distributed event streaming platform built for:
- Publishing and subscribing to streams of records
- Storing streams of records in a fault-tolerant durable way
- Processing streams of records as they occur

**Q2: Explain the difference between Kafka and RabbitMQ**
A: 
| Feature | Kafka | RabbitMQ |
|---------|-------|----------|
| Architecture | Distributed log | Message broker |
| Throughput | High (millions/sec) | Medium |
| Latency | Higher | Lower |
| Persistence | Always | Optional |
| Ordering | Per partition | Queue level |
| Use Case | Event streaming | Task queues |

**Q3: What is the significance of the partition key?**
A: 
- Determines which partition message is sent to
- Ensures messages with same key stay in order
- Enables data locality and co-location
- Example: `order.getOrderReference()` as key ensures all messages for an order go to same partition

**Q4: Explain offset and its role in Kafka**
A:
- Unique sequential ID for each message in a partition
- Consumer tracks current offset to know which message to read next
- Enables resuming from last processed message after failure
- Each consumer group maintains separate offsets

**Q5: What is the role of Zookeeper in Kafka?**
A:
- Coordinates Kafka cluster
- Manages broker leadership election
- Maintains consumer group metadata
- Stores configuration
- Note: Kafka 3.0+ moving to KRaft (no Zookeeper)

### Microservices & Event-Driven Architecture

**Q6: How does event-driven architecture improve loose coupling?**
A:
- Services don't call each other directly
- Services publish events they care about
- Other services subscribe to these events
- Services don't need to know about consumers
- Easy to add new services without changing existing ones

**Q7: Explain the value of async communication over sync REST calls**
A:
```
Sync (REST):
Client blocks waiting → Slow response times
All services must be up → Cascading failures

Async (Event-Driven):
Client returns immediately → Fast response times
Services can process later → Resilient
Decoupled
```

**Q8: What are idempotent operations and why are they important?**
A:
- Operation produces same result even if executed multiple times
- Critical for distributed systems with retries
- Example: "Deduct $100 from account" must be idempotent
- Use correlation IDs to prevent duplicate processing

### Production Considerations

**Q9: How would you handle message ordering in a distributed system?**
A:
- Use same partition key for related events
- Example: All events for same order → same partition
- Single partition → messages processed in order
- Trade-off: Limited parallelism for single partition

**Q10: How would you implement distributed tracing?**
A:
- Use correlation IDs across all services
- Log correlation ID with every log statement
- Pass correlation ID in Kafka headers
- Aggregate logs by correlation ID
- Use ELK stack or similar for analysis

**Q11: What is the Circuit Breaker pattern and when to use it?**
A:
- Prevents cascading failures
- States: Closed → Open → Half-Open
- Use when calling external services
- Example: Notification service → Email API

**Q12: How to handle backpressure in Kafka?**
A:
```
Producer too fast → Consumer falling behind
Solution:
- Increase consumer instances
- Increase partitions
- Batch messages
- Implement backpressure mechanism
```

### Performance & Optimization

**Q13: How would you optimize Kafka performance?**
A:
- Tune batch size and linger time
- Increase partitions for parallelism
- Use compression (snappy/lz4)
- Monitor consumer lag
- Tune thread pool size

**Q14: What is consumer lag and how to monitor it?**
A:
- Difference between producer offset and consumer offset
- High lag indicates slow consumers
- Monitor with:
  ```bash
  kafka-consumer-groups.sh --describe --group group-name
  ```
- Set alerts if lag exceeds threshold

**Q15: How would you handle schema evolution in Kafka?**
A:
- Use Avro or Protobuf for strongly typed schemas
- Store schema in Schema Registry
- Support backward and forward compatibility
- Version events for breaking changes

---

## Docker Commands

```bash
# Build services
docker-compose build

# Start services
docker-compose up -d

# Stop services
docker-compose down

# View logs
docker-compose logs -f service-name

# Execute command in container
docker-compose exec service-name /bin/bash

# Remove volumes
docker-compose down -v

# Rebuild specific service
docker-compose up -d --build service-name

# Scale service
docker-compose up -d --scale service-name=3
```

## Kafka CLI Commands

```bash
# Create topic
kafka-topics.sh --create --topic order-topic \
  --bootstrap-server localhost:9092 \
  --partitions 3 --replication-factor 1

# List topics
kafka-topics.sh --list --bootstrap-server localhost:9092

# Describe topic
kafka-topics.sh --describe --topic order-topic \
  --bootstrap-server localhost:9092

# List consumer groups
kafka-consumer-groups.sh --list --bootstrap-server localhost:9092

# Describe consumer group
kafka-consumer-groups.sh --describe \
  --group notification-service-group \
  --bootstrap-server localhost:9092

# Reset consumer offset
kafka-consumer-groups.sh --reset-offsets --to-earliest \
  --group notification-service-group \
  --topic order-topic \
  --bootstrap-server localhost:9092 --execute

# Consume messages
kafka-console-consumer.sh --topic order-topic \
  --from-beginning --bootstrap-server localhost:9092

# Produce message
kafka-console-producer.sh --topic order-topic \
  --broker-list localhost:9092
```

## Production Best Practices

1. **Security**
   - Enable authentication (SASL)
   - Use TLS/SSL
   - Implement ACLs
   - Store credentials in secrets manager

2. **Monitoring**
   - Monitor broker metrics
   - Track consumer lag
   - Set up alerts for lag > threshold
   - Monitor error rates

3. **Disaster Recovery**
   - Backup Kafka data
   - Multi-region replication
   - Regular disaster recovery drills
   - Document RTO/RPO

4. **Data Management**
   - Set appropriate retention policies
   - Archive old data
   - Implement data encryption
   - GDPR/compliance considerations

5. **Performance**
   - Monitor JVM heap usage
   - Tune network buffers
   - Use compression
   - Optimize partition count

---

## Next Steps

1. **Add API Gateway**: Implement Spring Cloud Gateway
2. **Add Circuit Breaker**: Integrate Resilience4j
3. **Add Caching**: Implement Redis cache
4. **Add Monitoring**: Integrate Prometheus and Grafana
5. **Add Service Discovery**: Add Eureka or Consul
6. **Add Configuration Server**: Implement config-server
7. **Add Distributed Tracing**: Add Sleuth and Zipkin
8. **Add Testing**: Add integration and contract tests

---

## Support & Resources

- [Apache Kafka Documentation](https://kafka.apache.org/documentation/)
- [Spring Kafka Documentation](https://docs.spring.io/spring-kafka/docs/current/reference/html/)
- [Docker Documentation](https://docs.docker.com/)
- [MySQL Documentation](https://dev.mysql.com/doc/)

---

**Last Updated**: January 2024
**Version**: 1.0.0


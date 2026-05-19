# PRODUCTION-BEST-PRACTICES.md

## Production-Level Deployment Guide

### 1. Security Best Practices

#### Enable SASL Authentication
```yaml
# Server configuration (kafka-broker)
listeners=PLAINTEXT://0.0.0.0:9092,SASL_PLAINTEXT://0.0.0.0:9093
security.inter.broker.protocol=SASL_PLAINTEXT
sasl.mechanism.inter.broker.protocol=PLAIN
sasl.enabled.mechanisms=PLAIN

# Client configuration (application.yml)
spring:
  kafka:
    security:
      protocol: SASL_PLAINTEXT
    sasl:
      mechanism: PLAIN
      jaas-config: >
        org.apache.kafka.common.security.plain.PlainLoginModule required 
        username="user" password="password";
```

#### Enable TLS/SSL
```yaml
spring:
  kafka:
    security:
      protocol: SASL_SSL
    ssl:
      key-store-location: classpath:kafka.client.keystore.jks
      key-store-password: password
      trust-store-location: classpath:kafka.client.truststore.jks
      trust-store-password: password
```

#### Database Password Management
```yaml
spring:
  datasource:
    password: ${DB_PASSWORD}  # From environment variable
    url: ${DB_URL}
```

### 2. Monitoring & Observability

#### Prometheus Metrics
```yaml
# application.yml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  metrics:
    export:
      prometheus:
        enabled: true
  endpoint:
    health:
      show-details: always
```

#### Key Metrics to Monitor
```
# Kafka Producer
kafka.producer.record-send-total
kafka.producer.record-error-total
kafka.producer.record-retry-total

# Kafka Consumer
kafka.consumer.records-lag
kafka.consumer.records-lag-max
kafka.consumer.records-consumed-total
kafka.consumer.records-unconfirmed-max

# Application
http.requests
jvm.memory.used
jvm.threads.live
database.connection.pool.usage
```

#### Custom Metrics Example
```java
@Component
public class OrderMetrics {
    private final MeterRegistry meterRegistry;
    
    public OrderMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }
    
    public void recordOrderCreated() {
        Counter.builder("orders.created.total")
            .description("Total orders created")
            .register(meterRegistry)
            .increment();
    }
}
```

### 3. Logging Best Practices

#### Structured Logging with ELK Stack
```java
@Slf4j
@Service
public class OrderService {
    
    public OrderResponse createOrder(OrderRequest request) {
        String correlationId = UUID.randomUUID().toString();
        
        MDC.put("correlationId", correlationId);
        MDC.put("customerId", request.getCustomerId());
        MDC.put("timestamp", LocalDateTime.now().toString());
        
        try {
            log.info("Creating order", new ILoggingEvent() {
                @Override
                public Map<String, String> getMDCPropertyMap() {
                    return MDC.getCopyOfContextMap();
                }
            });
            
            // Business logic
            
        } finally {
            MDC.clear();
        }
    }
}
```

#### Log Configuration (logback-spring.xml)
```xml
<configuration>
    <!-- Console Appender -->
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>
                %d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} [%X{correlationId}] - %msg%n
            </pattern>
        </encoder>
    </appender>
    
    <!-- File Appender (Rotating) -->
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/order-service.log</file>
        <encoder>
            <pattern>
                %d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} [%X{correlationId}] - %msg%n
            </pattern>
        </encoder>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/order-service.%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>10MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
    </appender>
    
    <root level="INFO">
        <appender-ref ref="CONSOLE"/>
        <appender-ref ref="FILE"/>
    </root>
</configuration>
```

### 4. Resilience & Fault Tolerance

#### Circuit Breaker Pattern
```java
@Service
public class NotificationService {
    
    @CircuitBreaker(
        name = "emailService",
        fallbackMethod = "emailFallback"
    )
    @Retry(name = "emailService")
    @Timeout(name = "emailService")
    public void sendEmail(String email, String body) {
        // Call email service
        emailServiceClient.sendEmail(email, body);
    }
    
    public void emailFallback(String email, String body, Exception e) {
        log.warn("Email service failed, fallback activated: {}", e.getMessage());
        // Queue for retry later
        saveEmailForRetry(email, body);
    }
}

// resilience4j-configs.yml
resilience4j:
  circuitbreaker:
    instances:
      emailService:
        registerHealthIndicator: true
        failureRateThreshold: 50
        minimumNumberOfCalls: 5
        automaticTransitionFromOpenToHalfOpenEnabled: true
        waitDurationInOpenState: 5000
        permittedNumberOfCallsInHalfOpenState: 3
        slowCallRateThreshold: 100
        slowCallDurationThreshold: 30000
```

#### Retry Configuration
```java
@Retry(
    name = "kafkaProducer",
    fallback = "retryFallback"
)
public void publishEvent(OrderCreatedEvent event) {
    kafkaTemplate.send(TOPIC, event);
}

// resilience4j-configs.yml
resilience4j:
  retry:
    instances:
      kafkaProducer:
        maxAttempts: 3
        waitDuration: 1000
        retryExceptions:
          - java.net.ConnectException
          - org.apache.kafka.common.errors.TimeoutException
```

### 5. Database Optimization

#### Connection Pooling
```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 20
      minimum-idle: 5
      idle-timeout: 600000
      connection-timeout: 30000
      max-lifetime: 1800000
      auto-commit: true
      leak-detection-threshold: 60000
```

#### Query Optimization
```java
// Use Projections for large datasets
public interface OrderProjection {
    Long getId();
    String getOrderReference();
    BigDecimal getTotalAmount();
}

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<OrderProjection> findAllOrderProjections();
}

// Use Pagination
Pageable pageable = PageRequest.of(0, 100, Sort.by("id").descending());
Page<Order> orders = orderRepository.findAll(pageable);
```

#### Caching Strategy
```java
@Service
@CacheConfig(cacheNames = "orders")
public class OrderService {
    
    @Cacheable(key = "#id")
    public OrderResponse getOrderById(Long id) {
        return mapToResponse(orderRepository.findById(id));
    }
    
    @CacheEvict(key = "#result.id", condition = "#result != null")
    public OrderResponse createOrder(OrderRequest request) {
        // Create order
    }
}

# Cache Configuration
spring:
  cache:
    type: redis
    redis:
      time-to-live: 3600000  # 1 hour
```

### 6. Deployment Strategy

#### Blue-Green Deployment
```yaml
# docker-compose-blue-green.yml
version: '3.8'

services:
  order-service-blue:
    image: order-service:v1.0
    environment:
      ACTIVE_VERSION: blue
    ports:
      - "8081:8081"
  
  order-service-green:
    image: order-service:v2.0
    environment:
      ACTIVE_VERSION: green
    ports:
      - "8084:8081"
  
  lb:  # Load Balancer
    image: nginx:latest
    ports:
      - "80:80"
    volumes:
      - ./nginx.conf:/etc/nginx/nginx.conf
```

#### Rolling Deployment with Docker Compose
```bash
#!/bin/bash
# Deploy new version gradually

docker-compose up -d --scale order-service=3
sleep 30  # Wait for startup

# Health check each instance
for i in {1..3}; do
  curl -f http://localhost:8081/health || exit 1
done

# Remove old version
docker-compose rm -f old-order-service
```

### 7. Database Migration

#### Flyway Integration
```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
    <version>9.22.0</version>
</dependency>
```

```yaml
# application.yml
spring:
  flyway:
    enabled: true
    locations: classpath:db/migration
    baselineOnMigrate: true
```

Migration file: `V1__Initial_Schema.sql`
```sql
CREATE TABLE orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    total_amount DECIMAL(19, 2),
    status VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_customer_time UNIQUE (customer_id, created_at)
);

CREATE INDEX idx_customer_id ON orders(customer_id);
CREATE INDEX idx_status ON orders(status);
```

### 8. Configuration Management

#### Spring Cloud Config Server
```java
// config-server application.yml
spring:
  cloud:
    config:
      server:
        git:
          uri: https://github.com/myorg/config-repo
          default-label: main
```

#### Client Configuration
```java
// order-service bootstrap.yml
spring:
  cloud:
    config:
      uri: http://localhost:8888
      name: order-service
      profile: prod
```

### 9. Backup & Recovery

#### Database Backup Script
```bash
#!/bin/bash
# backup-database.sh

BACKUP_DIR="/backups"
DB_NAME="order_db"
DB_USER="root"
DATE=$(date +%Y%m%d_%H%M%S)

mysqldump -u$DB_USER -p$MYSQL_PASSWORD $DB_NAME > \
  $BACKUP_DIR/order_db_$DATE.sql

# Compress
gzip $BACKUP_DIR/order_db_$DATE.sql

# Upload to S3
aws s3 cp $BACKUP_DIR/order_db_$DATE.sql.gz s3://backup-bucket/
```

#### Kafka Backup
```bash
# Backup Kafka topics
kafka-mirror-maker.sh \
  --consumer.config source-consumer.properties \
  --producer.config target-producer.properties \
  --whitelist="order-topic"
```

### 10. SLA & Performance Targets

```yaml
Service Level Objectives:

Order Service:
  API Latency: p99 < 200ms
  Availability: 99.9%
  Error Rate: < 0.1%

Notification Service:
  Message Processing: p99 < 500ms
  Delivery Rate: > 99%
  Retry Success Rate: > 95%

Inventory Service:
  Query Latency: p99 < 100ms
  Update Consistency: Strong
  Availability: 99.95%

Kafka:
  Message Publish Latency: p99 < 100ms
  Consumer Lag: < 5 seconds
  Broker Availability: 99.99%
```



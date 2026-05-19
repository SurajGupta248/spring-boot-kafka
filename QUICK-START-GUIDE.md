# QUICK-START-GUIDE.md

## Quick Start Guide - Get Running in 5 Minutes

### Prerequisites Check
```bash
# Check Java
java -version  # Should be 17+

# Check Maven
mvn -version   # Should be 3.8.1+

# Check Docker
docker --version
docker-compose --version
```

### Option 1: Docker Compose (Easiest - 2 minutes)

```bash
# Navigate to project root
cd D:\workspace\spring-boot-kafka

# Start all services
docker-compose up -d

# Wait for services to be healthy (30-60 seconds)
docker-compose ps

# Verify all services are running
curl http://localhost:8081/api/v1/orders/health
curl http://localhost:8082/api/v1/notifications/health
curl http://localhost:8083/api/v1/inventory/health
```

### Option 2: Local Development (5 minutes)

```bash
# Terminal 1: Start Postgres (optional) or MySQL
docker run -d -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=root \
  -e MYSQL_DATABASE=order_db \
  --name mysql-order mysql:8.0

# Terminal 2: Start Zookeeper & Kafka
docker run -d -p 2181:2181 \
  --name zookeeper \
  -e ZOOKEEPER_CLIENT_PORT=2181 \
  confluentinc/cp-zookeeper:7.5.0

docker run -d -p 9092:9092 \
  --name kafka \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
  -e KAFKA_LISTENER_SECURITY_PROTOCOL_MAP=PLAINTEXT:PLAINTEXT \
  -e KAFKA_INTER_BROKER_LISTENER_NAME=PLAINTEXT \
  confluentinc/cp-kafka:7.5.0

# Terminal 3: Build and run Order Service
cd order-service
mvn clean package
mvn spring-boot:run

# Terminal 4: Build and run Notification Service
cd notification-service
mvn clean package
mvn spring-boot:run

# Terminal 5: Build and run Inventory Service
cd inventory-service
mvn clean package
mvn spring-boot:run
```

### Test the Services

#### 1. Create an Order
```bash
curl -X POST http://localhost:8081/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customer_id": 1,
    "customer_email": "customer@example.com",
    "customer_phone": "+1234567890",
    "product_id": 101,
    "product_name": "Laptop",
    "quantity": 2,
    "unit_price": 999.99,
    "shipping_address": "123 Main St, City"
  }'
```

**Response:**
```json
{
  "id": 1,
  "customer_id": 1,
  "order_reference": "ORD-1704067200000-A1B2",
  "product_name": "Laptop",
  "total_amount": 1999.98,
  "status": "PENDING",
  "message": "Order created successfully and sent for processing"
}
```

#### 2. Check Notification Logs
```bash
# Access MySQL
mysql -h localhost -u root -proot -e \
  "SELECT * FROM notification_db.notification_logs LIMIT 5;"
```

#### 3. Check Inventory Updates
```bash
# Get inventory for product 101
curl http://localhost:8083/api/v1/inventory/101
# Should return: 48 (50 - 2)
```

#### 4. View Service Logs
```bash
# Order Service
docker-compose logs -f order-service

# Notification Service
docker-compose logs -f notification-service

# Inventory Service
docker-compose logs -f inventory-service
```

### Stop Services
```bash
# Stop all services
docker-compose down

# Remove volumes (data)
docker-compose down -v

# Remove all containers and images
docker-compose down -v --rmi all
```

### Troubleshooting

**Q: Services won't start**
```bash
# Check logs
docker-compose logs service-name

# Restart specific service
docker-compose restart service-name

# Full restart
docker-compose down && docker-compose up -d
```

**Q: Port already in use**
```bash
# Find process using port
lsof -i :8081  # macOS/Linux
netstat -ano | findstr :8081  # Windows

# Kill process
kill -9 <PID>  # macOS/Linux
taskkill /PID <PID> /F  # Windows
```

**Q: Cannot connect to Kafka**
```bash
# Verify Kafka is running
docker-compose ps kafka

# Test Kafka connection
docker exec -it kafka kafka-broker-api-versions.sh \
  --bootstrap-server kafka:29092

# Check broker logs
docker-compose logs kafka
```

**Q: Database connection failed**
```bash
# Verify MySQL is running
docker-compose ps mysql-order-db

# Test connection
mysql -h localhost -u root -proot -e "SHOW DATABASES;"
```

### API Documentation

**Swagger UI:**
- Order Service: http://localhost:8081/swagger-ui.html
- Notification Service: http://localhost:8082/swagger-ui.html
- Inventory Service: http://localhost:8083/swagger-ui.html

### Database Access

```bash
# Order Database
mysql -h localhost -u root -proot -D order_db
SELECT * FROM orders;

# Notification Database
mysql -h localhost -u root -proot -D notification_db
SELECT * FROM notification_logs;

# Inventory Database
mysql -h localhost -u root -proot -D inventory_db
SELECT * FROM inventory;
```

### Next Steps

1. **Explore the README**: `README.md`
2. **Learn Kafka Concepts**: `KAFKA-CONCEPTS.md`
3. **Production Practices**: `PRODUCTION-BEST-PRACTICES.md`
4. **Run Integration Tests**: `mvn test`
5. **Deploy to Kubernetes**: Create Helm charts
6. **Add API Gateway**: Implement Spring Cloud Gateway



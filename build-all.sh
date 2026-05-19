#!/bin/bash
# build-all.sh - Build all microservices

set -e

echo "================================"
echo "Building Spring Boot Kafka Project"
echo "================================"

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
RED='\033[0;31m'
NC='\033[0m' # No Color

# Check prerequisites
echo -e "${BLUE}Checking prerequisites...${NC}"

if ! command -v mvn &> /dev/null; then
    echo -e "${RED}Maven not found. Install Maven 3.8.1+${NC}"
    exit 1
fi

if ! command -v java &> /dev/null; then
    echo -e "${RED}Java not found. Install Java 17+${NC}"
    exit 1
fi

JAVA_VERSION=$(java -version 2>&1 | grep -oP 'version "\K.*?(?=")')
echo -e "${GREEN}✓ Java found: $JAVA_VERSION${NC}"

MVN_VERSION=$(mvn -v | head -1)
echo -e "${GREEN}✓ Maven found: $MVN_VERSION${NC}"

# Build parent POM
echo -e "${BLUE}Building parent POM...${NC}"
mvn clean install -DskipTests

# Build Order Service
echo -e "${BLUE}Building Order Service...${NC}"
cd order-service
mvn clean package -DskipTests
cd ..

# Build Notification Service
echo -e "${BLUE}Building Notification Service...${NC}"
cd notification-service
mvn clean package -DskipTests
cd ..

# Build Inventory Service
echo -e "${BLUE}Building Inventory Service...${NC}"
cd inventory-service
mvn clean package -DskipTests
cd ..

echo -e "${GREEN}================================"
echo "✓ All services built successfully!"
echo "================================${NC}"

echo ""
echo "Next steps:"
echo "1. Start Docker Compose: docker-compose up -d"
echo "2. Or run services locally: mvn spring-boot:run"
echo "3. Test APIs at http://localhost:8081/swagger-ui.html"


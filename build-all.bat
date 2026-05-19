@echo off
REM build-all.bat - Build all microservices (Windows)

setlocal enabledelayedexpansion

echo.
echo ================================
echo Building Spring Boot Kafka Project
echo ================================
echo.

REM Check if Maven is installed
mvn -v >nul 2>&1
if errorlevel 1 (
    echo Maven not found. Install Maven 3.8.1+
    exit /b 1
)

REM Check if Java is installed
java -version >nul 2>&1
if errorlevel 1 (
    echo Java not found. Install Java 17+
    exit /b 1
)

echo Checking prerequisites...
for /f "tokens=3" %%A in ('java -version 2^>^&1 ^| find "version"') do (
    set JAVA_VERSION=%%A
)
echo [OK] Java found: %JAVA_VERSION%

for /f "tokens=*" %%A in ('mvn -v 2^>nul ^| findstr /R "Apache Maven"') do (
    set MVN_VERSION=%%A
)
echo [OK] Maven found: %MVN_VERSION%

echo.
echo Building parent POM...
call mvn clean install -DskipTests
if errorlevel 1 (
    echo Failed to build parent POM
    exit /b 1
)

echo.
echo Building Order Service...
cd order-service
call mvn clean package -DskipTests
if errorlevel 1 (
    echo Failed to build Order Service
    cd ..
    exit /b 1
)
cd ..

echo.
echo Building Notification Service...
cd notification-service
call mvn clean package -DskipTests
if errorlevel 1 (
    echo Failed to build Notification Service
    cd ..
    exit /b 1
)
cd ..

echo.
echo Building Inventory Service...
cd inventory-service
call mvn clean package -DskipTests
if errorlevel 1 (
    echo Failed to build Inventory Service
    cd ..
    exit /b 1
)
cd ..

echo.
echo ================================
echo All services built successfully!
echo ================================
echo.
echo Next steps:
echo 1. Start Docker Compose: docker-compose up -d
echo 2. Or run services locally: mvn spring-boot:run
echo 3. Test APIs at http://localhost:8081/swagger-ui.html
echo.

endlocal


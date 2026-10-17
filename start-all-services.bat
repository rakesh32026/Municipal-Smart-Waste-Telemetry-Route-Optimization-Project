@echo off
echo ===================================================
echo Starting EcoClean Smart Waste Microservice Cluster
echo ===================================================

echo [1/6] Starting Eureka Service Discovery (:8761)...
start "Eureka Server :8761" cmd /k "cd /d %~dp0eureka-server && mvnw.cmd spring-boot:run"
ping 127.0.0.1 -n 12 > nul

echo [2/6] Starting Auth Service (:8081)...
start "Auth Service :8081" cmd /k "cd /d %~dp0auth-service && mvnw.cmd spring-boot:run"
ping 127.0.0.1 -n 3 > nul

echo [3/6] Starting Bin Monitoring Service (:8082)...
start "Bin Monitoring Service :8082" cmd /k "cd /d %~dp0bin-monitoring-service && mvnw.cmd spring-boot:run"
ping 127.0.0.1 -n 3 > nul

echo [4/6] Starting Collection Service (:8083)...
start "Collection Service :8083" cmd /k "cd /d %~dp0collection-service && mvnw.cmd spring-boot:run"
ping 127.0.0.1 -n 3 > nul

echo [5/6] Starting Route Optimization Service (:8084)...
start "Route Optimization Service :8084" cmd /k "cd /d %~dp0route-optimization-service && mvnw.cmd spring-boot:run"
ping 127.0.0.1 -n 3 > nul

echo [6/6] Starting API Gateway (:8080)...
start "API Gateway :8080" cmd /k "cd /d %~dp0api-gateway && mvnw.cmd spring-boot:run"

echo ===================================================
echo All services launched in separate windows!
echo Eureka Registry: http://localhost:8761
echo API Gateway:     http://localhost:8080
echo Dashboard:       %~dp0web-dashboard\index.html
echo ===================================================

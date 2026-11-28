# EcoClean Smart Waste Management Platform
## Project Evaluation & Cloud Deployment Documentation

**Course**: 24SDCS03A - Service-Oriented Architecture (SOA) & Microservices  
**Project**: EcoClean - Municipal Smart Waste Telemetry & Route Optimization System  
**Repository**: `https://github.com/rakesh32026/SOA-Project`

---

## 1. Evaluation Rubric Alignment Summary

| # | Evaluation Metric | Implemented Evidence | Status |
| :-: | :--- | :--- | :---: |
| **1** | **Complete Project Implementation & Functionality** | 6 modular Spring Boot 3.4.3 microservices, Eureka registry (`:8761`), Spring Cloud API Gateway (`:8080`), 4 PostgreSQL DBs (`ecoclean_auth`, `ecoclean_bin`, `ecoclean_collection`, `ecoclean_route`), and multi-page role-aware dashboard. | **IMPLEMENTED** |
| **2** | **New Feature Development & Integration** | Nearest-Neighbor Haversine TSP solver ([RouteService.java](file:///c:/EcoClean-Smart-Waste/route-optimization-service/src/main/java/com/ecoclean/route/service/RouteService.java)), multi-bin assignment by fill `%` -> Collection-to-Route allocated driver review -> `ACTIVE` route triggering -> driver stop-by-stop collect/auto-empty flow. | **IMPLEMENTED** |
| **3** | **Code Quality, Testing & Validation** | Layered DTO/Service/Repository architecture, `@Transactional` boundaries, `@RestControllerAdvice` JSON error handling, Bean Validation, **94 automated tests passing (0 failures)** across all 6 modules, plus JS syntax checks. | **VERIFIED** |
| **4** | **Cloud Deployment & Infrastructure** | Multi-stage `Dockerfile`s for all 6 services + Nginx reverse-proxy dashboard (`web-dashboard/Dockerfile`), `docker-compose.yml`, PostgreSQL init SQL, and AWS Terraform IaC (`infra/terraform/`) deployed on AWS (`ap-south-1`). | **DEPLOYED** |
| **5** | **Technical Demonstration, GitHub & Individual Viva** | GitHub synced with multi-page role-aware frontend, backend RBAC, Docker/Terraform configs, live AWS URL (`http://65.0.119.50`), and documented individual Route Optimization contribution. | **VERIFIED** |

---

## 2. Microservices & Database Architecture

| Service / Component | Port | Database | Core Responsibility |
| :--- | :---: | :--- | :--- |
| **eureka-server** | `8761` | — | Netflix Eureka Service Discovery Registry (`@EnableEurekaServer`) |
| **api-gateway** | `8080` | — | Reactive single-entry Gateway (`lb://...`), JWT/RBAC `AuthenticationFilter`, `GatewayCorsConfig`, `GatewayFallbackFilter` (`503`) |
| **auth-service** | `8081` | `ecoclean_auth` | JWT issuance (JJWT `0.12.6` HMAC-SHA256), BCrypt hashing, RBAC (`ADMIN`, `DRIVER`), driver directory |
| **bin-monitoring-service** | `8082` | `ecoclean_bin` | Smart bin CRUD, IoT telemetry ingestion, threshold alerting (`>= 60%` `ALERT`, `>= 80%` `FULL` auto-dispatch) |
| **collection-service** | `8083` | `ecoclean_collection` | Multi-bin driver assignments (`Driver*<id> (<name>)`), task lifecycle (`REQUESTED`, `DISPATCHED`, `IN_PROGRESS`, `COMPLETED`), inter-service bin empty reset |
| **route-optimization-service** | `8084` | `ecoclean_route` | Haversine Nearest-Neighbor TSP solver fetching live bin GPS from `bin-monitoring-service`, `RouteResponse` waypoints |
| **web-dashboard (Nginx)** | `80` | — | Multi-page light eco-themed UI (`index.html`, `bins.html`, `collections.html`, `routes.html`, `gateway.html`) with role-based scoping & reverse proxy |

---

## 3. Automated Test Verification Summary (94 / 94 Passed)

Executed across all 6 Maven modules using JUnit 5, AssertJ, Spring Boot Test, MockMvc, `WebTestClient`, and `MockRestServiceServer` contract tests:

- `eureka-server`: **1 / 1** passed (`EurekaServerApplicationTests`)
- `auth-service`: **22 / 22** passed (`AuthControllerTest`, `AuthServiceTest`, `JwtServiceTest`)
- `bin-monitoring-service`: **20 / 20** passed (`BinControllerTest`, `BinMonitoringServiceApplicationTests`, `BinToCollectionContractTest`)
- `collection-service`: **20 / 20** passed (`CollectionControllerTest`, `CollectionServiceApplicationTests`, `CollectionToBinContractTest`)
- `route-optimization-service`: **19 / 19** passed (`RouteControllerTest`, `RouteOptimizationServiceApplicationTests`, `RouteToBinContractTest`)
- `api-gateway`: **12 / 12** passed (`ApiGatewayApplicationTests`, including `401`, `403`, `503` fallback, and CORS checks)

---

## 4. Docker & AWS Terraform Infrastructure

- **Containerization:** `docker-compose.yml` + 7 `Dockerfile`s + `infra/postgres/init-databases.sql` + `web-dashboard/nginx.conf`.
- **Terraform IaC (`infra/terraform/`):**
  - `versions.tf`, `variables.tf`, `main.tf`, `outputs.tf`, `user_data.sh.tftpl`
  - Provisions AWS VPC Security Group (`sg-0413a8639627fbce6` opening ports `80`, `8080`, `8761`, `22`) and `m7i-flex.large` Ubuntu 22.04 EC2 instance (`i-084bdd94a94888e2a`) in `ap-south-1` running the full Docker Compose stack.
  - **Live Deployment URLs:**
    - **Web Dashboard:** `http://65.0.119.50`
    - **API Gateway:** `http://65.0.119.50:8080`
    - **Eureka Registry:** `http://65.0.119.50:8761`

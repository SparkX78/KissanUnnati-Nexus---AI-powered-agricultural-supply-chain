# Kisan Unnati API - Architecture Document

## 📐 System Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                     Frontend (React/TypeScript)              │
│            Running on http://localhost:5173                  │
└────────────────────────┬────────────────────────────────────┘
                         │ HTTP/REST
                         ▼
┌─────────────────────────────────────────────────────────────┐
│                    API Gateway / CORS                         │
└────────────────────────┬────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│              Spring Boot REST API (Port 8080)                │
│         ┌──────────────────────────────────────┐             │
│         │   Security Layer (JWT + CORS)        │             │
│         └──────────────────┬───────────────────┘             │
│                            │                                  │
│         ┌──────────────────▼───────────────────┐             │
│         │       API Controllers (REST)          │             │
│         │  - AuthController                    │             │
│         │  - ProduceListingController          │             │
│         │  - SellerOfferController             │             │
│         │  - TransportJobController            │             │
│         │  - ShipmentController                │             │
│         │  - MarketPriceController             │             │
│         └──────────────────┬───────────────────┘             │
│                            │                                  │
│         ┌──────────────────▼───────────────────┐             │
│         │     Service Layer (Business Logic)    │             │
│         │  - AuthService                       │             │
│         │  - ProduceListingService             │             │
│         │  - SellerOfferService                │             │
│         │  - TransportJobService               │             │
│         │  - ShipmentService                   │             │
│         │  - MarketPriceService                │             │
│         └──────────────────┬───────────────────┘             │
│                            │                                  │
│         ┌──────────────────▼───────────────────┐             │
│         │      Repository Layer (JPA)           │             │
│         │  - UserRepository                    │             │
│         │  - ProduceListingRepository          │             │
│         │  - SellerOfferRepository             │             │
│         │  - TransportJobRepository            │             │
│         │  - ShipmentRepository                │             │
│         │  - MarketPriceRepository             │             │
│         └──────────────────┬───────────────────┘             │
│                            │                                  │
│              ┌─────────────┴─────────────┐                   │
│              │                           │                   │
│              ▼                           ▼                   │
│         ┌────────────┐            ┌─────────────┐            │
│         │ Entity/JPA │            │ Flyway DB   │            │
│         │  Models   │            │ Migrations  │            │
│         └────────────┘            └─────────────┘            │
└─────────────────────────┬──────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────────┐
│         PostgreSQL Database (Port 5432)                      │
│  - users                                                     │
│  - produce_listings                                          │
│  - seller_offers                                             │
│  - transport_jobs                                            │
│  - shipments                                                 │
│  - market_prices                                             │
└─────────────────────────────────────────────────────────────┘
```

## 🏗️ Layered Architecture

### 1. **Controller Layer** (REST API)
- **Location**: `com.kisanunnati.api.controller`
- **Responsibility**: HTTP request/response handling
- **Components**:
  - AuthController
  - UserController
  - ProduceListingController
  - SellerOfferController
  - TransportJobController
  - ShipmentController
  - MarketPriceController

### 2. **Service Layer** (Business Logic)
- **Location**: `com.kisanunnati.api.service`
- **Responsibility**: Business logic, validation, orchestration
- **Components**:
  - AuthService (interface)
  - UserService (interface)
  - ProduceListingService (interface)
  - SellerOfferService (interface)
  - TransportJobService (interface)
  - ShipmentService (interface)
  - MarketPriceService (interface)
- **Note**: Implementation classes to be created during implementation phase

### 3. **Repository Layer** (Data Access)
- **Location**: `com.kisanunnati.api.repository`
- **Responsibility**: Database operations, queries
- **Technology**: Spring Data JPA
- **Components**:
  - UserRepository
  - ProduceListingRepository
  - SellerOfferRepository
  - TransportJobRepository
  - ShipmentRepository
  - MarketPriceRepository

### 4. **Entity Layer** (Domain Models)
- **Location**: `com.kisanunnati.api.entity`
- **Responsibility**: JPA entities, database mapping
- **Components**:
  - User
  - ProduceListing
  - SellerOffer
  - TransportJob
  - Shipment
  - MarketPrice

### 5. **DTO Layer** (Data Transfer)
- **Location**: `com.kisanunnati.api.dto`
- **Responsibility**: Request/response payloads
- **Components**:
  - UserDTO
  - LoginRequest, RegisterRequest, AuthResponse
  - ProduceListingDTO, CreateProduceListingRequest
  - SellerOfferDTO, CreateSellerOfferRequest
  - TransportJobDTO, CreateTransportJobRequest
  - ShipmentDTO
  - MarketPriceDTO
  - OtpVerificationRequest

## 🔐 Security Architecture

### Authentication Flow
```
User Registration → Password Hash (BCrypt) → Store in DB
                                    ↓
User Login (Email/Password) → Validate → Generate JWT Token
                                    ↓
Request with JWT Token → JwtAuthenticationFilter → Validate
                                    ↓
                        ✓ Valid → Extract Claims → Set Security Context
                        ✗ Invalid → 401 Unauthorized
```

### JWT Token Structure
```json
{
  "header": {
    "alg": "HS512",
    "typ": "JWT"
  },
  "payload": {
    "sub": "userId",
    "role": "FARMER|OWNER|PARTNER",
    "iat": 1234567890,
    "exp": 1234654290
  }
}
```

### Authorization Strategy
- **Role-Based Access Control (RBAC)**
  - FARMER: Post produce, manage offers, track shipments
  - OWNER: Make offers, accept/reject offers
  - PARTNER: Accept transport jobs, update delivery status

## 📊 Data Model

### Entity Relationships

```
User (1) ────────────────── (M) ProduceListing
  ├─ email, phone
  ├─ roles: FARMER, OWNER, PARTNER
  └─ isActive, isVerified

ProduceListing (1) ─────────────────────── (M) SellerOffer
  ├─ crop, variety, category
  ├─ quantity, askingPrice
  ├─ status: AVAILABLE, OFFER_RECEIVED, SOLD, EXPIRED
  └─ quality: GRADE_A, GRADE_B, GRADE_C

ProduceListing (1) ─────────────────────── (M) TransportJob
  ├─ quantity, harvestDate
  └─ availableFrom, location

TransportJob (1) ──────────────────────── (1) Shipment
  ├─ status: OPEN, ASSIGNED, PICKED_UP, DELIVERED
  ├─ assignedTo (Partner)
  └─ pickedUpAt, deliveredAt

Shipment
  ├─ referenceNumber (tracking)
  ├─ status: PENDING, IN_TRANSIT, DELIVERED
  ├─ dispatchDate, expectedDelivery
  └─ actualDelivery

MarketPrice (Reference Data)
  ├─ crop, variety
  ├─ price, unit
  ├─ mandi, state
  └─ lastUpdated
```

## 🔄 Request/Response Flow

### Typical Request Flow
```
1. Client sends HTTP Request with Authorization header
   GET /api/v1/produce-listings?page=0&size=20
   Authorization: Bearer <jwt-token>

2. CORS Filter validates origin

3. JwtAuthenticationFilter
   - Extracts token from header
   - Validates token signature & expiration
   - Extracts userId and role
   - Sets Security Context

4. Dispatcher Servlet routes to Controller
   - AuthController
   - ProduceListingController
   - etc.

5. Controller Layer
   - Validates input (bean validation)
   - Calls Service

6. Service Layer
   - Performs business logic
   - Calls Repository

7. Repository Layer (JPA)
   - Executes database query
   - Returns Entity

8. Service converts Entity to DTO
   - Returns DTO to Controller

9. Controller serializes DTO to JSON
   - Returns HTTP Response (200, 201, 400, 401, 403, 404, 500)
   - Response includes data or error message

10. Response sent to Client
```

## 🗄️ Database Schema Overview

### Core Tables

| Table | Purpose | Key Fields |
|-------|---------|-----------|
| `users` | User accounts & auth | id, email, phone, password_hash, role |
| `produce_listings` | Farmer crop listings | id, farmer_id, crop, quantity, status |
| `seller_offers` | Seller offers on listings | id, listing_id, seller_id, quantity, status |
| `transport_jobs` | Logistics tasks | id, listing_id, assigned_to, status |
| `shipments` | Shipment tracking | id, transport_job_id, reference_number, status |
| `market_prices` | Reference market data | id, crop, variety, price, mandi, state |

### Indexes
- Foreign key columns (performance)
- Status columns (filtering)
- Created/Updated timestamps (sorting)
- Email/Phone (unique lookups)

## 🔧 Configuration Layers

### Environment-Specific Configurations
```
Development (default)
├─ application.properties
├─ Local PostgreSQL or H2
└─ Full logging, Swagger enabled

Production
├─ application-prod.properties
├─ Cloud PostgreSQL
├─ Environment variable overrides
└─ Reduced logging, Swagger disabled
```

## 🚀 Deployment Architecture

### Docker Container Strategy
```
Build Stage:
  Maven 3.9 + JDK 17
  └─ Compile & package JAR

Runtime Stage:
  Eclipse Temurin 17 JRE Alpine
  ├─ Non-root user
  ├─ Health check enabled
  ├─ Graceful shutdown
  └─ Memory: 512MB min, 1GB max
```

### Docker Compose for Local Development
```
postgres:16-alpine (Port 5432)
  └─ Data volume: postgres_data

api:latest (Port 8080)
  └─ Depends on postgres health check
```

## 📈 Scalability Considerations

### Horizontal Scaling
- Stateless API design (JWT tokens)
- Load balancing ready
- Database connection pooling (HikariCP)
- Prepared statements (query caching)

### Vertical Scaling
- Configurable JVM memory
- Thread pool optimization
- Lazy loading for entities

### Performance
- Database indexing
- Query optimization (custom queries)
- Pagination support
- Caching ready (can add Redis)

## 🔒 Security Measures

1. **Authentication**
   - JWT tokens with HS512 signature
   - BCrypt password hashing
   - OTP support for additional verification

2. **Authorization**
   - Role-based access control (RBAC)
   - Method-level security (@PreAuthorize)
   - Resource-level validation

3. **Data Protection**
   - HTTPS ready (via reverse proxy)
   - CORS configuration
   - Input validation
   - SQL injection prevention (JPA)

4. **Infrastructure**
   - Non-root Docker user
   - Health checks
   - Graceful error handling

## 📝 API Versioning Strategy

- **Current Version**: `v1` (`/api/v1/*`)
- **Location**: Request path
- **Backward Compatibility**: Maintain v1, introduce v2 when breaking changes needed
- **Sunset Policy**: Deprecate v1 after v2 stabilization

## 🧪 Testing Strategy

### Test Layers
1. **Unit Tests** (Services)
   - Mock repositories
   - Business logic validation

2. **Integration Tests** (Controllers)
   - TestContainers for PostgreSQL
   - Full request/response cycle
   - Security context testing

3. **End-to-End Tests**
   - Full API flow from frontend

## 📚 Future Enhancements

- [ ] Caching layer (Redis)
- [ ] Message queues (RabbitMQ/Kafka)
- [ ] Search engine (Elasticsearch)
- [ ] Real-time updates (WebSocket)
- [ ] File storage (S3/Blob)
- [ ] Rate limiting
- [ ] API analytics
- [ ] Audit logging

---

**Document Version**: 1.0.0
**Last Updated**: 2024-06-16
**Architecture Type**: Microservice-Ready Monolith (N-Tier Layered)

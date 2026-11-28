# Kisan Unnati API - Backend

## Embedding-based semantic supplier discovery

The authenticated `POST /api/v1/procurement/semantic-search` endpoint implements the full retrieval path: a configured OpenAI-compatible chat model extracts structured requirements, the configured embedding model embeds the query, PostgreSQL/pgvector retrieves nearest eligible listings with cosine distance, mandatory constraints remove incompatible listings, and configurable hybrid weights rank the remaining matches. The default provider is local Ollama, so no paid API account or credits are needed. There is no keyword or synthetic-vector fallback. If semantic mode/provider/vector storage is unavailable, the endpoint returns HTTP 503 with a setup error.

### Setup

1. Run `docker compose up -d postgres ollama` from `backend`.
2. Pull the compact local models once: `docker compose exec ollama ollama pull qwen2.5:0.5b-instruct` and `docker compose exec ollama ollama pull all-minilm`. The chat model is about 398 MB and the embedding model about 46 MB; model weights stay in the `ollama_data` Docker volume.
3. Compose defaults to `http://ollama:11434/v1`, uses the local Ollama models, and needs only the placeholder `SEMANTIC_API_KEY=ollama-local` because Ollama does not require API authentication. Do not put a paid-provider key in this setting when using the local service.
4. Flyway migration `V3__Semantic_supplier_discovery.sql` creates the vector table; `V4__Local_semantic_embedding_dimensions.sql` and `V5__Compact_local_embedding_dimensions.sql` migrate it to the selected 384-dimensional local embedding schema and clear only old derived embeddings so the API can regenerate them with `all-minilm`. Migrations run automatically at API startup.
5. Start/rebuild the API with `docker compose up -d --build api`. Semantic mode is enabled in Compose by default. H2 `demo` mode deliberately disables semantic search because it has no pgvector support.

Listing creation and relevant edits generate/update embeddings. On API startup, missing or stale-model embeddings are backfilled in batches of 32. Backfill/provider errors are logged and never replaced with lexical matching; listings without current vectors are simply not returned until indexed. Ollama runs locally in Docker and can be stopped when the app is not in use; model files remain in the Docker volume.

### Request and ranking

Send a natural language `query`; optional commodity, quantity/unit, maximum unit price, grade, and location fields override extracted values. Query extraction validates commodity and positive quantity. Commodity compatibility, requested quantity and unit, requested grade, requested location, explicit organic certification, publication status, expiry, and availability dates are hard filters. Budget is treated as a preference and affects ranking rather than excluding listings.

Hybrid fit score (0–100) is the weighted sum of cosine similarity, quantity fit, budget fit, quality, location, and availability/freshness. Defaults: 35%, 20%, 20%, 10%, 10%, and 5%; configure with `SEMANTIC_WEIGHT`, `SEMANTIC_QUANTITY_WEIGHT`, `SEMANTIC_PRICE_WEIGHT`, `SEMANTIC_QUALITY_WEIGHT`, `SEMANTIC_LOCATION_WEIGHT`, and `SEMANTIC_AVAILABILITY_WEIGHT`. The response exposes the cosine similarity separately. Neither number is a probability of a successful transaction. Reliability is not scored because the current schema has no validated supplier-performance history.

### Evaluation status

Automated unit tests cover cosine-ranked output, incompatible commodities, quantity/unit/location/grade/organic hard filters, empty retrieval, and provider failure without fallback. No offline relevance benchmark or measured procurement-success evaluation dataset currently exists; therefore no quality/accuracy claim is made. Evaluate on labeled real buyer queries and listing judgments before production decisions.

## Local website demo (no PostgreSQL required)

For a quick local demonstration, start the API with the in-memory H2 profile from this directory:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--spring.profiles.active=demo"
```

The demo profile serves the same API on `http://localhost:8080` and allows the Vite site at `http://localhost:5173` through CORS. Demo accounts and listings live only in memory and are cleared when the API stops. For persistent data, configure PostgreSQL using the environment variables in `.env.example` and run without the `demo` profile.

Email verification is required before an account can sign in or use authenticated APIs. From the repository root, copy `backend/.env.example` to `backend/.env`, replace all SMTP placeholders with real credentials, and keep `EMAIL_ENABLED=true`. For Gmail, create a Google App Password, set `MAIL_USERNAME` and `MAIL_FROM` to the same Gmail address, and set `MAIL_PASSWORD` to the App Password. Spring loads `.env` when the API runs with `backend/` as its working directory; restart the API after changing it. The code is sent only to the signup email. Registration reports a configuration error when SMTP is not configured; it never displays a local verification code. Verification codes are hashed at rest and expire after 10 minutes. Do not commit `backend/.env` or share its credentials.

PowerShell setup from the repository root:

```powershell
Copy-Item backend/.env.example backend/.env
```

Production-grade REST API backend for the **Kisan Unnati** agricultural marketplace platform. Built with Spring Boot 3, PostgreSQL, JWT authentication, and comprehensive API documentation via Swagger.

## 🏗️ Architecture Overview

### Technology Stack
- **Java 17** - Programming language
- **Spring Boot 3** - Application framework
- **Spring Security** - Authentication & Authorization
- **PostgreSQL 16** - Primary database
- **JWT** - Token-based authentication
- **Flyway** - Database migrations
- **Swagger/OpenAPI** - API documentation
- **Docker** - Containerization
- **Maven** - Build automation

### Project Structure

```
backend/
├── src/
│   ├── main/
│   │   ├── java/com/kisanunnati/api/
│   │   │   ├── KisanUnnatiApiApplication.java
│   │   │   ├── config/              # Configuration classes
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   └── SwaggerConfig.java
│   │   │   ├── security/            # JWT authentication
│   │   │   │   ├── JwtTokenProvider.java
│   │   │   │   └── JwtAuthenticationFilter.java
│   │   │   ├── entity/              # JPA entities
│   │   │   │   ├── User.java
│   │   │   │   ├── ProduceListing.java
│   │   │   │   ├── SellerOffer.java
│   │   │   │   ├── TransportJob.java
│   │   │   │   ├── Shipment.java
│   │   │   │   └── MarketPrice.java
│   │   │   ├── dto/                 # Data transfer objects
│   │   │   │   ├── UserDTO.java
│   │   │   │   ├── AuthResponse.java
│   │   │   │   ├── ProduceListingDTO.java
│   │   │   │   └── ...
│   │   │   ├── repository/          # Spring Data JPA repositories
│   │   │   │   ├── UserRepository.java
│   │   │   │   ├── ProduceListingRepository.java
│   │   │   │   └── ...
│   │   │   ├── service/             # Business logic services
│   │   │   │   ├── AuthService.java (interface)
│   │   │   │   ├── UserService.java (interface)
│   │   │   │   └── ...
│   │   │   ├── controller/          # REST API endpoints
│   │   │   │   ├── AuthController.java
│   │   │   │   ├── UserController.java
│   │   │   │   ├── ProduceListingController.java
│   │   │   │   └── ...
│   │   │   └── exception/           # Custom exceptions
│   │   │       ├── ResourceNotFoundException.java
│   │   │       ├── UnauthorizedException.java
│   │   │       └── BusinessException.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── application-prod.properties
│   │       └── db/migration/
│   │           └── V1__Initial_Schema.sql
│   └── test/java/com/kisanunnati/api/
├── Dockerfile
├── docker-compose.yml
├── pom.xml
└── README.md
```

## 🚀 Quick Start

### Prerequisites
- Java 17 JDK
- Maven 3.9+
- PostgreSQL 16
- Docker & Docker Compose (for containerized setup)

### Local Development Setup

1. **Clone the repository**
   ```bash
   cd backend
   ```

2. **Start PostgreSQL using Docker Compose**
   ```bash
   docker-compose up -d postgres
   ```

3. **Configure database**
   ```bash
   # Update src/main/resources/application.properties if needed
   # Default: postgres://postgres:password@localhost:5432/kisanunnati
   ```

4. **Build the project**
   ```bash
   mvn clean build -DskipTests
   ```

5. **Run the application**
   ```bash
   mvn spring-boot:run
   ```

6. **Access the API**
   - **API Base URL**: http://localhost:8080/api/v1
   - **Swagger UI**: http://localhost:8080/swagger-ui.html
   - **API Docs**: http://localhost:8080/v3/api-docs

### Docker Containerized Setup

```bash
# Start all services (API + PostgreSQL)
docker-compose up -d

# View logs
docker-compose logs -f api

# Stop services
docker-compose down
```

## 🔐 Authentication

The API uses **JWT (JSON Web Tokens)** for authentication.

### Login Flow
1. User registers with `/api/v1/auth/register`
2. User logs in with `/api/v1/auth/login` to get JWT token
3. Include token in Authorization header: `Bearer <token>`

### Example Request
```bash
curl -X GET http://localhost:8080/api/v1/produce-listings \
  -H "Authorization: Bearer eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9..."
```

## 📚 API Endpoints

### Authentication (`/api/v1/auth`)
- `POST /register` - Register new user
- `POST /login` - Login with email/password
- `POST /send-otp` - Send OTP to phone
- `POST /verify-otp` - Verify OTP for login
- `POST /refresh` - Refresh JWT token
- `POST /logout` - Logout user

### Users (`/api/v1/users`)
- `GET /profile` - Get current user profile
- `GET /{id}` - Get user by ID
- `PUT /{id}` - Update user profile
- `DELETE /{id}` - Delete user account

### Produce Listings (`/api/v1/produce-listings`)
- `GET` - Get all available listings (paginated)
- `GET /{id}` - Get specific listing
- `GET /category/{category}` - Get listings by category
- `GET /search?crop=...` - Search listings
- `GET /my-listings` - Get farmer's listings (authenticated)
- `POST` - Create listing (farmers only)
- `PUT /{id}` - Update listing (farmers only)
- `DELETE /{id}` - Delete listing (farmers only)

### Seller Offers (`/api/v1/seller-offers`)
- `GET /{id}` - Get offer details
- `GET /listing/{listingId}` - Get offers for listing
- `GET /my-offers` - Get seller's offers (owners only)
- `GET /pending` - Get pending offers (owners only)
- `POST` - Create offer (owners only)
- `POST /{id}/accept` - Accept offer (farmers only)
- `POST /{id}/reject` - Reject offer (farmers only)

### Transport Jobs (`/api/v1/transport-jobs`)
- `GET` - Get all open jobs
- `GET /{id}` - Get job details
- `GET /partner/{partnerId}` - Get partner's jobs
- `GET /my-jobs` - Get my active jobs (partners only)
- `GET /status/{status}` - Get jobs by status
- `POST` - Create transport job
- `POST /{id}/picked-up` - Mark picked up (partners only)
- `POST /{id}/delivered` - Mark delivered (partners only)

### Shipments (`/api/v1/shipments`)
- `GET` - Get active shipments
- `GET /{id}` - Get shipment details
- `GET /reference/{referenceNumber}` - Track by reference
- `GET /search?reference=...` - Search shipments
- `POST` - Create shipment
- `POST /{id}/delivered` - Mark as delivered

### Market Prices (`/api/v1/market-prices`) - Public
- `GET /{id}` - Get price by ID
- `GET /crop/{crop}` - Get prices for crop
- `GET /crop/{crop}/variety/{variety}` - Get specific variety price
- `GET /state/{state}` - Get prices by state
- `GET /search?crop=...` - Search prices

## 🗄️ Database Schema

### Core Entities

**Users**
- Farmers, Business Owners (Sellers), Logistics Partners
- Email/Phone authentication
- JWT token support

**ProduceListing**
- Crops posted by farmers
- Status: AVAILABLE, OFFER_RECEIVED, SOLD, EXPIRED

**SellerOffer**
- Offers made by sellers/owners on produce
- Status: PENDING, ACCEPTED, REJECTED

**TransportJob**
- Logistics/transport tasks
- Status: OPEN, ASSIGNED, PICKED_UP, DELIVERED

**Shipment**
- Shipment tracking
- Status: PENDING, IN_TRANSIT, DELIVERED

**MarketPrice**
- Reference market data for crops by region/mandi

## ⚙️ Configuration

### Environment Variables (Production)

```bash
# Database
DB_HOST=postgres-host
DB_PORT=5432
DB_NAME=kisanunnati
DB_USER=postgres
DB_PASSWORD=<secure-password>

# JWT
JWT_SECRET=<64-character-secret-key>

# CORS
CORS_ALLOWED_ORIGINS=https://yourdomain.com

# Spring Profile
SPRING_PROFILES_ACTIVE=prod
```

### Application Properties

- **Default Profile**: `development` (local)
- **Production Profile**: `prod` (use with `application-prod.properties`)

## 📊 Database Migrations (Flyway)

Migrations are located in `src/main/resources/db/migration/`

Current migrations:
- `V1__Initial_Schema.sql` - Initial database schema

To add a new migration:
1. Create file: `V{number}__{description}.sql`
2. Place in `src/main/resources/db/migration/`
3. Apply automatically on startup

## 🧪 Testing

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=UserControllerTest

# Run with coverage
mvn test jacoco:report
```

## 📦 Build & Deployment

### Build JAR
```bash
mvn clean package -DskipTests
```

### Build Docker Image
```bash
docker build -t kisanunnati-api:1.0.0 .
```

### Push to Registry
```bash
docker tag kisanunnati-api:1.0.0 <registry>/kisanunnati-api:1.0.0
docker push <registry>/kisanunnati-api:1.0.0
```

### Deploy to Kubernetes
```bash
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
```

## 🔍 API Documentation

Access interactive Swagger documentation at:
- **Local**: http://localhost:8080/swagger-ui.html
- **API Docs JSON**: http://localhost:8080/v3/api-docs

## 📝 Project Notes

- **Architecture Pattern**: Layered (Controller → Service → Repository → Entity)
- **Security**: JWT tokens, Role-based access control (RBAC)
- **Database**: PostgreSQL with Flyway migrations
- **Validation**: Bean validation on DTOs
- **Error Handling**: Custom exceptions with proper HTTP status codes
- **API Versioning**: `/api/v1` path structure
- **Logging**: SLF4J with Logback

## 🛠️ Development Workflow

1. **Feature Branch**
   ```bash
   git checkout -b feature/feature-name
   ```

2. **Implement Service + Repository**
   - Create entity if needed
   - Create repository interface
   - Create service interface
   - Implement service class

3. **Create Controller**
   - Add REST endpoints
   - Add Swagger annotations
   - Handle exceptions

4. **Add Tests**
   - Unit tests for services
   - Integration tests for controllers

5. **Database Migration**
   - Add Flyway migration if schema changes

6. **Commit & Push**
   ```bash
   git add .
   git commit -m "feat: description"
   git push origin feature/feature-name
   ```

## 📚 Additional Resources

- [Spring Boot 3 Documentation](https://spring.io/projects/spring-boot)
- [Spring Security Documentation](https://spring.io/projects/spring-security)
- [JWT (JSON Web Tokens)](https://jwt.io/)
- [PostgreSQL Documentation](https://www.postgresql.org/docs/)
- [Flyway Documentation](https://flywaydb.org/documentation/)
- [Swagger/OpenAPI](https://swagger.io/)

## 📧 Support

For issues, questions, or contributions:
- **Email**: support@kisanunnati.com
- **Issues**: GitHub Issues
- **Discussions**: GitHub Discussions

## 📄 License

Apache License 2.0 - See LICENSE file for details

---

**Last Updated**: 2024-06-16
**Version**: 1.0.0 (Skeleton - Business Logic Not Implemented)

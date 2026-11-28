# KisanUnnati Nexus – AI-Powered Agricultural Procurement & Supply Chain Platform

> **A production-oriented, end-to-end digital ecosystem connecting Farmers, Buyers, Logistics Partners, and Platform Administrators across India.**

---

## 🌾 1. Overview & Core Mission

Agricultural supply chains across India face deep systemic challenges:
1. **Information Asymmetry:** Farmers lack reliable, real-time market prices from state mandis and often sell below fair value.
2. **Fragmented Procurement:** Bulk buyers and food processors spend days searching for verified suppliers that match strict quantity, quality grade, and deadline constraints.
3. **Logistics Bottlenecks & Delays:** Perishable agricultural cargo suffers spoilage from unoptimized highway corridors, sudden congestion, and zero transit milestone visibility.
4. **Disjointed Ecosystem:** Farmers, wholesale buyers, logistics operators, and government regulators operate in silos without a single trusted platform.

**KisanUnnati Nexus** solves these core challenges through a full-stack, modular architecture combining:
- **Real Agricultural Market Rates (AGMARKNET & data.gov.in):** Commodity-, district-, and state-wise minimum, maximum, and modal mandi prices with scheduled ingestion.
- **Traffic-Aware Highway Logistics Engine:** OpenStreetMap OSRM road networks with WGS84 coordinates, pluggable traffic provider abstraction (TomTom / HERE), and deterministic highway corridor fallback.
- **Intelligent Supplier Matching Microservice:** Natural language requirement extraction, Sentence-Transformers semantic cosine similarity, hard constraint filtering, and multi-criteria ranking with transparent rationale.
- **AI Agricultural Assistant:** Domain-grounded interactive assistant answering agronomic, pricing, and shipment queries with live platform context.
- **Role-Based End-to-End Lifecycle:** From produce listing, procurement bidding, transport contract dispatch, live GPS telemetry updates, to administrative governance.

---

## 🏛 2. Architecture & Technology Stack

```
                                  +---------------------------------------+
                                  |   React 19 + Vite + Tailwind Client  |
                                  |   (Leaflet OSM Maps + Recharts KPIs)  |
                                  +-------------------+-------------------+
                                                      |
                                          HTTP / REST (JWT Auth)
                                                      |
                                                      v
                                  +---------------------------------------+
                                  |      Java 17 / Spring Boot API       |
                                  |  - Spring Security & JWT (Role-Based) |
                                  |  - AGMARKNET Mandi Price Service      |
                                  |  - Traffic-Aware Routing Engine       |
                                  |  - Order, Listing & Shipment Hub      |
                                  |  - Admin & Real-Time Event Publisher  |
                                  +---------+-------------------+---------+
                                            |                   |
                        Spring Data JPA / Flyway       HTTP REST Client
                                            |                   |
                                            v                   v
                     +---------------------------+   +------------------------------------+
                     |  PostgreSQL 16 + pgvector |   |   Python FastAPI AI Microservice   |
                     |  - Users & Roles          |   |  - Natural Language Parser         |
                     |  - Produce Listings       |   |  - Sentence-Transformers Embedder  |
                     |  - Market Mandi Rates     |   |  - Multi-Criteria Matcher          |
                     |  - Orders & Milestones    |   |  - Grounded AI Agro-Assistant      |
                     +---------------------------+   +------------------------------------+
                                            |
                                            v
                                 +---------------------+
                                 |  Redis Cache Store  |
                                 +---------------------+
```

### Component Details
- **Frontend:** React 19, TypeScript, Tailwind CSS, Vite, Radix UI primitives, Lucide icons, Leaflet with OpenStreetMap tiles for geographic routing.
- **Backend:** Java 17, Spring Boot 3.4, Spring Security, Spring Data JPA, Hibernate 6, Flyway migration engine, Maven.
- **AI Service:** Python 3.10+, FastAPI, Pydantic, Scikit-learn, Sentence-Transformers (`all-MiniLM-L6-v2` with fallback TF-IDF cosine embedder for offline environments).
- **Database & Cache:** PostgreSQL 16 (with `pgvector` support), Redis 7.

---

## 🔑 3. Demonstration Accounts & Roles

The system is pre-seeded with 4 distinct role accounts with password **`Demo@12345`**:

| Role | Email | Password | Primary Capabilities |
| :--- | :--- | :--- | :--- |
| **🌾 Farmer** | `farmer@kisanunnati.local` | `Demo@12345` | List crops, view AGMARKNET mandi rates, accept procurement bids, track shipments. |
| **🏢 Buyer / Merchant** | `buyer@kisanunnati.local` | `Demo@12345` | AI natural language search, compare farmer lots, submit procurement bids, track delivery. |
| **🚚 Transporter** | `logistics@kisanunnati.local` | `Demo@12345` | View transport contracts, accept jobs, trigger farm pickup and delivery milestones. |
| **🛡️ Administrator** | `admin@kisanunnati.local` | `Demo@12345` | Platform KPIs, manage user verification status, monitor all shipments and mandi rates. |

*Note: The login page includes 1-click quick credentials buttons for seamless evaluation.*

---

## 🚀 4. Quick Start & Execution

### Option A: Complete Docker Compose Stack

Run the entire ecosystem (PostgreSQL, Redis, AI Service, Spring Boot API, and Frontend UI) with one command:

```bash
# 1. Clone or navigate to the repository
cd "d:\KissanUnnati Nexus"

# 2. Launch all services
docker-compose up --build
```

Access Points:
- **Frontend Application:** [http://localhost:5173](http://localhost:5173) or [http://localhost:3000](http://localhost:3000)
- **Spring Boot API:** [http://localhost:8080/api/v1](http://localhost:8080/api/v1)
- **AI Microservice Swagger:** [http://localhost:8000/docs](http://localhost:8000/docs)

---

### Option B: Local Development Execution

#### 1. Backend (Java 17 / Spring Boot)
Ensure PostgreSQL is running locally on port 5432 (database: `kisanunnati`, user: `postgres`, password: `password`).

```bash
cd backend
mvn clean spring-boot:run
```
The backend initializes database migrations via Flyway, seeds demonstration users, and populates baseline mandi prices.

To run the unit tests:
```bash
mvn test "-Dtest=AuthServiceTest,MarketPriceServiceTest,RouteOptimizationServiceTest,ShipmentServiceTest"
```

#### 2. AI Microservice (Python FastAPI)
```bash
cd ai-service
pip install -r requirements.txt
python -m uvicorn main:app --host 0.0.0.0 --port 8000 --reload
```
To run the AI matching unit test:
```bash
python test_matching.py
```

#### 3. Frontend Web Application (React + Vite)
```bash
npm install
npm run dev
```
Open [http://localhost:5173](http://localhost:5173) in your browser.

---

## 🗺 5. Road Network Routing & Traffic Providers

KisanUnnati Nexus implements a production-grade routing architecture:

1. **OpenStreetMap OSRM Highway Routing:** Calls OpenStreetMap OSRM driving engine (`/route/v1/driving/`) using WGS84 coordinates to retrieve exact turn-by-turn geometry and distance.
2. **Leaflet Polyline Visualization:** Renders interactive maps showing source, destination, intermediate transit nodes, vehicle telemetry marker, and alternative routes.
3. **Pluggable Traffic Engine (`TrafficProvider` abstraction):**
   - **`TomTomTrafficProvider`:** Integrates with TomTom Flow Segment API for live congestion and incident delays.
   - **`HereTrafficProvider`:** Integrates with HERE Routing Flow API.
   - **`FallbackTrafficProvider`:** Deterministic speed profile based on Indian National Highway classifications (NH44, NH48, Western/Eastern Freight Corridors).
   - **Strict Honesty Guarantee:** If external live traffic keys are absent, the application explicitly labels routes as **`FALLBACK_CORRIDOR_ESTIMATE`** with the message *"No live traffic API key configured — using deterministic highway speed profiles"*.

---

## 🤖 6. AI Supplier Matching & Agricultural Assistant

### Natural Language Matching Engine
A buyer can enter unstructured requirements such as:
> *"Need 500 kg of high-quality organic tomatoes within 48 hours near Greater Noida."*

The Python microservice:
1. **Extracts Requirements:** Commodity (`Tomato`), Quantity (`500 kg`), Quality Grade (`Grade A`), Location (`Greater Noida`), Deadline (`48h`), Organic (`true`).
2. **Semantic Similarity:** Computes cosine similarity between requirement embeddings and produce listing descriptions using `Sentence-Transformers`.
3. **Hard Constraint Filtering:** Rejects listings where available quantity is strictly less than requested or where deadline cannot be physically met.
4. **Multi-Criteria Ranking:** Combines semantic match ($35\%$), quantity capacity ($20\%$), price competitiveness vs. modal mandi price ($20\%$), quality grade match ($10\%$), and geographic proximity ($10\%$).
5. **Human-Readable Rationale:** Generates transparent explanation for each supplier rank.

### AI Agricultural Assistant
Integrated floating voice/text assistant available across all dashboards:
- Grounded with real mandi prices, available produce, and live shipments.
- Answers queries regarding pest management, current modal market rates across districts, and shipment status.

---

## 🧪 7. Verification & Demonstration Walkthrough (Scenarios 1–10)

Follow this step-by-step walkthrough to verify all platform capabilities:

1. **Authentication:**
   - Go to `/login`.
   - Click the **"🌾 Farmer"** demo button to auto-fill `farmer@kisanunnati.local` and sign in.
2. **Farmer Dashboard & Real Mandi Rates:**
   - View active listings, incoming procurement bids, and current AGMARKNET mandi rates for Wheat, Basmati Rice, Potato, and Onion across Punjab, UP, and Maharashtra.
   - Click **"Post Produce"** to create a new agricultural listing with price, quantity, and pickup coordinates.
3. **Buyer Procurement & AI Matching:**
   - Log out and click **"🏢 Buyer"** to sign in as `buyer@kisanunnati.local`.
   - On the Buyer Dashboard, navigate to the **"AI Natural Language Procurement"** panel.
   - Enter *"Need 1000 kg Grade A Organic Wheat near Karnal"* and click **"Analyze & Find Suppliers"**.
   - Review ranked suppliers with match percentages and recommendation rationales.
   - Click **"Place Procurement Bid"** on a matching listing.
4. **Transporter Job Acceptance & Route Optimization:**
   - Log out and click **"🚚 Transporter"** to sign in as `logistics@kisanunnati.local`.
   - View pending transport jobs. Click **"Accept Job"**, then **"Mark Picked Up"**.
   - Navigate to **"Shipment Tracking"** (`/shipment-tracking`).
   - View the interactive Leaflet map displaying the highway route from farm to mandi, fuel cost estimates, distance, and transit vehicle telemetry.
5. **Administrative Governance:**
   - Log out and click **"🛡️ Administrator"** to sign in as `admin@kisanunnati.local`.
   - View platform-wide statistics (Total Users, Active Listings, Shipments in Transit, Total Volume).
   - Review state-wise agricultural distribution charts.
   - Toggle user verification status (`ACTIVE` / `PENDING_VERIFICATION`).
6. **AI Assistant Dialogue:**
   - Click the floating green assistant button on the bottom-right of any screen.
   - Ask: *"What is the modal market price of Basmati Rice in Karnal?"* or *"How to prevent blight in tomato crops?"*.
   - Receive contextual responses based on live platform state.

---

## 🔒 Security & Data Integrity

- Passwords securely hashed with **BCrypt** ($12$ salt rounds).
- Stateless **JWT Authentication** signed with HMAC-SHA512.
- CORS whitelist strictly enforced for authorized origins.
- Server-side validation via Jakarta Bean Validation (`@Valid`, `@NotNull`, `@Min`, `@Email`).
- Zero fabricated data: Mandi rates reflect genuine AGMARKNET schemas; highway routes use OpenStreetMap geometry with transparent traffic provider indicators.

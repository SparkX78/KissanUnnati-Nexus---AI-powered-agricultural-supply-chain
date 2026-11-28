# Development Guide - Implementation Steps

## 📋 Project Implementation Roadmap

This guide provides step-by-step instructions for implementing the business logic in the Kisan Unnati API backend.

## Phase 1: Authentication & Security (Week 1)

### 1.1 Implement AuthService
**File**: Create `com/kisanunnati/api/service/impl/AuthServiceImpl.java`

**Methods to implement**:
- `register()` - Create user with BCrypt password
- `login()` - Validate credentials, generate JWT
- `generateToken()` - Create JWT with user ID & role
- `validateToken()` - Check token validity
- `getUserIdFromToken()` - Extract user ID
- `getRoleFromToken()` - Extract role
- `verifyOtp()` - Validate OTP
- `sendOtp()` - Generate & send OTP
- `refreshToken()` - Create new token from refresh token
- `logout()` - Invalidate token (add to blacklist)

**Dependencies**:
- UserRepository
- JwtTokenProvider
- PasswordEncoder
- OTP service (SMS provider)

### 1.2 Implement UserService
**File**: Create `com/kisanunnati/api/service/impl/UserServiceImpl.java`

**Methods to implement**:
- `getUserById()`
- `getUserByEmail()`
- `getUsersByRole()`
- `getAllActiveUsers()`
- `updateUser()`
- `setUserActive()`
- `generateOtp()`
- `verifyOtp()`
- `deleteUser()`

### 1.3 Add Health Check Endpoint
**File**: Create `com/kisanunnati/api/controller/HealthController.java`

```java
@GetMapping("/health")
public ResponseEntity<Map<String, String>> health() {
    return ResponseEntity.ok(Map.of("status", "UP"));
}
```

## Phase 2: Produce Listing Operations (Week 2)

### 2.1 Implement ProduceListingService
**File**: Create `com/kisanunnati/api/service/impl/ProduceListingServiceImpl.java`

**Key Business Logic**:
- Validate quantity > 0 and askingPrice > 0
- Validate harvestDate is future date
- Set listing status to AVAILABLE
- Set auto-expiry date (30 days from creation)
- Automatically transition to EXPIRED status

### 2.2 Implement Repository Queries
**File**: Already created `ProduceListingRepository.java`

**Add implementation for custom queries**:
- Page active listings by category
- Search by crop name with LIKE pattern
- Filter by date range
- Count active listings per farmer

### 2.3 Add Listing Expiry Scheduler
**File**: Create `com/kisanunnati/api/config/SchedulingConfig.java`

```java
@Scheduled(cron = "0 0 0 * * ?")  // Daily at midnight
public void expireOldListings() {
    produceListingService.expireOldListings();
}
```

## Phase 3: Seller Offers & Negotiations (Week 3)

### 3.1 Implement SellerOfferService
**File**: Create `com/kisanunnati/api/service/impl/SellerOfferServiceImpl.java`

**Business Logic**:
- Validate offer quantity ≤ listing quantity available
- Validate offered price > 0
- Calculate total amount = quantity × offeredPrice
- Prevent duplicate offers from same seller on same listing
- Update produce listing offers count
- Validate offer acceptance by farmer only

### 3.2 Offer Acceptance Flow
**Key Validations**:
- Only farmer can accept/reject
- Can only accept pending offers
- Update listing status to OFFER_RECEIVED when first offer made
- Update status to SOLD when offer accepted
- Update remaining quantity after offer accepted

## Phase 4: Transport Job Management (Week 4)

### 4.1 Implement TransportJobService
**File**: Create `com/kisanunnati/api/service/impl/TransportJobServiceImpl.java`

**Business Logic**:
- Create job from accepted offer
- Initially status = OPEN
- Partner can assign jobs
- Track pickup and delivery times
- Validate scheduled date > today
- Validate payment amount > 0

### 4.2 Job Status Transitions
```
OPEN → ASSIGNED → PICKED_UP → DELIVERED
        ↓
      CANCELLED
```

### 4.3 Partner Assignment
- Check partner is PARTNER role
- Update assignment timestamp
- Send notification to partner

## Phase 5: Shipment Tracking (Week 5)

### 5.1 Implement ShipmentService
**File**: Create `com/kisanunnati/api/service/impl/ShipmentServiceImpl.java`

**Business Logic**:
- Generate unique reference number (format: KU-{timestamp}-{random})
- Create shipment from transport job
- Track status: PENDING → IN_TRANSIT → DELIVERED
- Update actual delivery date
- Calculate delivery days vs expected
- Provide real-time tracking

### 5.2 Shipment Tracking Details
- Store vehicle number
- Store logistics partner
- Track dispatch and delivery dates
- Store buyer information

## Phase 6: Market Prices & Reference Data (Week 6)

### 6.1 Implement MarketPriceService
**File**: Create `com/kisanunnati/api/service/impl/MarketPriceServiceImpl.java`

**Operations**:
- Get current prices by crop
- Filter by state/mandi
- Calculate price change
- Update prices from external source (API integration)

### 6.2 External Integration (Future)
- Integrate with APMC/Mandiweb API
- Scheduled price updates
- Price trend analysis

## Implementation Checklist

### Phase 1: Authentication
- [ ] AuthServiceImpl complete
- [ ] UserServiceImpl complete
- [ ] HealthController created
- [ ] Test authentication flow
- [ ] Test JWT token generation
- [ ] Test role-based access

### Phase 2: Produce Listings
- [ ] ProduceListingServiceImpl complete
- [ ] Repository custom queries working
- [ ] Expiry scheduler configured
- [ ] Test CRUD operations
- [ ] Test filtering and search
- [ ] Test pagination

### Phase 3: Offers
- [ ] SellerOfferServiceImpl complete
- [ ] Offer acceptance workflow
- [ ] Test offer creation
- [ ] Test accept/reject logic
- [ ] Test status transitions

### Phase 4: Transport Jobs
- [ ] TransportJobServiceImpl complete
- [ ] Job assignment flow
- [ ] Status tracking
- [ ] Test all transitions

### Phase 5: Shipments
- [ ] ShipmentServiceImpl complete
- [ ] Reference number generation
- [ ] Tracking endpoints
- [ ] Test tracking flow

### Phase 6: Market Prices
- [ ] MarketPriceServiceImpl complete
- [ ] Price fetch endpoints
- [ ] Test price queries

## Testing Strategy

### Unit Tests
```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=AuthServiceImplTest

# Run with coverage
mvn test jacoco:report
```

### Test Scope
- ✅ Service layer business logic
- ✅ Repository custom queries
- ✅ Validation logic
- ✅ Exception handling

### Integration Tests
- ✅ Full API flow
- ✅ Database operations
- ✅ JWT validation
- ✅ CORS headers

## Database Migration Strategy

### V2__Add_Audit_Fields.sql (if needed)
```sql
ALTER TABLE users ADD COLUMN last_password_changed TIMESTAMP;
ALTER TABLE produce_listings ADD COLUMN updated_by BIGINT;
```

### V3__Add_Indexes.sql (if needed)
```sql
CREATE INDEX idx_seller_offers_status_created ON seller_offers(status, created_at);
```

## API Integration Points

### Email Notifications (Future)
- User registration confirmation
- Offer received/accepted
- Shipment status updates

### SMS Notifications
- OTP delivery
- Transport job assignment
- Delivery confirmation

### Payment Integration (Future)
- Razorpay / Stripe
- Payment status tracking
- Settlement processing

## Performance Optimization

### Database Optimizations
- Add appropriate indexes (mostly done)
- Use pagination for large result sets
- Lazy load related entities
- Consider caching for market prices

### Application Optimizations
- Add Redis caching for frequently accessed data
- Implement request/response compression
- Add query batch operations
- Consider async processing for notifications

### Code Quality
- Follow clean code principles
- Use consistent naming conventions
- Document complex business logic
- Add validation at every layer

## Deployment Checklist

### Pre-Deployment
- [ ] All unit tests passing
- [ ] All integration tests passing
- [ ] Code review completed
- [ ] Database migrations tested
- [ ] Performance tested
- [ ] Security audit passed

### Deployment
- [ ] Build Docker image
- [ ] Push to registry
- [ ] Update compose files
- [ ] Run database migrations
- [ ] Verify API endpoints
- [ ] Check health endpoint

### Post-Deployment
- [ ] Monitor logs
- [ ] Check error rates
- [ ] Verify database connections
- [ ] Test all endpoints
- [ ] Verify JWT tokens
- [ ] Test CORS from frontend

## Troubleshooting Guide

### Common Issues

**1. JWT Token Invalid**
- Check token expiration
- Verify secret key matches
- Check time sync on server

**2. Database Connection Failed**
- Verify PostgreSQL running
- Check credentials
- Verify network connectivity

**3. Flyway Migration Failed**
- Check migration syntax
- Verify database state
- Check permissions

**4. CORS Errors**
- Verify frontend URL in config
- Check headers in response
- Test with curl

## Development Tools

### Useful Commands
```bash
# Build without tests
mvn clean package -DskipTests

# Run with specific profile
mvn spring-boot:run -Dspring-boot.run.arguments="--spring.profiles.active=dev"

# Check dependencies
mvn dependency:tree

# Format code
mvn spotless:apply

# Security scan
mvn org.owasp:dependency-check-maven:check
```

### IDE Configuration
- **IntelliJ IDEA**: Enable Lombok plugin
- **Eclipse**: Add Lombok plugin
- **VS Code**: Install Spring Boot Extension Pack

## Code Standards

### Service Implementation Template
```java
@Service
@RequiredArgsConstructor
@Slf4j
public class MyServiceImpl implements MyService {
    
    private final MyRepository repository;
    private final EntityMapper mapper;
    
    @Override
    public MyDTO create(CreateRequest request) {
        // Validate
        // Create entity
        // Save
        // Convert to DTO
        // Return
    }
}
```

### Controller Best Practices
- Use DTO for requests/responses
- Always validate input
- Return appropriate HTTP status codes
- Use @PreAuthorize for role checks
- Add @Operation annotations for Swagger

## Documentation Requirements

### For Each Service
- Purpose and responsibility
- Method descriptions with parameters
- Exception documentation
- Business rule documentation

### For Each Controller
- Endpoint purpose
- Path parameters and query parameters
- Request/response examples
- Authorization requirements

## Support & Resources

- **Spring Boot Documentation**: https://spring.io/projects/spring-boot
- **Spring Data JPA**: https://spring.io/projects/spring-data-jpa
- **Spring Security**: https://spring.io/projects/spring-security
- **Lombok**: https://projectlombok.org/
- **JWT**: https://jwt.io/

---

**Last Updated**: 2024-06-16
**Version**: 1.0.0
**Status**: Ready for Implementation

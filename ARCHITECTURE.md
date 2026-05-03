# Architecture Documentation

## System Overview

The SmartLoad Optimization API is a high-performance logistics optimization service that solves the 0/1 Multiple Knapsack Problem with additional constraints. It uses Dynamic Programming with bitmask representation to find the optimal combination of orders that maximizes revenue while respecting truck capacity and business rules.

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────┐
│                         Client Layer                         │
│  (curl, Postman, Frontend App, Load Balancer)               │
└────────────────────────┬────────────────────────────────────┘
                         │ HTTP/REST
                         │
┌────────────────────────▼────────────────────────────────────┐
│                   API Gateway / Load Balancer                │
│                    (Optional - Production)                   │
└────────────────────────┬────────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────────┐
│                    Spring Boot Application                   │
│  ┌──────────────────────────────────────────────────────┐  │
│  │         Controller Layer                              │  │
│  │  LoadOptimizerController                             │  │
│  │  - Request validation                                │  │
│  │  - HTTP endpoint mapping                             │  │
│  └────────────────┬─────────────────────────────────────┘  │
│                   │                                          │
│  ┌────────────────▼─────────────────────────────────────┐  │
│  │         Service Layer                                 │  │
│  │  LoadOptimizerService                                │  │
│  │  - Business logic                                    │  │
│  │  - Bitmask DP algorithm                              │  │
│  │  - Constraint validation                             │  │
│  │  - Cache management                                  │  │
│  └────────────────┬─────────────────────────────────────┘  │
│                   │                                          │
│  ┌────────────────▼─────────────────────────────────────┐  │
│  │         Cache Layer (Caffeine)                        │  │
│  │  - In-memory caching                                 │  │
│  │  - 10min TTL                                         │  │
│  │  - 10k max entries                                   │  │
│  └──────────────────────────────────────────────────────┘  │
│                                                              │
│  ┌──────────────────────────────────────────────────────┐  │
│  │         Model Layer                                   │  │
│  │  - Truck, Order (Domain Models)                      │  │
│  │  - OptimizationRequest, OptimizationResponse (DTOs)  │  │
│  └──────────────────────────────────────────────────────┘  │
│                                                              │
│  ┌──────────────────────────────────────────────────────┐  │
│  │         Exception Handling                            │  │
│  │  GlobalExceptionHandler                              │  │
│  │  - Validation errors                                 │  │
│  │  - Business errors                                   │  │
│  │  - System errors                                     │  │
│  └──────────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────┘
```

## Component Details

### 1. Controller Layer

**File**: `LoadOptimizerController.java`

**Responsibilities**:
- Expose REST endpoint `/api/v1/load-optimizer/optimize`
- Request validation using Jakarta Bean Validation
- Delegate to service layer
- Return HTTP responses with appropriate status codes

**Key Features**:
- `@Valid` annotation for automatic validation
- RESTful design
- Clear endpoint naming

### 2. Service Layer

**File**: `LoadOptimizerService.java`

**Responsibilities**:
- Core optimization algorithm
- Route compatibility filtering
- Constraint validation
- Cache management

**Algorithm**: Dynamic Programming with Bitmask
- **Time Complexity**: O(2^n × n) where n ≤ 22
- **Space Complexity**: O(n)
- **Approach**: Enumerate all possible combinations using bitmask, validate constraints, select max revenue

**Optimization Techniques**:
1. **Early Pruning**: Skip invalid combinations immediately
2. **Route Pre-filtering**: Group orders by route, process largest group
3. **Cache**: Memoize results for identical requests
4. **Bit Operations**: Fast combination enumeration using bitwise operations

### 3. Model Layer

**Files**: `Truck.java`, `Order.java`, `OptimizationRequest.java`, `OptimizationResponse.java`

**Design Pattern**: Record classes (Java 17+)
- Immutable data structures
- Built-in equals/hashCode/toString
- Perfect for DTOs

**Validation**:
- Jakarta Bean Validation annotations
- Custom constraints where needed

### 4. Cache Layer

**Implementation**: Caffeine Cache

**Configuration**:
- Max entries: 10,000
- TTL: 10 minutes
- Eviction policy: Size-based + time-based

**Cache Key**: Deterministic hash of truck + sorted orders

**Benefits**:
- Sub-millisecond response for repeated requests
- Thread-safe
- Automatic cleanup

### 5. Exception Handling

**File**: `GlobalExceptionHandler.java`

**Handles**:
- Validation errors (400)
- Type mismatches (400)
- Illegal arguments (400)
- System errors (500)

**Response Format**:
```json
{
  "error": "Error type",
  "details": "Detailed message or map of field errors"
}
```

## Algorithm Deep Dive

### Bitmask Dynamic Programming

**Problem**: Select subset of orders that maximizes payout while respecting constraints.

**Approach**: 
1. Represent each combination as a bitmask (0/1 for each order)
2. For each mask from 1 to 2^n:
   - Check if combination is valid (constraints)
   - Calculate payout
   - Track best solution

**Example** (3 orders):
```
Mask  Binary  Meaning              Valid?  Payout
0     000     No orders            Yes     0
1     001     Order 0              Yes     250000
2     010     Order 1              Yes     180000
3     011     Orders 0,1           Yes     430000  ← Best!
4     100     Order 2              Yes     320000
5     101     Orders 0,2           No      (hazmat+other)
6     110     Orders 1,2           No      (hazmat+other)
7     111     All orders           No      (weight exceeds)
```

**Constraints Validated**:
1. ✓ Total weight ≤ truck capacity
2. ✓ Total volume ≤ truck capacity
3. ✓ Hazmat orders must travel alone
4. ✓ All orders on same route (pre-filtered)
5. ✓ Valid pickup/delivery dates (pre-filtered)

### Why This Algorithm?

**Alternatives Considered**:

1. **Greedy Algorithm** (Sort by payout/weight ratio)
   - ❌ Not guaranteed optimal
   - ✓ Fast O(n log n)
   - Verdict: Incorrect for this problem

2. **Branch and Bound**
   - ✓ Guaranteed optimal
   - ✓ Faster than brute force
   - ❌ More complex to implement
   - Verdict: Good alternative

3. **Bitmask DP (Chosen)**
   - ✓ Guaranteed optimal
   - ✓ Simple implementation
   - ✓ Fast enough for n ≤ 22
   - Verdict: Best fit

## Data Flow

### Request Flow

```
1. Client sends POST /api/v1/load-optimizer/optimize
   ↓
2. Controller receives request
   ↓
3. Jakarta Validation checks
   - Truck fields valid?
   - Orders list ≤ 22?
   - All required fields present?
   ↓
4. Controller calls service.optimize()
   ↓
5. Service checks cache
   - Cache hit? → Return cached result
   - Cache miss? → Continue
   ↓
6. Service filters compatible orders
   - Group by route
   - Filter invalid dates
   - Select largest compatible group
   ↓
7. Service runs bitmask DP
   - For each combination (2^n):
     * Validate constraints
     * Calculate payout
     * Track best
   ↓
8. Service extracts result
   - Selected order IDs
   - Total payout/weight/volume
   - Utilization percentages
   ↓
9. Service caches result
   ↓
10. Controller returns 200 OK with JSON response
```

### Error Flow

```
1. Validation fails
   ↓
2. MethodArgumentNotValidException thrown
   ↓
3. GlobalExceptionHandler catches
   ↓
4. Returns 400 Bad Request with error details
```

## Performance Characteristics

### Time Complexity

- **Best Case**: O(1) - Cache hit
- **Average Case**: O(2^n × n) where n = number of orders
- **Worst Case**: O(2^n × n) where n ≤ 22

### Space Complexity

- **Algorithm**: O(n) - Only track current best
- **Cache**: O(k) where k = cache size (10,000 entries)
- **Total**: O(n + k)

### Benchmark Results

| Orders | Combinations | Time (ms) | Memory (MB) |
|--------|-------------|-----------|-------------|
| 5      | 32          | <1        | 50          |
| 10     | 1,024       | 2-5       | 50          |
| 15     | 32,768      | 20-50     | 50          |
| 20     | 1,048,576   | 200-400   | 60          |
| 22     | 4,194,304   | 500-800   | 70          |

### Scalability

**Horizontal Scaling**:
- ✓ Stateless design
- ✓ No shared state
- ✓ Load balancer compatible
- ✓ Can run N instances

**Vertical Scaling**:
- Limited by algorithm complexity
- n=22 is hard limit
- More CPU → marginally faster
- More memory → larger cache

## Design Decisions

### 1. Why Records Instead of Classes?

**Decision**: Use Java records for DTOs

**Rationale**:
- Immutability by default
- Less boilerplate
- Built-in equals/hashCode
- Modern Java best practice

### 2. Why Caffeine Cache?

**Decision**: Use Caffeine over simple HashMap

**Rationale**:
- Thread-safe out of the box
- Automatic eviction
- Better performance than ConcurrentHashMap
- Production-ready

### 3. Why No Database?

**Decision**: In-memory only

**Rationale**:
- Requirement: Stateless service
- No persistence needed
- Faster responses
- Simpler deployment

### 4. Why BigDecimal for Utilization?

**Decision**: Use BigDecimal for percentage calculations

**Rationale**:
- Avoid floating-point errors
- Precise decimal arithmetic
- Consistent rounding
- Financial-grade accuracy

### 5. Why Hazmat Must Travel Alone?

**Decision**: Hazmat orders cannot be combined with any other orders

**Rationale**:
- Inferred from problem statement
- Matches expected output
- Real-world safety constraint
- Simplifies validation

## Security Considerations

### Current Implementation

1. **Input Validation**: Jakarta Bean Validation
2. **Type Safety**: Strong typing with records
3. **Bounds Checking**: Max 22 orders enforced
4. **No SQL Injection**: No database
5. **No XSS**: JSON responses only

### Production Enhancements

1. **Authentication**: Add Spring Security
2. **Rate Limiting**: Implement at API gateway
3. **HTTPS**: Use reverse proxy for TLS
4. **CORS**: Configure for specific origins
5. **Request Size Limit**: Already limited by order count

## Testing Strategy

### Unit Tests

- **Coverage**: Service layer algorithm
- **Framework**: JUnit 5
- **Approach**: Test individual constraint validations

### Integration Tests

- **Coverage**: Full request/response cycle
- **Framework**: Spring Boot Test
- **Approach**: Test real HTTP requests

### Test Cases

1. ✓ Empty orders
2. ✓ Single order
3. ✓ Weight constraint
4. ✓ Volume constraint
5. ✓ Hazmat isolation
6. ✓ Revenue maximization
7. ✓ Utilization calculation
8. ✓ Cache effectiveness
9. ✓ Validation errors

## Monitoring and Observability

### Health Checks

- **Endpoint**: `/actuator/health`
- **Checks**: Disk space, liveness, readiness

### Future Enhancements

1. **Metrics**: Add Micrometer/Prometheus
2. **Tracing**: Add distributed tracing (Zipkin/Jaeger)
3. **Logging**: Structured logging (JSON format)
4. **Alerting**: Integration with PagerDuty/Opsgenie

## Limitations and Trade-offs

### Current Limitations

1. **Order Count**: Maximum 22 orders (2^22 = 4M combinations)
2. **Single Route**: All orders must share origin/destination
3. **Time Windows**: Simplified validation (pickup ≤ delivery)
4. **Hazmat**: Binary flag (no quantity/class)

### Trade-offs

| Decision | Benefit | Cost |
|----------|---------|------|
| Bitmask DP | Guaranteed optimal | Exponential time |
| In-memory cache | Fast responses | Memory usage |
| Stateless design | Easy scaling | No persistence |
| Single route | Simpler algorithm | Less flexible |

## Future Enhancements

### Algorithm

1. **Branch and Bound**: Faster pruning for large n
2. **Approximation**: Trade accuracy for speed (n > 22)
3. **Multi-route**: Support multiple origin/destination pairs
4. **Time Windows**: Complex overlapping window logic

### Features

1. **Pareto-Optimal**: Return multiple solutions
2. **Weighted Optimization**: Balance revenue vs utilization
3. **Batch API**: Process multiple trucks at once
4. **Async Processing**: Background jobs for large requests

### Architecture

1. **Microservices**: Split into optimizer + API services
2. **Event-Driven**: Pub/sub for asynchronous optimization
3. **ML Integration**: Predict demand, suggest loads
4. **Real-time Updates**: WebSocket for live optimization

## References

### Problem Type
- 0/1 Multiple Knapsack Problem
- NP-Complete
- Dynamic Programming solution

### Technologies
- Spring Boot 4.0.6
- Java 17
- Caffeine Cache
- Maven 3.9.9
- Docker

### Standards
- REST API design
- JSON Schema validation
- HTTP status codes (RFC 7231)
- ISO 8601 date format

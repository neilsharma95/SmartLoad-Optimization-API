# Testing Guide

## Prerequisites

- Docker and Docker Compose installed
- (Optional) curl and jq for testing

## Quick Start

### 1. Build and Run with Docker

```bash
# Start Docker Desktop (Mac) or Docker daemon

# Build and start the service
docker compose up --build

# The service will be available at http://localhost:8080
```

### 2. Health Check

```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{
  "status": "UP"
}
```

### 3. Test the Optimization Endpoint

#### Basic Test

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d @sample-request.json
```

Expected response:
```json
{
  "truckId": "truck-123",
  "selectedOrderIds": ["ord-001", "ord-002"],
  "totalPayoutCents": 430000,
  "totalWeightLbs": 30000,
  "totalVolumeCuft": 2100,
  "utilizationWeightPercent": 68.18,
  "utilizationVolumePercent": 70.0
}
```

#### Test with Inline JSON

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {
      "id": "truck-456",
      "maxWeightLbs": 50000,
      "maxVolumeCuft": 3500
    },
    "orders": [
      {
        "id": "ord-A",
        "payoutCents": 300000,
        "weightLbs": 20000,
        "volumeCuft": 1500,
        "origin": "Chicago, IL",
        "destination": "New York, NY",
        "pickupDate": "2025-12-01",
        "deliveryDate": "2025-12-05",
        "isHazmat": false
      },
      {
        "id": "ord-B",
        "payoutCents": 200000,
        "weightLbs": 15000,
        "volumeCuft": 1000,
        "origin": "Chicago, IL",
        "destination": "New York, NY",
        "pickupDate": "2025-12-02",
        "deliveryDate": "2025-12-06",
        "isHazmat": false
      }
    ]
  }'
```

## Test Cases

### Test Case 1: Empty Orders

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {"id": "truck-1", "maxWeightLbs": 44000, "maxVolumeCuft": 3000},
    "orders": []
  }'
```

Expected: Empty selection with 0 payout

### Test Case 2: Single Order

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {"id": "truck-1", "maxWeightLbs": 44000, "maxVolumeCuft": 3000},
    "orders": [
      {
        "id": "ord-1",
        "payoutCents": 250000,
        "weightLbs": 18000,
        "volumeCuft": 1200,
        "origin": "LA, CA",
        "destination": "Dallas, TX",
        "pickupDate": "2025-12-05",
        "deliveryDate": "2025-12-09",
        "isHazmat": false
      }
    ]
  }'
```

Expected: Single order selected

### Test Case 3: Weight Constraint Violation

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {"id": "truck-1", "maxWeightLbs": 20000, "maxVolumeCuft": 5000},
    "orders": [
      {
        "id": "ord-1",
        "payoutCents": 250000,
        "weightLbs": 18000,
        "volumeCuft": 1200,
        "origin": "LA, CA",
        "destination": "Dallas, TX",
        "pickupDate": "2025-12-05",
        "deliveryDate": "2025-12-09",
        "isHazmat": false
      },
      {
        "id": "ord-2",
        "payoutCents": 180000,
        "weightLbs": 12000,
        "volumeCuft": 900,
        "origin": "LA, CA",
        "destination": "Dallas, TX",
        "pickupDate": "2025-12-04",
        "deliveryDate": "2025-12-10",
        "isHazmat": false
      }
    ]
  }'
```

Expected: Only one order selected (the heavier one with higher payout)

### Test Case 4: Hazmat Isolation

```bash
# Uses sample-request.json
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d @sample-request.json
```

Expected: ord-001 and ord-002 selected (ord-003 is hazmat and excluded)

### Test Case 5: Validation Error (Negative Weight)

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {"id": "truck-1", "maxWeightLbs": -1000, "maxVolumeCuft": 3000},
    "orders": []
  }'
```

Expected: 400 Bad Request with validation error

### Test Case 6: Validation Error (Too Many Orders)

```bash
# Generate 23 orders (exceeds limit of 22)
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {"id": "truck-1", "maxWeightLbs": 44000, "maxVolumeCuft": 3000},
    "orders": ['"$(for i in {1..23}; do echo '{"id":"ord-'$i'","payoutCents":100000,"weightLbs":1000,"volumeCuft":100,"origin":"LA","destination":"TX","pickupDate":"2025-12-05","deliveryDate":"2025-12-09","isHazmat":false}'; done | paste -sd ',')"']
  }'
```

Expected: 400 Bad Request

## Performance Testing

### Measure Response Time

```bash
# Test with 20 orders
time curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
    "truck": {"id": "truck-1", "maxWeightLbs": 44000, "maxVolumeCuft": 3000},
    "orders": ['"$(for i in {1..20}; do echo '{"id":"ord-'$i'","payoutCents":'$((100000 + RANDOM % 200000))',"weightLbs":'$((1000 + RANDOM % 5000))',"volumeCuft":'$((100 + RANDOM % 500))',"origin":"LA, CA","destination":"Dallas, TX","pickupDate":"2025-12-05","deliveryDate":"2025-12-09","isHazmat":false}'; done | paste -sd ',')"']
  }'
```

Expected: Response time < 800ms

## Running Unit Tests

```bash
# Run all tests
./mvnw test

# Run specific test
./mvnw test -Dtest=LoadOptimizerServiceTest#testOptimize_BasicScenario
```

## Stopping the Service

```bash
# If running with Docker Compose
docker compose down

# If running locally
pkill -f TeleportCodingAssessment
```

## Troubleshooting

### Issue: Port 8080 already in use

```bash
# Find and kill the process using port 8080
lsof -ti:8080 | xargs kill -9
```

### Issue: Docker build fails

```bash
# Clean Docker cache
docker system prune -a

# Rebuild
docker compose up --build
```

### Issue: Application doesn't start

```bash
# Check logs
docker compose logs -f

# Or if running locally
tail -f /tmp/app.log
```

## Expected Performance

- **Correctness**: 100% on all constraint validations
- **Performance**: < 800ms for 22 orders
- **Caching**: Repeated requests return instantly from cache
- **Memory**: O(n) space complexity
- **CPU**: O(2^n) time complexity with early pruning

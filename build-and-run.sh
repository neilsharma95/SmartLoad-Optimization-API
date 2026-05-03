#!/bin/bash

set -e

echo "=========================================="
echo "SmartLoad Optimization API - Build & Run"
echo "=========================================="
echo ""

# Check if Docker is available
if ! command -v docker &> /dev/null; then
    echo "❌ Docker not found. Please install Docker first."
    exit 1
fi

# Check if Docker daemon is running
if ! docker info &> /dev/null; then
    echo "❌ Docker daemon not running. Please start Docker Desktop."
    exit 1
fi

# Build Docker image using multi-stage Dockerfile
echo "Step 1: Building Docker image (multi-stage build)..."
docker build -t load-optimizer:latest .

if [ $? -ne 0 ]; then
    echo "❌ Docker build failed!"
    exit 1
fi

echo "✅ Docker image built successfully!"
echo ""

# Stop any existing container
echo "Step 2: Stopping any existing containers..."
docker stop load-optimizer 2>/dev/null || true
docker rm load-optimizer 2>/dev/null || true

# Start the container
echo "Step 3: Starting Docker container..."
docker run -d \
  --name load-optimizer \
  -p 8080:8080 \
  load-optimizer:latest

if [ $? -ne 0 ]; then
    echo "❌ Failed to start Docker container!"
    exit 1
fi

echo "✅ Container started successfully!"
echo ""

# Wait for application to be ready
echo "Step 4: Waiting for application to be ready..."
for i in {1..30}; do
    if curl -s http://localhost:8080/actuator/health > /dev/null 2>&1; then
        echo "✅ Application is ready!"
        break
    fi
    if [ $i -eq 30 ]; then
        echo "❌ Application failed to start within 30 seconds"
        echo "Checking logs..."
        docker logs load-optimizer
        exit 1
    fi
    sleep 1
done

echo ""
echo "=========================================="
echo "✅ Application is running!"
echo "=========================================="
echo ""
echo "Health endpoint: http://localhost:8080/actuator/health"
echo "Optimize endpoint: http://localhost:8080/api/v1/load-optimizer/optimize"
echo ""
echo "Test the API:"
echo "  curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \\"
echo "    -H 'Content-Type: application/json' \\"
echo "    -d @sample-request.json"
echo ""
echo "View logs:"
echo "  docker logs -f load-optimizer"
echo ""
echo "Stop the application:"
echo "  docker stop load-optimizer"
echo ""

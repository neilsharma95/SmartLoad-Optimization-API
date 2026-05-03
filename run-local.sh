#!/bin/bash

echo "Building the application..."
./mvnw clean package -DskipTests

if [ $? -ne 0 ]; then
    echo "Build failed!"
    exit 1
fi

echo "Starting the application on port 8080..."
java -jar target/TeleportCodingAssessment-0.0.1-SNAPSHOT.jar &
APP_PID=$!

echo "Application started with PID: $APP_PID"
echo "Waiting for application to be ready..."
sleep 5

# Check health
HEALTH_STATUS=$(curl -s http://localhost:8080/actuator/health | grep -o '"status":"UP"')

if [ -n "$HEALTH_STATUS" ]; then
    echo "✓ Application is healthy and ready!"
    echo ""
    echo "Health endpoint: http://localhost:8080/actuator/health"
    echo "Optimize endpoint: http://localhost:8080/api/v1/load-optimizer/optimize"
    echo ""
    echo "To test the API:"
    echo "  curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize -H 'Content-Type: application/json' -d @sample-request.json"
    echo ""
    echo "To stop the application:"
    echo "  kill $APP_PID"
else
    echo "✗ Application failed to start properly"
    echo "Check logs for details"
    kill $APP_PID
    exit 1
fi

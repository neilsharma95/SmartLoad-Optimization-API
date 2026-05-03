# Deployment Guide

## Overview

This guide explains how to deploy the SmartLoad Optimization API in various environments.

## Docker Deployment (Recommended)

### Prerequisites

- Docker 20.10+ installed
- Docker Compose 2.0+ installed

### Steps

1. **Clone the repository**
   ```bash
   git clone <your-repo>
   cd TeleportCodingAssessment
   ```

2. **Build and start the service**
   ```bash
   docker compose up --build
   ```

3. **Verify the deployment**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

4. **Test the API**
   ```bash
   curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
     -H "Content-Type: application/json" \
     -d @sample-request.json
   ```

5. **Stop the service**
   ```bash
   docker compose down
   ```

## Local Deployment (Development)

### Prerequisites

- Java 17+ installed
- Maven 3.9+ installed

### Steps

1. **Clone the repository**
   ```bash
   git clone <your-repo>
   cd TeleportCodingAssessment
   ```

2. **Build the application**
   ```bash
   ./mvnw clean package
   ```

3. **Run the application**
   ```bash
   java -jar target/TeleportCodingAssessment-0.0.1-SNAPSHOT.jar
   ```

   Or use the convenience script:
   ```bash
   ./run-local.sh
   ```

4. **Verify the deployment**
   ```bash
   curl http://localhost:8080/actuator/health
   ```

## Production Deployment

### Docker with Custom Configuration

1. **Create a custom application.properties**
   ```properties
   server.port=8080
   logging.level.com.example.teleportcodingassessment=WARN
   management.endpoints.web.exposure.include=health
   ```

2. **Mount the configuration**
   ```bash
   docker run -d \
     -p 8080:8080 \
     -v $(pwd)/application.properties:/app/config/application.properties \
     load-optimizer:latest
   ```

### Kubernetes Deployment

1. **Build and push the Docker image**
   ```bash
   docker build -t your-registry/load-optimizer:v1.0.0 .
   docker push your-registry/load-optimizer:v1.0.0
   ```

2. **Create Kubernetes manifests**

   `deployment.yaml`:
   ```yaml
   apiVersion: apps/v1
   kind: Deployment
   metadata:
     name: load-optimizer
   spec:
     replicas: 3
     selector:
       matchLabels:
         app: load-optimizer
     template:
       metadata:
         labels:
           app: load-optimizer
       spec:
         containers:
         - name: load-optimizer
           image: your-registry/load-optimizer:v1.0.0
           ports:
           - containerPort: 8080
           livenessProbe:
             httpGet:
               path: /actuator/health
               port: 8080
             initialDelaySeconds: 30
             periodSeconds: 10
           readinessProbe:
             httpGet:
               path: /actuator/health
               port: 8080
             initialDelaySeconds: 10
             periodSeconds: 5
           resources:
             requests:
               memory: "512Mi"
               cpu: "500m"
             limits:
               memory: "1Gi"
               cpu: "1000m"
   ```

   `service.yaml`:
   ```yaml
   apiVersion: v1
   kind: Service
   metadata:
     name: load-optimizer
   spec:
     selector:
       app: load-optimizer
     ports:
     - protocol: TCP
       port: 80
       targetPort: 8080
     type: LoadBalancer
   ```

3. **Deploy to Kubernetes**
   ```bash
   kubectl apply -f deployment.yaml
   kubectl apply -f service.yaml
   ```

### AWS ECS Deployment

1. **Create ECR repository**
   ```bash
   aws ecr create-repository --repository-name load-optimizer
   ```

2. **Build and push**
   ```bash
   aws ecr get-login-password --region us-east-1 | docker login --username AWS --password-stdin <account-id>.dkr.ecr.us-east-1.amazonaws.com
   docker build -t load-optimizer .
   docker tag load-optimizer:latest <account-id>.dkr.ecr.us-east-1.amazonaws.com/load-optimizer:latest
   docker push <account-id>.dkr.ecr.us-east-1.amazonaws.com/load-optimizer:latest
   ```

3. **Create ECS task definition and service via AWS Console or CLI**

## Environment Variables

The application supports the following environment variables:

| Variable | Description | Default |
|----------|-------------|---------|
| `SERVER_PORT` | Server port | 8080 |
| `LOGGING_LEVEL_ROOT` | Root logging level | INFO |
| `MANAGEMENT_ENDPOINTS_WEB_EXPOSURE_INCLUDE` | Actuator endpoints | health,info |

Example:
```bash
docker run -e SERVER_PORT=9090 -e LOGGING_LEVEL_ROOT=DEBUG -p 9090:9090 load-optimizer
```

## Monitoring and Observability

### Health Checks

- **Endpoint**: `/actuator/health`
- **Expected Response**: `{"status":"UP"}`
- **Use Case**: Load balancer health checks, container orchestration

### Logs

Logs are written to stdout and can be collected by:
- Docker: `docker logs <container-id>`
- Kubernetes: `kubectl logs <pod-name>`
- CloudWatch: Configure log driver

### Metrics (Future Enhancement)

For production, consider adding:
- Prometheus metrics endpoint (`/actuator/prometheus`)
- Grafana dashboards
- APM tools (New Relic, Datadog, etc.)

## Performance Tuning

### JVM Options

For production, tune JVM parameters:

```bash
java -Xms512m -Xmx1024m \
     -XX:+UseG1GC \
     -XX:MaxGCPauseMillis=200 \
     -jar target/TeleportCodingAssessment-0.0.1-SNAPSHOT.jar
```

### Cache Configuration

Caffeine cache is configured with:
- Max size: 10,000 entries
- Expiration: 10 minutes

Adjust in `LoadOptimizerService.java` based on your workload.

## Security Considerations

1. **HTTPS**: Use a reverse proxy (nginx, ALB) for TLS termination
2. **Rate Limiting**: Implement rate limiting at the API gateway level
3. **Authentication**: Add Spring Security for production use
4. **Input Validation**: Already implemented via Jakarta Validation

## Scaling

### Horizontal Scaling

The service is stateless and can be scaled horizontally:
- Docker Compose: Increase replicas
- Kubernetes: Increase `spec.replicas`
- AWS ECS: Increase desired count

### Vertical Scaling

For larger order sets (approaching 22 orders):
- Increase container memory: 1-2GB
- Increase CPU: 1-2 cores

## Troubleshooting

### Common Issues

1. **Out of Memory**
   - Increase JVM heap: `-Xmx2g`
   - Reduce cache size in code

2. **Slow Performance**
   - Check order count (max 22)
   - Verify cache is working (check logs)
   - Profile with VisualVM or JProfiler

3. **Port Conflict**
   - Change port: `-e SERVER_PORT=9090 -p 9090:9090`

## Rollback Strategy

1. **Docker**: Keep previous image tags
   ```bash
   docker tag load-optimizer:latest load-optimizer:v1.0.0
   docker compose down
   docker compose up -d load-optimizer:v1.0.0
   ```

2. **Kubernetes**: Use rollout history
   ```bash
   kubectl rollout undo deployment/load-optimizer
   ```

## Backup and Recovery

No database is used, so no backup is required. The service is fully stateless.

## Support and Maintenance

- **Logs Location**: stdout (container logs)
- **Health Check**: `/actuator/health`
- **Version Info**: `/actuator/info`

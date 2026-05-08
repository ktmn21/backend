# 🚗 NarynDrive — Backend

> Frictionless peer-to-peer ride & delivery platform for the Naryn region.  
> No accounts. No passwords. Just open the app and go.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2 |
| Database | PostgreSQL 16 + PostGIS 3.4 |
| Migrations | Liquibase |
| Real-time | WebSockets (STOMP + SockJS) |
| Build | Maven |
| Container | Docker + Docker Compose |

---

## Project Structure

```
src/main/java/com/naryndrive/
├── NarynDriveApplication.java
├── config/
│   ├── AppConfig.java          # Enables scheduling
│   ├── WebConfig.java          # CORS
│   └── WebSocketConfig.java    # STOMP broker + SockJS endpoint
├── controller/
│   └── TaskController.java     # REST API endpoints
├── dto/
│   ├── request/                # CreateTaskRequest, AcceptTaskRequest, etc.
│   └── response/               # TaskResponse, NearbyTaskSummary, ApiResponse<T>
├── entity/
│   ├── ActiveTask.java         # Main task entity (PostGIS geography columns)
│   └── TaskEvent.java          # Audit log of lifecycle events
├── enums/
│   ├── TaskType.java           # RIDE | DELIVERY
│   ├── TaskStatus.java         # PENDING | ACCEPTED | COMPLETED | EXPIRED | CANCELLED
│   └── Language.java           # en | ky | ru
├── exception/
│   ├── GlobalExceptionHandler.java
│   ├── TaskNotFoundException.java
│   ├── TaskConflictException.java
│   └── RateLimitException.java
├── repository/
│   ├── ActiveTaskRepository.java   # PostGIS ST_DWithin native query
│   └── TaskEventRepository.java
├── scheduler/
│   └── TaskExpiryScheduler.java    # Expires stale PENDING tasks every 5 min
├── security/
│   └── RateLimitFilter.java        # Bucket4j IP-based rate limiting
├── service/
│   ├── TaskService.java
│   └── impl/TaskServiceImpl.java
└── websocket/
    └── LocationWebSocketController.java  # STOMP message handler
```

---

## API Endpoints

Base path: `/api`

| Method | Path | Description |
|---|---|---|
| `POST` | `/tasks` | Create a ride or delivery request |
| `GET` | `/tasks/nearby?lat=&lng=&radiusKm=` | Driver radar — nearby PENDING tasks |
| `GET` | `/tasks/{taskId}` | Get a single task (phone revealed if ACCEPTED) |
| `POST` | `/tasks/{taskId}/accept` | Driver accepts a task |
| `POST` | `/tasks/{taskId}/complete` | Driver marks task complete |
| `POST` | `/tasks/{taskId}/cancel` | Passenger or driver cancels |
| `POST` | `/tasks/{taskId}/location` | REST fallback for driver GPS update |

### WebSocket

Connect to: `ws://host/api/ws` (SockJS fallback enabled)

| Direction | Destination | Description |
|---|---|---|
| Client → Server | `/app/task/{taskId}/location` | Driver publishes GPS update |
| Server → Client | `/topic/task/{taskId}` | Passenger receives live driver position |

---

## Quick Start

### 1. Start PostgreSQL with PostGIS

```bash
docker-compose up postgres -d
```

### 2. Run the app

```bash
./mvnw spring-boot:run
```

Or with Docker:

```bash
docker-compose up --build
```

### 3. Test the API

```bash
# Create a ride request
curl -X POST http://localhost:8080/api/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "taskType": "RIDE",
    "pickupLat": 41.4265,
    "pickupLng": 75.9912,
    "destLat": 41.4310,
    "destLng": 75.9980,
    "phoneNumber": "+996700123456",
    "deviceId": "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11",
    "lang": "ru"
  }'

# Driver fetches nearby tasks (5 km radius)
curl "http://localhost:8080/api/tasks/nearby?lat=41.4265&lng=75.9912&radiusKm=5"
```

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_USERNAME` | `naryndrive` | PostgreSQL username |
| `DB_PASSWORD` | `naryndrive` | PostgreSQL password |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/naryndrive` | JDBC URL |

---

## Key Design Decisions

- **No auth** — `device_id` (UUID) is generated client-side on first launch and sent with every request.
- **Phone privacy** — phone numbers are **never** returned in the public nearby-tasks feed. They are only revealed in the task response after a driver accepts. On completion, the number is masked (`+996***56`).
- **PostGIS** — pickup and destination stored as `GEOGRAPHY(POINT, 4326)` for accurate radius queries via `ST_DWithin`.
- **Optimistic locking** — `@Version` on `ActiveTask` prevents race conditions when two drivers try to accept the same task simultaneously.
- **TTL expiry** — `TaskExpiryScheduler` runs every 5 minutes and bulk-expires PENDING tasks past their `expires_at`.
- **WebSocket throttle** — client should send location updates every 5–10 seconds to save battery. SockJS provides reconnect fallback for weak 4G connectivity in Naryn.

---

## Sprint Map

| Sprint | Goal | Status |
|---|---|---|
| 1 | Spring Boot + PostgreSQL + UUID session + `/tasks` API | ✅ Done |
| 2 | PostGIS nearby query + Liquibase migrations + expiry scheduler | ✅ Done |
| 3 | Accept/Complete/Cancel + phone reveal + rate limiting | ✅ Done |
| 4 | WebSocket STOMP live tracking + SockJS reconnect | ✅ Done |

---

## Next Steps (Post-MVP)

- [ ] Flutter mobile app (separate repo)
- [ ] Push notifications (FCM) when a driver accepts
- [ ] Driver rating (lightweight, anonymous)
- [ ] Kyrgyz/Russian i18n on error messages
- [ ] Production deployment on a VPS in Bishkek

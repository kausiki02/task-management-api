# Task Management API

A Spring Boot REST API for managing tasks, built with Domain-Driven Design (DDD) principles.

## Tech Stack

- Java 17
- Spring Boot 3.2.5
- Spring Validation (Jakarta)
- JUnit 5 + Mockito
- Maven

## Prerequisites

- Java 17+
- Maven 3.8+

Verify your setup:
```bash
java -version
mvn -version
```

## Running the Application

```bash
cd task-management-api
mvn spring-boot:run
```

The server starts on `http://localhost:8080`.

## Running Tests

```bash
mvn test
```

## Building a JAR

```bash
mvn clean package
java -jar target/task-management-api-0.0.1-SNAPSHOT.jar
```

---

## API Reference

### Create Task
```
POST /tasks
Content-Type: application/json

{
  "title": "Fix production bug",
  "description": "Investigate memory leak",
  "status": "PENDING",
  "due_date": "2026-06-01"
}
```
- `title` — required
- `due_date` — required, must be a future date (ISO 8601: `YYYY-MM-DD`)
- `status` — optional, defaults to `PENDING`. Values: `PENDING`, `IN_PROGRESS`, `DONE`
- `description` — optional

**Response: 201 Created**

---

### Get Task
```
GET /tasks/{id}
```
**Response: 200 OK** or **404 Not Found**

---

### Update Task
```
PUT /tasks/{id}
Content-Type: application/json

{
  "title": "Updated title",
  "status": "IN_PROGRESS"
}
```
All fields are optional. Only provided fields are updated.

**Response: 200 OK** or **404 Not Found**

---

### Delete Task
```
DELETE /tasks/{id}
```
**Response: 204 No Content** or **404 Not Found**

---

### List All Tasks
```
GET /tasks?status=PENDING&page=0&size=10
```
| Param | Description | Default |
|-------|-------------|---------|
| `status` | Filter by status (`PENDING`, `IN_PROGRESS`, `DONE`) | all |
| `page` | Page number (0-indexed) | `0` |
| `size` | Page size | `10` |

Results are sorted by `due_date` ascending.

**Response: 200 OK**

---

## Project Structure (DDD)

```
src/main/java/com/neoflo/taskmanagement/
├── domain/
│   ├── model/          # Task entity, TaskStatus enum
│   └── repository/     # TaskRepository interface
├── application/
│   └── service/        # TaskService interface + TaskServiceImpl
├── infrastructure/
│   └── repository/     # InMemoryTaskRepository (ConcurrentHashMap)
└── interfaces/
    ├── controller/      # TaskController (HTTP layer)
    ├── dto/             # CreateTaskRequest, UpdateTaskRequest, TaskResponse
    └── exception/       # TaskNotFoundException, GlobalExceptionHandler, ErrorResponse
```

## Error Responses

All errors return a consistent JSON body:

```json
{
  "status": 404,
  "message": "Task not found with id: abc123",
  "timestamp": "2026-05-05T10:30:00"
}
```

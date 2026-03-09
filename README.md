# WhatsApp Order Bot

Architecture:
Customer WhatsApp → WhatsApp Web automation → Node.js connector → Spring Boot REST API → PostgreSQL database

## Project Structure

- `src/main/java/com/mail/send/whatsapporderbot` Spring Boot backend
- `bot/` Node.js WhatsApp Web connector (whatsapp-web.js)
- `Dockerfile` Spring Boot container build
- `compose.yaml` Docker Compose for bot + PostgreSQL

## Spring Boot API

Endpoint: `POST /api/message`

Request body:
```json
{
  "phone": "string",
  "message": "string"
}
```

Response: plain text to send back to WhatsApp.

## Configuration

Spring Boot environment variables:
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SERVER_PORT` (optional)

Node.js environment variables:
- `BOT_API_URL` (base URL for Spring Boot, ex: `http://your-backend-host:8080`)

## Bot Behavior

- "hi" or "menu" → returns the menu
- "1" → saves Chicken Biryani
- "2" → saves Veg Biryani
- "3" → saves Fried Rice

## Quick Start (Local Dev)

1. Start PostgreSQL and Node.js bot:
```bash
docker compose up -d --build
```
2. Run Spring Boot with Maven:
```bash
./mvnw spring-boot:run
```

## Deployment (VPS / Cloud VM)

See `DEPLOYMENT.md`.

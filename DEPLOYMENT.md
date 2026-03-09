# Deployment Guide (Linux VPS)

This setup assumes:
- Spring Boot API runs on a cloud VM
- PostgreSQL runs on a remote DB server
- Node.js bot runs as a background service

## 1) Provision the DB Server

Install PostgreSQL on the DB server and create a database/user:
```bash
sudo -u postgres psql
CREATE DATABASE whatsapp_orders;
CREATE USER whatsapp_user WITH ENCRYPTED PASSWORD 'strong_password';
GRANT ALL PRIVILEGES ON DATABASE whatsapp_orders TO whatsapp_user;
```

Allow remote connections in `postgresql.conf` and `pg_hba.conf`, then restart:
```bash
sudo systemctl restart postgresql
```

## 2) Deploy the Spring Boot API (Java 17)

On the API server:
```bash
sudo apt-get update
sudo apt-get install -y openjdk-17-jre
```

Build the JAR:
```bash
mvn -DskipTests package
```

Run the API with environment variables:
```bash
export SPRING_DATASOURCE_URL=jdbc:postgresql://DB_HOST:5432/whatsapp_orders
export SPRING_DATASOURCE_USERNAME=whatsapp_user
export SPRING_DATASOURCE_PASSWORD=strong_password
export SERVER_PORT=8080

java -jar target/whatsapp-order-bot-0.0.1-SNAPSHOT.jar
```

### Optional: systemd service
Create `/etc/systemd/system/whatsapp-api.service`:
```ini
[Unit]
Description=WhatsApp Order API
After=network.target

[Service]
User=ubuntu
WorkingDirectory=/opt/whatsapp-order-bot
Environment=SPRING_DATASOURCE_URL=jdbc:postgresql://DB_HOST:5432/whatsapp_orders
Environment=SPRING_DATASOURCE_USERNAME=whatsapp_user
Environment=SPRING_DATASOURCE_PASSWORD=strong_password
Environment=SERVER_PORT=8080
ExecStart=/usr/bin/java -jar /opt/whatsapp-order-bot/target/whatsapp-order-bot-0.0.1-SNAPSHOT.jar
Restart=always

[Install]
WantedBy=multi-user.target
```

Enable:
```bash
sudo systemctl daemon-reload
sudo systemctl enable --now whatsapp-api
```

## 3) Deploy the Node.js Bot

Install Node.js 20+ and run the bot:
```bash
cd /opt/whatsapp-order-bot/bot
npm install
export BOT_API_URL=http://API_HOST:8080
npm start
```

Scan the QR code once to authenticate WhatsApp Web.

### Optional: systemd service
Create `/etc/systemd/system/whatsapp-bot.service`:
```ini
[Unit]
Description=WhatsApp Order Bot
After=network.target

[Service]
User=ubuntu
WorkingDirectory=/opt/whatsapp-order-bot/bot
Environment=BOT_API_URL=http://API_HOST:8080
ExecStart=/usr/bin/npm start
Restart=always

[Install]
WantedBy=multi-user.target
```

Enable:
```bash
sudo systemctl daemon-reload
sudo systemctl enable --now whatsapp-bot
```

## 4) Docker (Optional for local dev)

Build backend image:
```bash
docker build -t whatsapp-order-api .
```

Compose for bot + PostgreSQL:
```bash
docker compose up -d --build
```

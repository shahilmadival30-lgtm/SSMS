# Deployment Guide

## Production Stack (Docker Compose)
1. Copy the environment template:
   ```bash
   cp .env.example .env
   ```
2. Configure strong production secrets in `.env`:
   - `POSTGRES_PASSWORD`: Strong random database password
   - `JWT_SECRET`: Cryptographically random secret (>= 64 characters)
   - `CORS_ALLOWED_ORIGINS`: Exact HTTPS domain(s) of your frontend
   - `SPRING_PROFILES_ACTIVE=prod`
3. Build and start all services:
   ```bash
   docker compose up --build -d
   ```
4. Verify container health:
   ```bash
   docker compose ps
   curl http://localhost:8080/actuator/health
   ```

## Services
- `ssms-postgres` (`postgres:16-alpine`): Persistent volume `ssms_pgdata`
- `ssms-backend` (`eclipse-temurin:21-jre-alpine`): Runs non-root as `ssms`, persistent `ssms_uploads` volume, built-in `/actuator/health` check
- `ssms-frontend` (`nginx:1.27-alpine`): Serves built SPA, proxies `/api/` to `backend:8080`, applies gzip & security headers

## Reverse Proxy / HTTPS
Place a TLS terminator (Caddy, Traefik, Nginx + Certbot, or cloud Load Balancer) in front of port `80` / `443` with automatic certificate renewal.

## Database Backups & Restore
```bash
# Backup
./scripts/backup-db.sh

# Restore
cat database/backups/<file>.sql | docker exec -i ssms-postgres psql -U ssms_user -d smart_student_management
```

## Optional External Integrations
- **SMTP Email**: Set `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM`.
- **Online Payments**: Set `PAYMENT_PROVIDER`, `PAYMENT_API_KEY`, `PAYMENT_WEBHOOK_SECRET` and implement provider webhook signature verification before enabling `ONLINE_GATEWAY`.

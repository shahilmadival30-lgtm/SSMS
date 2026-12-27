# Running Smart Student Management System in VS Code

Follow these steps to open and run the entire project locally in **Visual Studio Code** (Windows, macOS, or Linux).

## 1. Prerequisites
Install these on your computer:
1. **Visual Studio Code** — https://code.visualstudio.com/
2. **Java 21 (JDK)** — Temurin/Adoptium JDK 21 (`java -version`)
3. **Apache Maven 3.9+** — (`mvn -version`)
4. **Node.js 20 or 22 LTS** — (`node -v` & `npm -v`)
5. **Docker Desktop** — (`docker --version`, used for PostgreSQL 16; or install PostgreSQL 16 locally)

## 2. Open the Project in VS Code
1. Unzip `smart-student-management-system.zip` (or clone your Git repo).
2. In VS Code, click **File → Open Folder…** and select `smart-student-management-system/`.
3. When VS Code prompts **"Do you want to install the recommended extensions?"**, click **Install** (this installs Java Extension Pack, Spring Boot Extension Pack, Tailwind CSS IntelliSense, Docker, and PostgreSQL tools from `.vscode/extensions.json`).

## 3. Run the Whole Project (Pick Any Method)

### Option A — One-Click Script (Fastest)
Open a VS Code terminal (`Ctrl + \`` or `Cmd + \``):
- **Windows:** `.\scripts\start-dev.bat`
- **macOS / Linux:** `chmod +x scripts/*.sh && ./scripts/start-dev.sh`

### Option B — VS Code Built-in Tasks
1. Press `Ctrl+Shift+P` (`Cmd+Shift+P` on macOS).
2. Run **Tasks: Run Task** → select **Start PostgreSQL (Docker)**.
3. Once PostgreSQL is up, run **Tasks: Run Task** → **2. Install Frontend Packages** (first time only).
4. Run **Tasks: Run Task** → **3. Run Spring Boot Backend** (starts API on `:8080`).
5. Run **Tasks: Run Task** → **4. Run React Frontend (Vite)** (starts UI on `:5173`).

### Option C — F5 Debugging in VS Code
1. Open the **Run and Debug** panel (`Ctrl+Shift+D`).
2. Select **Debug Spring Boot Backend** and press `F5` (it automatically starts PostgreSQL first).
3. In a second terminal, run `cd frontend && npm install && npm run dev`.

### Option D — Run Everything in Docker (No local Java/Node needed)
```bash
cp .env.example .env
docker compose up --build -d
```
Then open **http://localhost** (and API docs at **http://localhost:8080/swagger-ui.html**).

## 4. Local URLs
| Service | URL |
|---|---|
| React Frontend (dev) | http://localhost:5173 |
| React Frontend (Docker) | http://localhost |
| Spring Boot REST API | http://localhost:8080/api/v1 |
| Swagger / OpenAPI UI | http://localhost:8080/swagger-ui.html |
| Actuator Health | http://localhost:8080/actuator/health |

## 5. Seeded Demo Logins
On first boot, Flyway creates all tables and `DemoDataSeeder` creates one sample institution (`St. Aurelia Institute of Technology`):
| Role | Email | Password |
|---|---|---|
| Super Admin | `superadmin@ssms.edu` | `SuperAdmin@123` |
| College Admin | `admin@sait.edu` | `Admin@123` |
| Principal | `principal@sait.edu` | `Principal@123` |
| HOD (CSE) | `hod.cse@sait.edu` | `Hod@12345` |
| Teacher | `teacher@sait.edu` | `Teacher@123` |
| Student | `student@sait.edu` | `Student@123` |
| Parent | `parent@sait.edu` | `Parent@123` |

## 6. Run Tests in VS Code
Press `Ctrl+Shift+P` → **Tasks: Run Task** → **Run All Tests (Backend + Frontend)**, or run manually:
```bash
cd backend && mvn test
cd frontend && npm test
```

## 7. Common Troubleshooting
- **Port 5432 already in use**: Stop your local PostgreSQL service or change `POSTGRES_PORT` in `.env` and `DATABASE_URL` in `backend/src/main/resources/application.yml`.
- **Port 8080 already in use**: Set `SERVER_PORT=8081` and update the proxy target in `frontend/vite.config.ts`.
- **VS Code Java errors after unzip**: Run `Ctrl+Shift+P` → **Java: Clean Java Language Server Workspace** → restart VS Code.
- **If using local PostgreSQL instead of Docker**: Create database `smart_student_management`, user `ssms_user` with password `ssms_local_dev_password` (or pass `POSTGRES_USER` / `POSTGRES_PASSWORD` env vars).

# Connecting Smart Student Management System to Supabase

Supabase provides a managed cloud PostgreSQL database, so you **do not need Docker or local PostgreSQL** installed on Windows.

## Step 1: Create a Supabase Project
1. Go to https://supabase.com and sign in.
2. Click **New project**.
3. Pick a name (e.g., `ssms`), a strong **Database Password** (save it!), and a region close to you (e.g., **South Asia (Mumbai)** / `ap-south-1`).
4. Wait ~1 minute for the database to finish provisioning.

## Step 2: Copy Your **Session Pooler** Connection Details
> **Important:** Use **Session pooler (port `5432`)**, NOT Direct connection (IPv6-only on free plans) and NOT Transaction pooler (port `6543`, which breaks Flyway DDL migrations).

1. Inside your Supabase project, click **Connect** (top bar).
2. Choose **Method: Session pooler**.
3. Note these 3 values from the connection string (`postgresql://postgres.<ref>:[YOUR-PASSWORD]@aws-0-<region>.pooler.supabase.com:5432/postgres`):
   - **Host:** e.g. `aws-0-ap-south-1.pooler.supabase.com`
   - **Port:** `5432`
   - **Database:** `postgres`
   - **User:** `postgres.<project-ref>` (include the dot and project ref!)
   - **Password:** the database password you created in Step 1

## Step 3: Put Credentials in Your Local `.env` File
> **Never commit `.env` to GitHub** (it is already in `.gitignore`).

Open `C:\SSMS\.env` in VS Code and set:
```env
SPRING_PROFILES_ACTIVE=supabase
DATABASE_URL=jdbc:postgresql://aws-0-ap-south-1.pooler.supabase.com:5432/postgres?sslmode=require&prepareThreshold=0
POSTGRES_USER=postgres.YOUR_PROJECT_REF
POSTGRES_PASSWORD=YOUR_SUPABASE_DB_PASSWORD
JWT_SECRET=replace_with_a_long_random_secret_at_least_64_characters_long_123456
```

*(Replace `aws-0-ap-south-1`, `YOUR_PROJECT_REF`, and `YOUR_SUPABASE_DB_PASSWORD` with your own values from Step 2. If your password has special characters like `@`, `#`, or `%`, do NOT URL-encode them here because Spring Boot reads `POSTGRES_PASSWORD` separately from `DATABASE_URL`.)*

## Step 4: Run in VS Code (Windows PowerShell)
Pull the latest updates first (`git pull`), then run:
```powershell
.\scripts\start-supabase.ps1
```
- The backend automatically connects to Supabase over SSL, runs Flyway migrations (`V1__init_schema.sql` + `V2__seed_roles_permissions.sql`), creates all **43 tables**, and seeds the demo institution (`St. Aurelia Institute of Technology`).
- Check the created tables in Supabase under **Table Editor** or **Database → Tables**.
- Open the app at **http://localhost:5173** and sign in with `admin@sait.edu` / `Admin@123`.

## Security Tip (Recommended on Supabase)
SSMS connects directly via Spring Boot JDBC (it does not use Supabase's browser Data API). In your Supabase dashboard under **Project Settings → Data API**, disable public Data API access to the `public` schema (or enable RLS on all tables) so your tables are only accessible through Spring Boot's authenticated backend.

## Troubleshooting
- **`password authentication failed`**: Double-check `POSTGRES_USER` includes `postgres.<project-ref>` (not just `postgres`) and matches your DB password.
- **`Network is unreachable` / `UnknownHostException`**: Make sure you copied the **Session pooler** host (`*.pooler.supabase.com`), not `db.<ref>.supabase.co`.
- **Running manually without the script (2 PowerShell terminals)**:
  - Terminal 1 (Backend):
    ```powershell
    cd C:\SSMS\backend
    $env:SPRING_PROFILES_ACTIVE="supabase"
    $env:DATABASE_URL="jdbc:postgresql://aws-0-ap-south-1.pooler.supabase.com:5432/postgres?sslmode=require&prepareThreshold=0"
    $env:POSTGRES_USER="postgres.YOUR_PROJECT_REF"
    $env:POSTGRES_PASSWORD="YOUR_SUPABASE_DB_PASSWORD"
    mvn spring-boot:run
    ```
  - Terminal 2 (Frontend):
    ```powershell
    cd C:\SSMS\frontend
    npm install
    npm run dev
    ```

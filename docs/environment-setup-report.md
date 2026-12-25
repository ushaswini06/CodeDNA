# Environment Setup Report — Phase 0

**Project:** CodeDNA — AI-Powered Adaptive Coding Interview Platform  
**Operating System:** Windows 11 (`amd64`)  
**Verification Date:** 2026-12-25  
**Status:** Development environment configured and verified (no application code created yet; Docker intentionally deferred).

---

## 1. Installed Software & Verified Versions

All tools below were verified from a fresh child PowerShell environment loading the updated Windows `Machine` + `User` registry `Path` and `JAVA_HOME`.

| Software | Version | Executable / Install Path | Status |
| :--- | :--- | :--- | :--- |
| **Java (Default)** | `21.0.11` LTS | `C:\Program Files\Java\jdk-21.0.11\bin\java.exe` | Verified |
| **Java Compiler (`javac`)** | `21.0.11` | `C:\Program Files\Java\jdk-21.0.11\bin\javac.exe` | Verified |
| **Java 25 (Co-installed)** | `25` LTS | `C:\Program Files\Java\jdk-25` | Kept installed & untouched |
| **Apache Maven** | `3.9.11` | `C:\Program Files\apache-maven-3.9.11\bin\mvn.cmd` | Verified (uses Java `21.0.11`) |
| **Node.js** | `v26.15.1` | `C:\Program Files\nodejs\node.exe` | Verified |
| **npm (`npm.cmd`)** | `11.21.3` | `C:\Program Files\nodejs\npm.cmd` | Verified (`npm.cmd`) |
| **PostgreSQL Server** | `16.16` (`16.16-4`) | `C:\Program Files\PostgreSQL\16` | Verified (`Running`, `Automatic`) |
| **`psql` CLI** | `16.16` | `C:\Program Files\PostgreSQL\16\bin\psql.exe` | Verified (`localhost:5432` ready) |
| **pgAdmin 4** | Installed with PG 16 | `C:\Program Files\PostgreSQL\16\pgAdmin 4\runtime\pgAdmin4.exe` | Installed |
| **Python (via `py -3.12`)** | `3.12.0` | `C:\Users\ushas\AppData\Local\Programs\Python\Python312\python.exe` | Verified (`venv` available) |
| **pip** | `23.2.1` | Python 3.12 `site-packages\pip` | Verified |
| **Git** | `2.55.0.windows.3` | `C:\Program Files\Git\cmd\git.exe` | Verified (identity unchanged) |
| **Docker** | Not installed | — | Intentionally deferred |

> **Co-installed Python note:** `Python 3.9` and Anaconda (`3.12.7`) also exist on this machine. The Windows `py` launcher defaults to **`-V:3.12 *`** (`Python 3.12.0`), so CodeDNA will use **`py -3.12`** cleanly without reinstalling Python.

---

## 2. Environment Variable & Configuration Changes Made

Only minimal, targeted changes were applied—no unrelated Windows settings were modified and no existing software was reinstalled.

| Setting | Scope | New Value / Change |
| :--- | :--- | :--- |
| `JAVA_HOME` | **User** | Set to `C:\Program Files\Java\jdk-21.0.11` (overrides Machine `JAVA_HOME` for your user account so Maven & Spring Boot use Java 21; JDK 25 remains installed). |
| `Path` (Java order) | **Machine** | Moved `C:\Program Files\Java\jdk-21.0.11\bin` ahead of `C:\Program Files\Common Files\Oracle\Java\javapath` (index `9` → `1`, before Oracle shim at index `2`; all `14` entries preserved in `REG_EXPAND_SZ` format). |
| `Path` (PostgreSQL) | **User** | Appended `C:\Program Files\PostgreSQL\16\bin` so `psql` and `pg_isready` work directly in any new terminal. |
| PowerShell `ExecutionPolicy` | Unchanged | Left as `Undefined` (Windows default). Use `npm.cmd` in PowerShell. |
| Git global identity | Unchanged | Existing identity verified (`user.name`: `ushaswini06`; `user.email`: configured, not modified). |

---

## 3. Detailed Verification Results

### Task 1 — Node.js & npm
- `node -v` → `v26.15.1`
- `npm.cmd -v` → `11.21.3`
- `C:\Program Files\nodejs\` is present in Windows **Machine** `Path`.
- Plain `npm` (`npm.ps1`) is blocked only by the default PowerShell `ExecutionPolicy`; **`npm.cmd`** works cleanly as approved.

### Task 2 — PostgreSQL 16
- Windows Service `postgresql-x64-16` → **`Running`** (`StartType: Automatic`).
- Listening ports → **`5432`** on both IPv4 (`0.0.0.0`) and IPv6 (`::`).
- `psql --version` → `psql (PostgreSQL) 16.16`.
- `pg_isready -h localhost -p 5432` → **`localhost:5432 - accepting connections`**.
- **Stack Builder:** Skipped during installation as requested.
- **Database password:** Set privately by the user inside the installer (never shared or recorded).

### Task 3 — Java 21 & Maven
- `JAVA_HOME` → `C:\Program Files\Java\jdk-21.0.11`.
- `java -version` → `java version "21.0.11" 2026-04-21 LTS` (from `jdk-21.0.11\bin\java.exe`).
- `javac -version` → `javac 21.0.11` (from `jdk-21.0.11\bin\javac.exe`).
- `mvn -version` → `Apache Maven 3.9.11` running on **`Java version: 21.0.11`**.
- JDK 25 check → `C:\Program Files\Java\jdk-25\bin\java.exe` still present and untouched.

### Task 4 — Python 3.12 (AI Service Prep)
- `py -3.12 --version` → `Python 3.12.0`.
- `py -3.12 -m pip --version` → `pip 23.2.1`.
- `venv` module → **AVAILABLE**.
- Virtual environment and AI packages were intentionally **not** created/installed yet (ready for Phase 3).
- When Phase 3 begins, create the isolated venv inside `ai-service/` with:
  ```powershell
  py -3.12 -m venv ai-service\.venv
  ```

### Task 5 — Git
- `git --version` → `git version 2.55.0.windows.3`.
- Global `user.name` → `ushaswini06`.
- Global `user.email` → configured and preserved unchanged.
- Note: `init.defaultBranch` and `core.autocrlf` are currently unset (defaults will apply). Optional: configure `main` as default branch when initializing the repository.

---

## 4. Remaining Notes / Minor Items (No Blockers)

1. **Restart open terminals / IDE windows once** so already-running windows pick up the updated `JAVA_HOME` and `PATH` (`psql`, `java 21`, `node`, `npm.cmd`).
2. **Private `psql` password check:** Run this in your own terminal to confirm your `postgres` password works (never share the password):
   ```powershell
   psql -U postgres -h localhost -p 5432 -d postgres -c "SELECT version();"
   ```
3. **Plain `python` command:** Typing bare `python` still triggers the Microsoft Store shortcut on Windows. Use **`py -3.12`** (clean and works out of the box) instead of changing App Execution Aliases.
4. **Docker:** Intentionally deferred; PostgreSQL 16 runs natively on Windows for local development. Judge0 integration can use a hosted Judge0 endpoint or Docker when we reach Phase 2.
5. **No secrets or credentials** are stored anywhere in this repository.

---

## 5. Next Development Steps (Phase 0 Completion → Phase 1)

1. Confirm your private `psql -U postgres` login test succeeded.
2. Initialize the **Git repository** in `C:\Users\ushas\CodeDNA` with a proper `.gitignore` and `.env.example` (variable names only—no secrets).
3. Create the dedicated PostgreSQL database for CodeDNA (e.g., `codedna`) and a dedicated non-superuser app role if desired.
4. Scaffold minimal skeletons for:
   - `backend/` — Java 21 + Spring Boot 3.x with a `/api/v1/health` endpoint.
   - `frontend/` — React + Vite + Tailwind CSS calling `/api/v1/health` (using `npm.cmd`).
   - `ai-service/` — Python `3.12` venv + FastAPI `/internal/ai/v1/health` endpoint (no Gemini key required yet for health check).
5. Move into **Phase 1** (Flyway `V1` schema, User Authentication, and DSA Question Bank) from [development-roadmap.md](development-roadmap.md).


# CodeDNA Frontend

Planned stack: **React (JavaScript) + Vite + Tailwind CSS + Monaco Editor**.

Communicates **only** with the Spring Boot backend via `/api/v1` REST APIs. Never calls Gemini, Judge0, or PostgreSQL directly.

## Folder Layout
- `public/` — Static public assets.
- `src/assets/` — Images, icons, and local styles.
- `src/components/` — Reusable UI components.
- `src/pages/` — Route-level screens (Login, Question Bank, Workspace, DNA, Roadmap, Analytics).
- `src/services/` — REST API client helpers talking to Spring Boot.
- `src/context/` — Shared client state (such as Auth context).
- `src/utils/` — Small formatting and helper functions.


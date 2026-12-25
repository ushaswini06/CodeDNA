# CodeDNA
### AI-Powered Adaptive Coding Interview Preparation Platform

**Live Application:** https://code-dna-gamma.vercel.app/  
**Source Code:** https://github.com/ushaswini06/CodeDNA

## 1. Project Overview

CodeDNA is a full-stack coding interview preparation platform developed to help learners improve their programming and problem-solving skills through AI-assisted analysis and adaptive practice.

The platform addresses a common limitation of conventional coding practice systems: evaluating submitted solutions without sufficiently addressing the recurring mistakes behind unsuccessful attempts.

CodeDNA introduces an adaptive learning approach that focuses on identifying repeated mistake patterns, understanding individual problem-solving weaknesses and supporting targeted improvement. Its central component, the Adaptive Mistake-to-Mastery Engine, is designed to make practice more relevant to a learner's demonstrated needs.

## 2. Objectives

The primary objectives of CodeDNA are:

- Provide an integrated environment for Data Structures and Algorithms practice.
- Identify recurring mistakes across programming attempts.
- Support learners with AI-assisted hints and explanations.
- Develop an evidence-based understanding of individual problem-solving patterns.
- Encourage targeted practice instead of relying exclusively on random question selection.
- Provide an environment for technical interview preparation.

## 3. Core Functionalities

**Adaptive Mistake-to-Mastery Engine**

Analyses recurring mistakes across coding attempts to help identify areas requiring additional practice and improvement.

**Problem-Solving DNA**

Maintains an evidence-based representation of a learner's problem-solving patterns, helping highlight strengths and recurring weaknesses.

**AI-Assisted Coding Support**

Integrates Google Gemini to provide coding assistance, explanations and hints within the learning workflow.

**Mistake Analysis**

Helps learners examine incorrect approaches and understand potential logical and conceptual errors.

**DSA Practice Environment**

Provides a dedicated interface for working on programming problems involving Data Structures and Algorithms.

**Integrated Coding Workspace**

Uses Monaco Editor to provide an in-browser programming environment for writing and editing solutions.

**Counterexample Challenges**

Supports exploration of challenging inputs and edge cases to improve the learner's understanding of algorithm behaviour.

**AI Interview Practice**

Provides an AI-assisted environment for practising technical interview interactions.

## 4. Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, JavaScript, Vite |
| UI Styling | Tailwind CSS |
| Code Editor | Monaco Editor |
| Frontend Routing | React Router |
| Backend | Java 21, Spring Boot 3.5 |
| API Layer | Spring Web, REST APIs |
| Authentication | Spring Security, JWT |
| Password Security | BCrypt |
| Persistence | Spring Data JPA, Hibernate |
| Database | PostgreSQL |
| Schema Migration | Flyway |
| AI Service | Python, FastAPI |
| AI Integration | Google Gemini 2.5 Flash |
| Data Validation | Pydantic |
| Build Management | Maven |

## 5. System Architecture

The application uses a React-based frontend, a Java Spring Boot backend and a separately deployed Python AI service. PostgreSQL provides persistent data storage.

```mermaid
flowchart TD
    U[User] --> FE[React Frontend]
    FE -->|REST API| BE[Spring Boot Backend]
    BE --> DB[(PostgreSQL Database)]
    BE -->|AI Service Requests| AI[Python FastAPI Service]
    AI --> GEM[Google Gemini API]
    GEM --> AI
    AI --> BE
    BE --> FE
```

### Component Responsibilities

**Frontend:** Responsible for application presentation, user interactions, authentication screens, DSA practice and the coding workspace.

**Backend:** Implements application business logic, authentication, API endpoints, data persistence and communication with the AI service.

**AI Service:** Exposes independent API endpoints for AI-related operations and integrates with the Gemini API.

**Database:** Maintains persistent application information using PostgreSQL.

## 6. Application Deployment

The application is deployed using separate hosting services for the frontend, backend, AI service and database.

| Component | Deployment Platform |
|---|---|
| Frontend | Vercel |
| Spring Boot Backend | Render |
| FastAPI AI Service | Render |
| PostgreSQL Database | Neon |

**Production URL:** https://code-dna-gamma.vercel.app/

Environment-specific configuration and sensitive credentials are managed through deployment environment variables rather than being stored in the source repository.

## 7. Engineering Considerations

- Separation of frontend, backend and AI service responsibilities.
- REST-based communication between application components.
- JWT-based authentication and BCrypt password hashing.
- Persistent relational data storage using PostgreSQL.
- Independent deployment of the AI service.
- Environment-based configuration for deployment portability.
- Automated testing for backend and AI service components.

## 8. Future Enhancements

- Integration of Judge0 for actual source-code compilation and execution.
- Expanded support for programming languages.
- More comprehensive performance analytics.
- Improved adaptive recommendation mechanisms.
- Additional technical interview assessment capabilities.

*Note: The current coding workspace includes Gemini-based simulated execution. Actual compiler-based execution through Judge0 is a planned enhancement.*

## 9. Author

**Ushaswini Allam**

GitHub: https://github.com/ushaswini06

---

**CodeDNA — Adaptive learning through evidence-based problem-solving analysis.**

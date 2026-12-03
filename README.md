# FinGuard AI — Autonomous Banking Dispute Resolution Platform

FinGuard AI is a full-stack fintech dispute management platform built with **Java 21, Spring Boot, Spring AI, Resilience4j, MySQL, and Angular**. It combines Retrieval-Augmented Generation (RAG), deterministic AI `@Tool` calling, circuit-breaker fault tolerance, and Role-Based Access Control (RBAC) to evaluate and triage customer transaction disputes in real time.

---

## Key Features

- **Policy-Grounded AI Dispute Adjudication (Spring AI + Groq):** Uses `QuestionAnswerAdvisor` with an embedded vector store (`SimpleVectorStore` + ONNX Transformers) to retrieve bank dispute policy rules (`RULE-01` through `RULE-05`) and enforces structured JSON output via `BeanOutputConverter`.
- **Deterministic Tool Calling (`@Tool`):** Exposes `AccountHistoryTools.countPastDisputes` to the LLM so the model queries real historical dispute counts per account before deciding whether to `AUTO_REFUND`, `REJECT`, or `ESCALATE_TO_AGENT`.
- **Fault-Tolerant Core Banking Integration:** Simulates external settlement verification using **WireMock** wrapped in a **Resilience4j Circuit Breaker** to gracefully degrade when downstream banking services fail or time out.
- **Stateless JWT & Role-Based Access Control (RBAC):**
  - `ROLE_CUSTOMER`: Creates transactions, views account ledger history, and submits AI-evaluated disputes.
  - `ROLE_ANALYST`: Accesses the Escalated Dispute Triage Workbench (`UNDER_REVIEW` queue) to approve (`RESOLVED`) or reject (`REJECTED`) escalated claims with audit notes.
- **Reactive Angular Frontend:** Built with Angular standalone components and Signals, featuring role-aware UI routing, optimistic loading states, and glassmorphic styling.

---

## Architecture Flow

```text
Angular SPA (Signals + JWT Interceptor)
        │
        ▼
Spring Security Filter Chain (Stateless JWT + Endpoint RBAC)
        │
        ▼
TransactionService (@Transactional)
   ├──► CoreBankingClient ──► Resilience4j Circuit Breaker ──► WireMock Stub (:8089)
   └──► DisputeAiService (Spring AI ChatClient)
           ├──► QuestionAnswerAdvisor (Policy RAG Vector Store)
           ├──► AccountHistoryTools (@Tool -> MySQL Dispute Count)
           └──► Groq LLM (Structured JSON via BeanOutputConverter)
        │
        ▼
MySQL Database (Transactions, Dispute Verdicts & Analyst Audit Notes)
```

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 4, Spring Security (JWT), Spring Data JPA, Lombok |
| **AI & RAG** | Spring AI (`ChatClient`, `@Tool`, `BeanOutputConverter`, `QuestionAnswerAdvisor`), Groq API, ONNX Transformers |
| **Resilience & Testing** | Resilience4j (Circuit Breaker), WireMock Standalone, JUnit 5, Mockito |
| **Frontend** | Angular (Standalone Components, Signals, HttpClient), TypeScript, CSS3 |
| **Database** | MySQL 8+ |

---

## API Endpoints

| Method | Endpoint | Required Role | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Public | Authenticates user credentials and returns a signed JWT |
| `POST` | `/api/v1/transactions` | `ROLE_CUSTOMER` | Creates a new settled transaction for an account |
| `GET` | `/api/v1/transactions/account/{accountNumber}` | Authenticated | Retrieves transaction ledger history for an account |
| `POST` | `/api/v1/transactions/{transactionRef}/dispute` | `ROLE_CUSTOMER` | Evaluates a dispute via Core Banking stub + Spring AI RAG/Tools |
| `GET` | `/api/v1/transactions/escalated` | `ROLE_ANALYST` | Fetches `UNDER_REVIEW`, `RESOLVED`, and `REJECTED` disputes |
| `PUT` | `/api/v1/transactions/{transactionRef}/resolve` | `ROLE_ANALYST` | Resolves an escalated dispute (`RESOLVED` or `REJECTED`) with notes |

---

## Local Setup & Running

### Prerequisites

| Dependency | Version | Purpose |
| :--- | :--- | :--- |
| **Java JDK** | 21+ | Runs Spring Boot backend & embedded ONNX Transformers |
| **Node.js & npm** | 20+ | Builds and serves the Angular frontend |
| **MySQL** | 8.0+ | Persists transactions, AI verdicts, and analyst audit logs |
| **Groq API Key** | Active Key | Powers LLM dispute adjudication (`llama-3.3-70b-versatile`) |

### 1. Database Setup

```sql
CREATE DATABASE IF NOT EXISTS finguard_db;
```

### 2. Backend Setup (Spring Boot)

```bash
cd backend
export GROQ_API_KEY="your_groq_api_key_here"
./mvnw spring-boot:run
```

| Service | Port | Description |
| :--- | :--- | :--- |
| **Spring Boot API** | `8080` | Main REST API and Spring Security JWT endpoints |
| **WireMock Stub** | `8089` | Simulated Core Banking settlement verification server |

### 3. Frontend Setup (Angular)

```bash
cd frontend
npm install
npm start
```

Open `http://localhost:4200` in your browser.

### 4. Demo Accounts (Auto-Seeded on Startup)

| Role | Username | Password | Access Scope |
| :--- | :--- | :--- | :--- |
| **Customer** | `customer` | `pass123` | Create transactions & raise AI disputes |
| **Fraud Analyst** | `analyst` | `pass123` | Triage & resolve escalated disputes |

---

## Running Unit Tests

```bash
cd backend
./mvnw test
```

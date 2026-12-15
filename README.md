# LexFlow CLM — Contract Lifecycle Management

An end-to-end enterprise **Contract Lifecycle Management (CLM)** application built with a **Spring Boot** REST API backend (`backend/`) and a **Next.js TypeScript + Tailwind CSS** frontend (`frontend/`).

It enforces a strict contract approval workflow with role-based JWT security, immutable post-signature locking, versioned PDF/DOCX document storage, an audit log timeline, and scheduled daily expiration checks.

---

## Architecture Overview

### Backend (`backend/`)
- **Framework**: Spring Boot `4.2.0` (Java `17`), Spring Web MVC, Spring Data JPA, Spring Validation
- **Database**: File-based H2 (`jdbc:h2:file:./data/contractdb`) with H2 Console enabled at `/h2-console`
- **Security**: Stateless JWT authentication (`io.jsonwebtoken:jjwt-*` `0.12.6`), `BCryptPasswordEncoder`, method-level `@PreAuthorize` rules, and CORS configured for `http://localhost:3000`
- **File Storage**: Local disk multipart storage (`./uploads`, max `20MB` per file / `25MB` per request) supporting `.pdf` and `.docx` documents with sequential version numbers (`v1`, `v2`, ...)
- **Scheduling**: `@Scheduled(cron = "0 0 0 * * *")` daily job (`ContractExpirationScheduler`) that automatically activates `SIGNED` contracts on their `startDate` and expires `ACTIVE`/`SIGNED` contracts past their `endDate`
- **Domain Entities**: `User`, `Vendor`, `Contract`, `ContractVersion`, `AuditLog`

### Frontend (`frontend/`)
- **Framework**: Next.js `16.5.1` (App Router, Turbopack), React `19.3.1`, TypeScript `5`
- **Styling & Icons**: Tailwind CSS `4.3.3` and `lucide-react`
- **Pages**:
  - `/login` — Email/password login + one-click demo persona sign-in buttons
  - `/dashboard` — Portfolio KPI cards (`/api/contracts/stats`), status filter tabs, search bar, New Contract modal with PDF/DOCX upload, and contracts table
  - `/dashboard/contracts/[id]` — Lifecycle stepper, role-gated workflow action buttons, inline authenticated PDF preview (plus DOCX download card), version history & upload, contract metadata, and audit log timeline

---

## Contract Lifecycle State Machine

```text
DRAFT ──(/submit)──▶ UNDER_REVIEW ──(/approve)──▶ APPROVED ──(/sign)──▶ SIGNED ──(/activate or daily job)──▶ ACTIVE ──(daily job)──▶ EXPIRED
  ▲                       │
  └──(/request-changes)───┘
```

- **Strict Transitions**: Enforced in `ContractService` via `ContractStatus.canTransitionTo(...)`. Invalid transitions return `409 Conflict`.
- **Post-Signature Locking**: Once a contract reaches `SIGNED` (`SIGNED`, `ACTIVE`, `EXPIRED`), metadata edits (`PUT`), deletions (`DELETE`), and new document uploads (`POST /documents`) are blocked (`409 Conflict`).
- **Audit Trail**: Every creation, update, deletion, document upload, manual workflow transition, and scheduled system transition is persisted in `AuditLog`.

---

## Seeded Demo Accounts

On startup, `DataSeeder` idempotently seeds 3 demo users (all using password **`password123`**), 4 sample vendors, and 6 realistic sample contracts spanning `DRAFT`, `UNDER_REVIEW`, `APPROVED`, `SIGNED`, `ACTIVE`, and `EXPIRED`:

| Role | Email | Password | Permissions |
| :--- | :--- | :--- | :--- |
| `CREATOR` | `creator@demo.com` | `password123` | Create/edit/delete pre-signed contracts, manage vendors, upload documents, submit drafts for review, activate signed contracts |
| `LEGAL_REVIEWER` | `reviewer@demo.com` | `password123` | View contracts, upload redlined documents, approve (`UNDER_REVIEW -> APPROVED`) or request changes (`UNDER_REVIEW -> DRAFT`) |
| `SIGNATORY` | `signatory@demo.com` | `password123` | View contracts, execute/sign approved contracts (`APPROVED -> SIGNED`), activate signed contracts |

---

## REST API Endpoints

All endpoints except `/api/auth/login` and `/h2-console/**` require a `Authorization: Bearer <jwt>` header.

### Authentication (`/api/auth`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/login` | Public | Authenticate with email/password and receive JWT + user profile |
| `GET` | `/api/auth/me` | Authenticated | Get the current authenticated user's profile |

### Contracts (`/api/contracts`)
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/contracts` | All roles | List contracts with optional `status`, `vendorId`, and `search` query params |
| `GET` | `/api/contracts/stats` | All roles | Dashboard KPI metrics (`totalContracts`, counts by status, `expiringSoonCount`, `totalValue`, `activeValue`) |
| `GET` | `/api/contracts/{id}` | All roles | Get full contract details, vendor info, and document versions |
| `POST` | `/api/contracts` | `CREATOR` | Create a new contract in `DRAFT` status |
| `PUT` | `/api/contracts/{id}` | `CREATOR` | Update contract metadata (blocked once `SIGNED`) |
| `DELETE` | `/api/contracts/{id}` | `CREATOR` | Delete contract (blocked once `SIGNED`) |
| `POST` | `/api/contracts/{id}/submit` | `CREATOR` | Transition `DRAFT -> UNDER_REVIEW` |
| `POST` | `/api/contracts/{id}/approve` | `LEGAL_REVIEWER` | Transition `UNDER_REVIEW -> APPROVED` |
| `POST` | `/api/contracts/{id}/request-changes` | `LEGAL_REVIEWER` | Transition `UNDER_REVIEW -> DRAFT` with review comments |
| `POST` | `/api/contracts/{id}/sign` | `SIGNATORY` | Transition `APPROVED -> SIGNED` and lock contract |
| `POST` | `/api/contracts/{id}/activate` | `SIGNATORY`, `CREATOR` | Transition `SIGNED -> ACTIVE` |
| `POST` | `/api/contracts/{id}/documents` | `CREATOR`, `LEGAL_REVIEWER` | Multipart upload of `.pdf` or `.docx` (`file`, optional `notes`), blocked once `SIGNED` |
| `GET` | `/api/contracts/{id}/documents` | All roles | List all document versions for a contract |
| `GET` | `/api/contracts/{id}/documents/{versionId}/download` | All roles | Download a specific contract document version |
| `GET` | `/api/contracts/{id}/audit-logs` | All roles | Get audit log timeline for a contract |

### Vendors & Audit Logs
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/vendors` | All roles | List all vendors |
| `GET` | `/api/vendors/{id}` | All roles | Get vendor by ID |
| `POST` | `/api/vendors` | `CREATOR` | Create a new vendor |
| `PUT` | `/api/vendors/{id}` | `CREATOR` | Update a vendor |
| `DELETE` | `/api/vendors/{id}` | `CREATOR` | Delete a vendor |
| `GET` | `/api/audit-logs` | All roles | List all audit log events across contracts |

---

## Setup & Running Locally

### Prerequisites
- **Java 17+** (for Spring Boot backend)
- **Node.js 20+** and **npm** (for Next.js frontend)

### 1. Start the Backend (`http://localhost:8080`)
From the `backend/` directory:

```bash
# Windows (PowerShell / CMD)
.\mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

- API base URL: `http://localhost:8080`
- H2 Database file: `backend/data/contractdb`
- Uploaded documents: `backend/uploads/`
- H2 Console: `http://localhost:8080/h2-console`
  - **JDBC URL**: `jdbc:h2:file:./data/contractdb`
  - **Username**: `sa`
  - **Password**: *(leave blank)*

### 2. Start the Frontend (`http://localhost:3000`)
From the `frontend/` directory:

```bash
npm install
npm run dev
```

Open `http://localhost:3000` in your browser. It will redirect to `/login`, where you can click any of the three demo persona buttons to explore the full workflow.

> **Optional configuration**: To point the frontend at a non-default API host, set `NEXT_PUBLIC_API_BASE_URL` (defaults to `http://localhost:8080`) in `frontend/.env.local`.

---

## Project Structure

```text
contract-manager/
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/backend/
│       │   ├── controller/     # AuthController, ContractController, VendorController, AuditLogController
│       │   ├── dto/            # Request & response DTOs
│       │   ├── entity/         # User, Vendor, Contract, ContractVersion, AuditLog, Role, ContractStatus
│       │   ├── exception/      # Custom exceptions + GlobalExceptionHandler
│       │   ├── repository/     # Spring Data JPA repositories
│       │   ├── security/       # JwtService, JwtAuthenticationFilter, CustomUserDetailsService, SecurityConfig
│       │   └── service/        # ContractService, AuthService, VendorService, FileStorageService, AuditLogService, DataSeeder, ContractExpirationScheduler
│       └── resources/
│           └── application.properties
├── frontend/
│   ├── package.json
│   └── src/
│       ├── app/
│       │   ├── login/page.tsx
│       │   ├── dashboard/page.tsx
│       │   ├── dashboard/contracts/[id]/page.tsx
│       │   ├── layout.tsx
│       │   └── page.tsx
│       ├── components/         # AppShell, AuthContext, ContractDetailClient, NewContractModal, StatusBadge
│       ├── lib/                # api.ts, format.ts
│       └── types/              # contract.ts
└── README.md
```

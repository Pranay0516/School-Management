# School Management API

Spring Boot API for the shared-database, shared-schema school platform. School-owned entities
carry a `school_id` foreign key; Hibernate applies the authenticated school scope to repository
queries, while entity lifecycle checks reject cross-school loads and writes. The super-admin is
unscoped and has access to school provisioning and platform subscription management.

## First startup

To run MySQL and the API in Docker with the Angular frontend, follow the
[Docker development stack instructions](../README.md).

Configure a stable 32-byte-or-longer random signing key and one bootstrap super-admin. Do not
commit these values. The super-admin bootstrap is idempotent and refuses to reuse a username
already assigned to a non-super-admin account.

```powershell
$bytes = [byte[]]::new(32)
[Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$env:APP_JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:APP_BOOTSTRAP_SUPER_ADMIN_USERNAME = "platform@example.com"
$env:APP_BOOTSTRAP_SUPER_ADMIN_PASSWORD = "<unique-password-of-at-least-12-characters>"

Push-Location .\school-management-api
mvn spring-boot:run
Pop-Location
```

`APP_JWT_SECRET` must remain stable across restarts or outstanding access tokens will stop
validating. Tokens use HS256, include `userId`, `customId`, `role`, and (for school accounts)
`schoolId`, and expire after 30 minutes by default. Override the lifetime with
`APP_JWT_LIFETIME_SECONDS`. All protected API calls use `Authorization: Bearer <token>`.
The Angular app stores the token in tab-scoped `sessionStorage`.

For a persistent MySQL database set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and
`SPRING_DATASOURCE_PASSWORD`. The Docker Compose setup configures these to connect to its MySQL
service and creates the database on first initialization. When running the API directly on the
host, the default development configuration connects to MySQL on `localhost`. Configure a
production schema migration process and use `SPRING_JPA_HIBERNATE_DDL_AUTO=validate` in
production; automatic `update` is retained for the existing development workflow.
The application does not fall back to an in-memory database. If MySQL is unavailable or its
credentials are rejected, startup fails and Maven reports the datasource connection error.

School admins can update their school's display name and PNG/JPEG logo from **School Branding**.
Logo bytes are stored in a separate MySQL branding record (1 MB maximum). Super admins set a
unique school subdomain when registering each school; branding and login tenant checks use that
subdomain (for example, `riverdale.skoolversa.in`). Provision wildcard DNS and TLS for
`*.skoolversa.in` and route those hosts to the frontend before enabling school subdomains.
For local development, open `http://riverdale.localhost:4200` (replace `riverdale` with the
configured subdomain) to preview that school's branding. Existing schools fall back to their
lowercase school code until migrated.
For an existing database, apply `src/main/resources/db/tenancy/mysql-school-branding-upgrade.sql`
before starting with `ddl-auto: validate`.
For an existing database, also apply the matching
`src/main/resources/db/tenancy/mysql-school-subdomains-upgrade.sql` or
`src/main/resources/db/tenancy/postgresql-school-subdomains-upgrade.sql` once before starting
with `ddl-auto: validate`. This backfills current schools with their lowercase school codes.
For an existing database with teacher department labels, apply the matching
`src/main/resources/db/tenancy/mysql-school-departments-upgrade.sql` or
`src/main/resources/db/tenancy/postgresql-school-departments-upgrade.sql` after the teacher
department column migration. It creates school-scoped department records from existing teacher
assignments.

## UAT and production profiles

Activate the Spring profile with `SPRING_PROFILES_ACTIVE=uat` or
`SPRING_PROFILES_ACTIVE=prod`. Both profiles require external database connection values,
the bootstrap super-admin username/password, and a stable `APP_JWT_SECRET`; keep credentials
in the deployment platform's secret store, not in source control. `APP_CORS_ALLOWED_ORIGINS`
can be set to a comma-separated list when the Angular app is hosted on a different origin.
The profiles use `ddl-auto: validate` and disable Open Session in View; apply a complete
schema migration before starting them. The checked-in tenancy DDL is not yet a complete
baseline for every application table, so do not point these profiles at an unmigrated database.

Example profile activation in PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE = "uat"
# Set SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME,
# SPRING_DATASOURCE_PASSWORD, APP_JWT_SECRET, and bootstrap credentials securely.
mvn spring-boot:run
```

## Local MySQL

The machine-specific `src/main/resources/application-local.yml` is intentionally ignored
by Git. Its connection settings use environment variables rather than storing credentials
in the file. Configure the required environment variables, then start the API with:

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
mvn spring-boot:run
```

The local profile uses `ddl-auto: update` for development and reads its database and signing
credentials from environment variables. To use the Docker Compose MySQL from the host, load
the repository `.env` before starting the API:

```sh
set -a
. ./.env
set +a
SPRING_PROFILES_ACTIVE=local mvn -f school-management-api/pom.xml spring-boot:run
```

The local profile connects to the published MySQL port (3307 by default). Do not start a second
API on port 8080 while the Compose API is running. UAT and production use their dedicated
profiles and externally managed secrets.

## Roles and tenant APIs

| Role | Scope |
| --- | --- |
| `SUPER_ADMIN` | No school. Can register schools and provision the first school admin only. |
| `ADMIN` | One active school. Can list and onboard only that school's teachers and students. |
| `TEACHER` | One school; existing academic and leave operations are school-filtered. |
| `STUDENT` | One school; existing academic operations are school-filtered. |

- `POST /api/v1/auth/login` accepts `{ "identifier": "<email or custom ID>", "password": "..." }`.
- `GET /api/v1/auth/me` returns the verified token identity.
- `POST /api/v1/super-admin/schools` creates a school, its initial ID sequences, profile,
  school menus, and primary admin in one transaction. It accepts multipart fields `school`,
  optional `logo`, and required `identityProof`.
- `GET /api/v1/super-admin/schools` lists registered schools.
- `GET /api/v1/super-admin/subscription-plans` lists the fixed Basic, Standard, Premium, and
  Custom catalogue.
- `GET /api/v1/super-admin/subscriptions` lists current school plan assignments.
- `PUT /api/v1/super-admin/schools/{schoolId}/subscription` assigns a plan and a manually
  supplied student quota used for pricing. Assignments start as `PENDING`.
- `PATCH /api/v1/super-admin/schools/{schoolId}/subscription/status` changes an assignment
  between `PENDING`, `ACTIVE`, and `CANCELLED`.
- `PUT /api/v1/super-admin/schools/{schoolId}/subscription/entitlements` sets the school's
  active student cap and plan-feature overrides.
- `POST /api/v1/super-admin/custom-plan-enquiries` records a Custom-plan consultation request;
  `GET /api/v1/super-admin/custom-plan-enquiries` lists requests and
  `PATCH /api/v1/super-admin/custom-plan-enquiries/{id}/status` tracks follow-up.
- `PUT /api/v1/super-admin/schools/{schoolId}/admin-password` lets the super-admin reset that
  school's primary admin password. The new password must be 8–72 characters.
- `POST /api/v1/admin/members` accepts multipart fields `member` and required `identityProof`
  to create a `TEACHER` or `STUDENT` record and login account.
- `GET /api/v1/admin/members` lists records belonging to the signed-in admin's school.
- `GET /api/v1/admin/members/{customId}/identity-proof` downloads a proof for a member in the
  signed-in admin's school.
- `/api/v1/admin/departments` supports admin-only list/create/update/delete operations for
  school-scoped departments. Assigned departments are selectable on teacher records.
- Admins configure visible menus per role in **Menu Management**; `/api/menus/my-access` returns
  the signed-in school account's configured navigation. Visibility settings do not grant
  permissions to roles that are not already allowed for a menu.

School provisioning accepts the school name/code/subdomain/city, optional PNG/JPEG school logo,
and primary admin name/email/password, phone, government ID type/number, and proof. Member
provisioning collects role-specific student or teacher profile fields, contact phone, government
ID details, and proof. Proofs must be PDF, JPEG, or PNG files up to 5 MB; they are signature-checked
and downloadable only by that member's school admin. The complete government ID number is never
stored; only its last four characters are retained. Logos are validated and saved with school creation; invalid
uploads prevent the school from being created. Subdomains are lowercase DNS labels (2-32 letters, numbers, or interior
hyphens); reserved platform names cannot be used. The school URL is shown in the school list and
creation confirmation.
The generated admin ID is returned as `adminCustomId`. The email is contact data; the generated
custom ID is the login identifier. Member provisioning uses a reactive role selector and returns
the generated custom ID after creation.

School codes are normalized to uppercase and uniquely constrained. The `school_id_sequences`
table has one row per school/role, a unique `(school_id, role)` constraint, and a pessimistically
locked counter. It starts at 0001 for admins, 1001 for teachers, and 2001 for students. The
resulting IDs are `<CODE>-ADM-0001`, `<CODE>-TCH-1001`, and `<CODE>-STD-2001`.
For existing databases, apply the matching
[`mysql-member-profile-upgrade.sql`](./src/main/resources/db/tenancy/mysql-member-profile-upgrade.sql)
or
[`postgresql-member-profile-upgrade.sql`](./src/main/resources/db/tenancy/postgresql-member-profile-upgrade.sql)
script before deploying with `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`.
Teachers may be assigned a department; the School Portal's read-only Departments directory groups
staff by that value. Apply the dialect-specific `*-teacher-department-upgrade.sql` migration
before deploying with `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`.

Dialect-specific core DDL is provided in
[`db/tenancy/mysql.sql`](./src/main/resources/db/tenancy/mysql.sql) and
[`db/tenancy/postgresql.sql`](./src/main/resources/db/tenancy/postgresql.sql). It defines
`schools`, `users`, and `school_id_sequences`, including tenant and role checks, unique IDs/codes,
foreign keys, and the school/role account index. These files are core-schema references, not a
complete baseline migration for every application table. A production migration must also create
the domain tables and their `school_id` foreign keys before setting
`SPRING_JPA_HIBERNATE_DDL_AUTO=validate`.

Every school-owned domain table, including dashboard records, also has a `school_id` foreign key
and Hibernate tenant filter. `SchoolScopedEntity` checks writes and protects direct identifier
loads where SQL filters alone are insufficient.

The new installation does not seed sample schools, admins, or dashboard data. Old application
tables/records are not assigned to a tenant or exposed; they are not automatically deleted. Back
up legacy data before separately removing it from a persistent database.

## Subscription plans

The super-admin workspace displays the four plans shown in the UI: Basic (₹50), Standard (₹100),
and Premium (₹150) per student/month, with a 100-student minimum; Custom pricing is quoted.
Plan assignments store a single current plan per school, the student quota (also the active
student cap when the subscription is active), a price snapshot, status, and audit timestamps.
Updating a plan returns it to `PENDING`; a
super-admin must explicitly mark it active after external agreement/payment confirmation.
Custom plan requests are stored with contact and institution details and can be tracked as
`NEW`, `CONTACTED`, or `CLOSED`.

The Super Admin can configure each school's maximum active student count and override the plan's
feature defaults. `PUT /api/v1/super-admin/schools/{schoolId}/subscription/entitlements` accepts
`studentCount` and a `featureCodes` array. The student limit blocks new active enrolments and
reactivations once reached; existing records are retained. The plan feature catalog includes
attendance, exams, fees, staff tools, timetable, homework, SMS, WhatsApp, reports, transport,
online courses, AI assessments, custom roles, integrations, data exports, multi-branch support,
and priority support. Core student management remains enabled; use its student limit to control
enrolment.

Entitlements apply only to `ACTIVE` subscriptions. Menu access and the corresponding implemented
API areas are checked server-side as well as in navigation. SMS, WhatsApp, homework, transport,
and other options marked as not available in the Super Admin editor are saved as future
entitlements, but do not add those modules or provider integrations to the application.
Unassigned, pending, and cancelled subscriptions retain the existing unrestricted behavior.

This is not payment processing. The application does not charge schools, renew subscriptions, or
reconcile payment-provider events. Integrate a payment provider and define renewal, cancellation,
and refund workflows before treating `ACTIVE` as proof of payment. Production deployments must
apply `db/tenancy/mysql-plan-entitlements-upgrade.sql` or
`db/tenancy/postgresql-plan-entitlements-upgrade.sql` through the managed schema migration
process before using `ddl-auto: validate`.

## Leave workflow

- Teachers sign in and submit leave requests from the Staff App.
- Admins review requests under **Leave Approvals** in the School Portal.
- Dates are inclusive calendar days. A teacher cannot submit overlapping requests while an
  earlier request is pending or approved. Rejections require an administrator note.
- Teachers can only read their own requests; only admins can review requests.

Leave endpoints: `GET /api/leaves/mine`, `POST /api/leaves`, `GET /api/leaves/admin`,
`POST /api/leaves/{id}/approve`, and `POST /api/leaves/{id}/reject`.

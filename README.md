# Docker development stack

The Docker Compose stack runs MySQL, the Spring Boot API, and the Angular UI.

## Start

1. Copy `.env.example` to `.env`.
2. Replace the database and bootstrap password placeholders with unique local values.
   Generate `APP_JWT_SECRET` with `openssl rand -base64 32`; keep it stable between restarts.
3. Build and start the services:

   ```sh
   docker compose up --build
   ```

Open the UI at [http://localhost:4200](http://localhost:4200). The frontend proxies `/api`
requests to the API container; the API is also available directly at
[http://localhost:8080](http://localhost:8080). MySQL is published on port 3306 by default.
Override the ports in `.env` if those ports are already in use.

The first startup creates the configured database and bootstrap super-admin, then Hibernate
updates the development schema. MySQL stores data in the `mysql_data` named volume. Changing
database initialization variables later does not change credentials in an already initialized
volume; take care to preserve existing data when changing database setup.

To populate the local development database with sample schools, admins, teachers, students, and
fee records, start the stack and run
`python3 school-management-api/scripts/seed_demo_data.py`. The script reads the bootstrap
credentials from the ignored `.env` file and uses the authenticated API. Riverdale Academy is
topped up to at least 100 students and 15 teachers, with teachers assigned across 15 sample
departments and fee records added for students who do not already have fees. Existing records are
not deleted; the script resets the Riverdale demo admin password and assigns the sample
departments to its first 15 teachers. Department records are created first and then assigned to
teachers. Hillcrest Public School is added only when its demo school code is absent.

School admins can create, edit, and delete departments from the Departments screen. Departments
with assigned teachers cannot be deleted; reassign those teachers first. The admin-only Menu
Management screen can show or hide each role's available navigation items. This affects navigation
visibility, not underlying permissions; privileged menus remain restricted to admins.

The local Riverdale demo sign-in is prefilled when opening the demo link from the website. Use
the role buttons on the sign-in form to select one of these sample accounts:

| Role | Username | Password |
| --- | --- | --- |
| Admin | `admin.riverdale@example.test` | `SkoolversaDemo2026!` |
| Teacher (Asha Menon) | `asha.menon@riverdale-demo.example.test` | `SkoolversaDemo2026!` |
| Student (Aanya Sharma) | `student001@riverdale-demo.example.test` | `SkoolversaDemo2026!` |

The seed script sets the admin password and creates the sample teacher/student accounts with the
demo password when it adds them. If a matching teacher/student record already existed before
seeding, its password is not reset; use the Members screen to review existing login accounts.
Hillcrest accounts use the configured bootstrap password. **These are public sample credentials.
Never use them with production data or expose the local demo database as a production service.**

Stop the services with `docker compose down`. This preserves the database volume. Do not use
`docker compose down -v` unless you intend to delete the database data.

All values in `.env` are local development settings, not production secrets. Do not commit `.env`;
production deployments should use managed secrets, schema migrations, and the `prod` Spring
profile.

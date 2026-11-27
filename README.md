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
credentials from the ignored `.env` file and uses the authenticated API.
It adds Riverdale Academy and Hillcrest Public School only when their demo school codes are
absent; it does not delete or overwrite existing records. Demo accounts use the configured
bootstrap super-admin password. Use this only for local development.

The sample school admins can sign in as `admin.riverdale@example.test` and
`admin.hillcrest@example.test`. Teacher and student accounts use their generated custom IDs,
which school admins can see on the Members screen. All sample accounts use the configured
bootstrap password.

Stop the services with `docker compose down`. This preserves the database volume. Do not use
`docker compose down -v` unless you intend to delete the database data.

All values in `.env` are local development settings, not production secrets. Do not commit `.env`;
production deployments should use managed secrets, schema migrations, and the `prod` Spring
profile.

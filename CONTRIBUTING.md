# Contributing to MediCare

Thank you for considering a contribution to MediCare Hospital Management.

## Development prerequisites

- Java 21 and Maven
- Node.js 20 or later and npm
- PostgreSQL 17 (or the PostgreSQL service provided by Docker Compose)
- Git

## Run the application locally

1. Create a PostgreSQL database named `medicare_hms`.
2. From the repository root, configure the backend environment in PowerShell:

   ```powershell
   $env:DB_URL="jdbc:postgresql://localhost:5432/medicare_hms"
   $env:DB_USERNAME="postgres"
   $env:DB_PASSWORD="your-local-postgres-password"
   $env:JWT_SECRET="replace-with-a-random-secret-at-least-32-characters-long"
   ```

   Keep real credentials in your local environment or an ignored `.env` file. Never commit secrets.

3. Start the backend:

   ```powershell
   cd backend
   mvn spring-boot:run
   ```

4. In a second terminal, start the frontend:

   ```powershell
   cd frontend
   npm ci
   npm run dev
   ```

   Open the Vite URL printed in the terminal (normally `http://localhost:5173`).

For the container-based setup, see the Docker Compose instructions in [README.md](README.md).

## Run checks before opening a pull request

Backend:

```powershell
cd backend
mvn test -B
```

Frontend:

```powershell
cd frontend
npm ci
npm test
npm run build
```

The GitHub Actions workflow runs these same backend and frontend checks for pull requests targeting `main`.

## Pull request checklist

- [ ] Keep the change focused and explain the user or maintenance problem it solves.
- [ ] Add or update tests when application behavior changes.
- [ ] Update documentation when setup steps, configuration, or API behavior changes.
- [ ] Do not include passwords, API keys, tokens, patient data, or other secrets.
- [ ] Confirm the relevant tests and production build pass locally.
- [ ] Include a concise summary and testing notes in the pull request description.

## Security and patient data

Use fictional data in examples and tests. Do not add real patient information, credentials, database dumps, or uploaded medical documents to commits or pull requests. Report security vulnerabilities privately to the repository maintainers rather than opening a public issue.

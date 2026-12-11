# TeachUsBackend — Beginner-Friendly Private GitHub Upload Guide

This guide walks you through safely uploading `TeachUsBackend` to a **private** GitHub repository named `TeachUsBackend` without exposing secrets, build artifacts, or local database files.

---

## Step 1: Verify Git Status and Excluded Files

Open PowerShell in `C:\Users\shahh\AndroidStudioProjects\TeachUsBackend`:

```powershell
cd C:\Users\shahh\AndroidStudioProjects\TeachUsBackend
git status
```

Confirm that **none** of the following appear in `git status`:
- `target/` (compiled classes and JARs)
- `.env` or `.env.local` (local environment secrets)
- `application-local*.yml` or `application-local*.properties`
- `storage/` (generated local PDFs/uploads)
- `backend-error.txt` or `*.log`
- `.idea/`, `*.iml`, `.vscode/`
- Keystores/private keys (`*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`)

All of these are already excluded in `.gitignore`.

---

## Step 2: Double-Check for Any Secret Values

Before committing, verify that configuration files committed to Git only contain environment variable placeholders:
- `src/main/resources/application.yml`
- `src/main/resources/application-dev.yml`
- `src/main/resources/application-prod.yml`
- `src/main/resources/application-example.yml`
- `.env.example`

Note: `src/test/resources/application-test.yml` uses an H2 in-memory test-only secret (`teachus-test`) for unit/integration tests and is never used in production.

---

## Step 3: Create the Private GitHub Repository

1. Sign in to [GitHub](https://github.com).
2. Click the **+** icon (top-right) -> **New repository**.
3. Set **Repository name** to: `TeachUsBackend`
4. Select **Private** (important: do not make it Public).
5. Leave **Add a README file**, **Add .gitignore**, and **Choose a license** unchecked (the project already has these files).
6. Click **Create repository**.
7. Copy the repository HTTPS URL shown on GitHub (for example: `https://github.com/<your-username>/TeachUsBackend.git`).

---

## Step 4: Stage, Commit, and Push to GitHub

Run these commands one by one in PowerShell inside `C:\Users\shahh\AndroidStudioProjects\TeachUsBackend`:

```powershell
# 1. Stage all non-ignored project files
git add .

# 2. Review staged files one last time before committing
git status

# 3. Create your initial commit
git commit -m "Prepare TeachUsBackend for private GitHub and Railway deployment"

# 4. Ensure the branch is named main
git branch -M main

# 5. Connect your local repository to your private GitHub repo
git remote add origin https://github.com/<your-username>/TeachUsBackend.git

# 6. Push to GitHub
git push -u origin main
```

If Git prompts you to sign in, complete the GitHub browser login or enter your GitHub Personal Access Token (PAT).

---

## Step 5: Verify on GitHub

Refresh your private `TeachUsBackend` repository page on GitHub and confirm:
- `src/`, `pom.xml`, `Dockerfile`, `.dockerignore`, `.gitignore`, `.env.example`, and documentation files are visible.
- `target/`, `.env`, `storage/`, and `backend-error.txt` are **not** present.

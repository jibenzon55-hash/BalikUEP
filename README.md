# BalikUEP

A lost and found website for the University of Eastern Philippines. Students and staff post items they lost or found, and items go back to their owners through verified claims.

WS101 Web Systems and Technologies project.

## Technology

- **Backend:** Spring Boot 3.5, Java 21, Spring Security with JWT, Spring Data JPA
- **Frontend:** React, Tailwind CSS, Vite
- **Database:** MySQL for development, TiDB Cloud for the online demo
- **Photos:** Cloudinary
- **Hosting:** Docker on Render

## Progress

- [x] Accounts: register, log in, log out, USER and ADMIN roles
- [x] Item posts with photos, and My Posts
- [x] Search and filters
- [x] Claims and verification, and My Claims
- [ ] AI matching
- [ ] Administration

## Run it on your computer

You need Java 21, Node 20.19 or newer, and Docker.

1. Copy `.env.example` to `.env`, then fill in `JWT_SECRET` and `ADMIN_PASSWORD`. To upload photos, also fill in `CLOUDINARY_URL` from a free account at https://cloudinary.com.
2. Start the database from the project folder:

   ```
   docker compose up -d
   ```

3. Start the backend. The tables are created automatically.

   ```
   cd backend
   sh mvnw spring-boot:run
   ```

4. In a second terminal, start the frontend:

   ```
   cd frontend
   npm install
   npm run dev
   ```

5. Open http://localhost:5173.

Run the backend tests with `sh mvnw test` inside `backend`. They use a temporary in-memory database.

## Put it online

### 1. Database (TiDB Cloud)

1. Sign up at https://tidbcloud.com and create a **Starter** instance in the **Singapore** region.
2. Open the instance, select **Connect**, and generate a password. Keep this page open for the host, username, and password.

### 2. Website (Render)

1. Push this project to GitHub.
2. Sign up at https://render.com with GitHub, then select **New > Blueprint** and choose this repository. Render reads `render.yaml`.
3. Fill in the values it asks for:

   | Name | Value |
   |---|---|
   | `DB_URL` | `jdbc:mysql://HOST:4000/balikuep?sslMode=VERIFY_IDENTITY&createDatabaseIfNotExist=true`, with your TiDB host in place of `HOST` |
   | `DB_USERNAME` | The full TiDB username, including the part before `.root` |
   | `DB_PASSWORD` | The TiDB password |
   | `ADMIN_EMAIL` | The administrator's login email |
   | `ADMIN_PASSWORD` | A strong password for the administrator |
   | `CLOUDINARY_URL` | `cloudinary://API_KEY:API_SECRET@CLOUD_NAME`, from your Cloudinary account |

4. Wait for the build, then open the `onrender.com` address.

Every push to the main branch deploys again. A free Render service sleeps after 15 idle minutes, so open the site a few minutes before a demo.

The administrator is created only on the first start. Changing `ADMIN_PASSWORD` later does not change an existing account.

## Project structure

```
backend/src/main/java/com/balikuep/
  auth/       register, log in, and tokens
  user/       the users table
  category/   the categories table and its API
  item/       lost and found posts, and search
  claim/      claims on found items, from the answer to the handover
  photo/      photo checks and Cloudinary
  common/     error messages and the health check
  config/     security, tokens, startup data, serving the frontend
backend/src/main/resources/schema.sql   all database tables
frontend/src/
  pages/      one file per screen
  components/ shared parts of the interface
  lib/        API calls, sign-in state, and forms
Dockerfile    builds the frontend and backend into one app
render.yaml   settings for Render
```

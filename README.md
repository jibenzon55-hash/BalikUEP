# BalikUEP

A lost and found website for the University of Eastern Philippines. Students and staff post items they lost or found, and items go back to their owners through verified claims.

WS101 Web Systems and Technologies project.

## Try it

**Live demo:** https://balikuep.onrender.com

The free server sleeps when nobody is using it, so the first visit can take about a minute. After that, pages open normally.

You can search without an account. For the other steps, use the demo logins, which are sent separately, or register two accounts of your own. All posts, names, and contact details in the demo are made up.

1. **As a visitor:** Search for `calculator`, or filter the posts by type, category, place, or date.
2. **As the owner:** Open **My posts**. The lost calculator has a possible match, with a score and a reason from AI. Open the match, select **This is mine**, and answer the question. The right answer is "a small star". Your claim then appears in **My claims**.
3. **As the finder:** Open **My posts** and choose a post with a claim to review. The black drawstring bag has one waiting, and it really holds a white shirt and a blue face towel. Approve the claim to see the claimant's contact details, then select **Mark as returned**.
4. **As the administrator:** Open **Admin** to see the counts, all posts and claims, and the categories. Set **Visibility** to **Hidden** to find a hidden post, then restore it or hide another one.

To use two accounts at once, open the second one in a private window.

## Technology

- **Backend:** Spring Boot 3.5, Java 21, Spring Security with JWT, Spring Data JPA
- **Frontend:** React, Tailwind CSS, Vite
- **Database:** MySQL for development, TiDB Cloud for the online demo
- **Photos:** Cloudinary
- **AI matching:** Gemini through Spring AI 1.1
- **Hosting:** Docker on Render

## Progress

- [x] Accounts: register, log in, log out, USER and ADMIN roles
- [x] Item posts with photos, and My Posts
- [x] Search and filters
- [x] Claims and verification, and My Claims
- [x] AI matching
- [x] Administration: dashboard, hiding posts, all claims, and categories

## Run it on your computer

You need Java 21, Node 20.19 or newer, and Docker.

1. Copy `.env.example` to `.env`, then fill in `JWT_SECRET` and `ADMIN_PASSWORD`. To upload photos, also fill in `CLOUDINARY_URL` from a free account at https://cloudinary.com. For AI matching, fill in `GEMINI_API_KEY` from https://aistudio.google.com/apikey.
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

## How AI matching works

1. After a post is created or its text changes, the backend picks up to 10 open posts of the opposite type in the same category. A found date can't be earlier than the lost date, and a person's own posts are skipped.
2. In the background, it sends their titles, descriptions, places, and dates to Gemini in one request. Names, contact details, and verification questions are never sent.
3. Gemini returns a score from 0 to 100 and a short reason for each post. The backend checks the reply, then saves the matches that score 60 or higher.
4. The owners of both posts see the match. If Gemini doesn't answer, they see posts of the same category instead.

A match is only a suggestion. It never approves a claim. To use another Gemini model, set `GEMINI_MODEL`.

## Administration

Log in with `ADMIN_EMAIL` and `ADMIN_PASSWORD`, then select **Admin** at the top.

- The dashboard counts the open posts, pending claims, and returned items. Select a number to see the list behind it.
- **Posts** lists every post. A hidden post leaves the search, and only its owner and administrators can open it. It can be restored at any time.
- **Claims** lists every claim. To approve or reject one, open its item.
- **Categories** can be added, renamed, and deleted. A category that a post uses can't be deleted.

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
   | `GEMINI_API_KEY` | The API key from Google AI Studio |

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
  admin/      the API for administrators: counts, posts, claims, and categories
  match/      AI matching: choosing posts, asking Gemini, and saving the results
  photo/      photo checks and Cloudinary
  common/     error messages and the health check
  config/     security, tokens, startup data, serving the frontend
backend/src/main/resources/schema.sql   all database tables
frontend/src/
  pages/      one file per screen, and the admin screens in admin/
  components/ shared parts of the interface
  lib/        API calls, sign-in state, and forms
Dockerfile    builds the frontend and backend into one app
render.yaml   settings for Render
```

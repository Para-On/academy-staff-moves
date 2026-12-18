# Staff Moves

ParaOn Academy · SM · Employee records and team transfers

A three-week software engineering lab for programming students. The exercises run locally with synthetic data. Work through one application, in order, without AI assistance.

[15-day lab guide](docs/LABS.md) · [Product requirements](docs/SPEC.md) · [Contributing](CONTRIBUTING.md)

## Start here

Use JDK 17, Node 22.13+ with npm, Git and Docker Compose v2. Run from the repository root.

~~~sh
docker compose up -d --wait db
cd backend
./mvnw spring-boot:run
~~~

In a second terminal from the root run

~~~sh
cd frontend
npm ci
npm run dev
~~~

On Windows use `mvnw.cmd` in place of `./mvnw`. Open http://127.0.0.1:5212. Pick Acacia and trace the example from the Network panel through `Example.java` to MySQL. Switch to Bamboo and confirm the company changes. The API listens at 127.0.0.1:8112 and MySQL at 127.0.0.1:34062.

## What to build

Check active status, different team and open intake. Count open assignments by team. Enforce unique team code and a Boolean intake flag. Reject the current team as a target. Recheck source and target intake on approval. Invoke the supplied close-and-open history writer.

**Check your result** • On the transfer date only the new team is current. The day before, only the old team was current.

This is a starter. The fixture schema and local identity picker help you explore a running system. The directory and workflow tasks are deliberately incomplete. An HTTP 501 with an exercise ID marks a task. Keep your new DDL in the scratch database until the migration exercise. Do not edit applied migrations.

## Local data

The account picker simulates sessions. It is not real authentication. This is a local-only classroom app. Never expose it to a network or load customer data. Credentials in Compose work only on the disposable database. The application migrates three separate catalogs on startup. Scratch is for your SQL drills.

~~~sh
docker compose exec db mysql -u learner -p scratch
~~~

Use the local demo password in compose.yaml. To stop while retaining data, use `docker compose stop`. For a full reset, stop the API, back up any scratch work, then run `docker compose down -v` from this repo only. This destroys this lab's database including scratch. Start again with the commands above.

## Verify your setup

From backend, run `./mvnw test` for unit tests or `LAB_MYSQL=1 ./mvnw test` for integration tests with Compose running. On PowerShell set `$env:LAB_MYSQL="1"` first. One disabled T04 test is deliberately left for you to implement.

From frontend, run `npm run lint`, `npm run test:run` and `npm run build`. With the API running, use `npx playwright install chromium` once and `npm run test:e2e`. The browser test starts Vite automatically and switches companies twice. For installed Chrome use `PW_CHANNEL=chrome npm run test:e2e`.

The starter provides the session switcher and the Example tab. See `frontend/src/exercises.jsx` for the three page entry points and `backend/src/main/java/academy/Rules.java` for your first predicate. The reference tables keep the lab runnable. Create your own practice table with a new name for T07, then map it in your directory slice. Instructor assessments are separate from this public repository.

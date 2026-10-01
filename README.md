# Questify — Spring Boot Edition

This is a full port of the original Django (`quizProject`/`quizApp`) backend to
**Spring Boot 3 (Java 17) + Thymeleaf**, with a new **AI-powered quiz
generator** bolted on. The visual design — every CSS file, every JS file, the
background image, the neon-pink theme, the page layouts — is copied over
unchanged. Only the server-side templating engine changed (Django templates →
Thymeleaf), because Spring Boot doesn't render Django template syntax.

## What mapped where

| Django | Spring Boot |
|---|---|
| `quizApp/models.py` (Quiz, Question, Result, StudentAnswer) + `django.contrib.auth.User` | JPA entities in `model/` (`Quiz`, `Question`, `Result`, `StudentAnswer`, `AppUser`) |
| Django ORM / `manage.py migrate` | Spring Data JPA repositories in `repository/` + Hibernate auto-DDL |
| `django.contrib.auth` (sessions, login/logout, `@login_required`) | Spring Security (`config/SecurityConfig.java`), session-based form login |
| `views.py` | `controller/` (one controller per Django view function, same URLs) |
| Django templates (`{% extends %}`, `{% block %}`, `{% url %}`) | Thymeleaf templates in `templates/` using `thymeleaf-layout-dialect` for the same extends/block behavior |
| `{% static %}` / `STATIC_URL` | Same `/static/...` URLs — `spring.mvc.static-path-pattern=/static/**` |
| `settings.py` | `application.properties` |
| `requirements.txt` | `pom.xml` |
| Procfile (`gunicorn`) | Procfile (`java -jar`) |

Every original route works exactly the same: `/`, `/login`, `/register`,
`/student-dashboard`, `/quiz-page/{id}`, `/result`, `/leaderboard`,
`/my-results`, `/logout`.

Note: the original Django app had **no in-app way to create a quiz** — quizzes
and questions could only be added via the Django admin panel. That admin panel
doesn't exist in this port. Instead, quiz creation is now done through the new
AI generator described below, which is a strict improvement (no admin login
needed, and questions get written for you).

## New: AI-generated quizzes

A new **"Create Quiz (AI)"** card was added to the student dashboard (same
`card-student` style as the existing cards, nothing about the layout redesigned).
It opens `/create-quiz`, where you can:

- **Type a topic name** (e.g. "Photosynthesis", "React Hooks") and get N
  multiple-choice questions on that topic, or
- **Upload a PDF** and get N questions generated from the actual text in that
  document (via Apache PDFBox text extraction).

Either way, this calls OpenAI's Chat Completions API (`AiMcqService`), forces
a strict JSON response shape, validates it, and saves it as a normal `Quiz` +
`Question` rows — so the generated quiz is immediately joinable with a 6-character
code, exactly like any other quiz, through the existing "Join Quiz" flow.

## Running it locally

1. Install Java 17+ and Maven.
2. Set your OpenAI key (only needed for the AI quiz generator — everything
   else works without it):
   ```bash
   export OPENAI_API_KEY=sk-...
   ```
3. Run it:
   ```bash
   mvn spring-boot:run
   ```
4. Visit `http://localhost:8080`.

By default it uses a local H2 file database (`./data/questify.mv.db`) — zero
setup, same role as the Django app's default SQLite file. To use Postgres
instead, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`SPRING_DATASOURCE_PASSWORD`, and `SPRING_DATASOURCE_DRIVER=org.postgresql.Driver`
(see `.env.example`).

## Building a deployable jar

```bash
mvn clean package
java -jar target/questify.jar
```

The included `Procfile` (`web: java -jar target/questify.jar`) works the same
way the original Django `Procfile` did on Heroku-style platforms.

## Project layout

```
src/main/java/com/questify/
  config/       OpenAI properties, Spring Security config
  model/        JPA entities (Quiz, Question, Result, StudentAnswer, AppUser)
  repository/   Spring Data repositories
  security/     UserDetailsService + "current user" helper
  service/      QuizService (code generation), AiMcqService (OpenAI calls),
                PdfTextExtractionService (PDFBox)
  controller/   One controller per page/flow
  dto/          Request/response shapes for the AI generation flow
src/main/resources/
  templates/    Thymeleaf templates (1:1 with the old Django templates,
                plus create_quiz.html / quiz_created.html for the new feature)
  static/       Exact same css/js/images copied from the Django app
  application.properties
```

## Things worth doing before real production use

- Swap `spring.jpa.hibernate.ddl-auto=update` for a proper migration tool
  (Flyway/Liquibase) — `update` is convenient for dev but not ideal for prod,
  the same way Django's own `migrate` was the "real" tool there.
- Rate-limit `/create-quiz` if you expose it publicly, since each submission
  is a billed OpenAI call.
- The original Django admin let you hand-edit/curate a quiz. Consider adding
  a lightweight "review generated questions before saving" step if you want
  a human in the loop before a quiz goes live.

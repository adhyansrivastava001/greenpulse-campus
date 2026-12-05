# GREENPULSE CAMPUS

GREENPULSE CAMPUS is a Java 17 sustainability habit tracker for students. Students create an account, log real actions such as cycling, refilling a bottle, sorting waste, composting, or dropping off e-waste, and see their points, estimated CO₂ impact, streak, activity history, and campus ranking. Profiles and activities are stored in a local H2 database and survive browser refreshes and backend restarts.

Impact values are illustrative estimates from the local action catalog, not measured emissions or a formal carbon accounting. No external API or hosted service is used.

## Requirements

- Java 17 JDK
- Maven Wrapper (included; global Maven is not required)
- Python 3 for the local static frontend server

## Run on Windows

Open PowerShell in the project root. Set `JAVA_HOME` to your Java 17 installation, then start the backend:

```powershell
$env:JAVA_HOME = 'C:\Path\To\Your\Java17'
$env:Path = $env:JAVA_HOME + '\bin;' + $env:Path
Set-Location .\Backend
.\mvnw.cmd spring-boot:run
```

In a second PowerShell terminal opened in the project root, start the frontend:

```powershell
Set-Location .\Frontend
python -m http.server 5500
```

If the Python launcher is needed, use `py -m http.server 5500`. Open **http://localhost:5500** and leave both terminals running. The backend API is at **http://localhost:8080**.

The backend runs as Java 17, uses the Maven 3.9.9 wrapper, and creates `Backend\data\greenpulse-campus.mv.db` for its persistent H2 database on first launch. Do not remove the `data` files if you want to keep profiles and activity history. The demo profile is created only once and keeps its history across restarts.

## Demo account

- **Email:** `demo@greenpulse.edu`
- **Password:** `GreenPulse17!`

The demo profile starts with three example campus actions. You can also create a fresh account with the **Create account** tab. Passwords are stored as BCrypt hashes, never as plain text.

## Main API

- `POST /api/auth/register` and `POST /api/auth/login` — create an account or start a cookie-backed session.
- `GET /api/auth/me` and `POST /api/auth/logout` — restore or end the session.
- `GET /api/actions` — get the sustainability action catalog.
- `GET /api/dashboard` and `GET /api/activities` — get personal impact totals and activity.
- `POST /api/activities` — validate and save a dated action and its calculated points/estimated impact.
- `GET /api/leaderboard` — get campus rankings with the signed-in student’s current rank.
- `GET /api/profile` and `PUT /api/profile` — view or update the display name.

The frontend sends cookies with API requests. The backend only allows credentialed CORS from local `localhost` and `127.0.0.1` development origins.

## Java OOP, for a class presentation

- **Encapsulation:** `UserAccount` owns its private identity and password-hash fields. It exposes account details without exposing a password, and changes a name through `updateName`. `ImpactEntry` keeps its saved action and impact fields private and immutable after creation.
- **Abstraction and polymorphism:** `CampusAction` defines the action details and calculation contract. The catalog supplies `ActionDefinition` records through that interface; `ImpactService` calculates points and estimated CO₂ by calling `pointsFor` and `impactFor` on `CampusAction` instead of embedding action-specific rules in the controller.
- **Composition:** each `ImpactEntry` belongs to a `UserAccount`, and the account’s activity history is stored as persisted entries rather than in a browser-only list.
- **Separation of responsibilities:** repositories persist records; `AuthService` handles account validation, BCrypt, and sessions; `ImpactService` applies action rules and calculates dashboards/rankings; REST controllers translate HTTP requests into service calls.
- **Persistence:** `UserAccountRepository` and `ImpactEntryRepository` use Spring Data JPA with a local file-backed H2 database. The action catalog is code-defined so the scoring and estimate rules are easy to inspect and explain.

## Files to start with

- `Frontend/index.html`, `Frontend/styles.css`, and `Frontend/app.js` — responsive sign-in/register flow, dashboard, real action form, activity history, leaderboard, profile, and cookie-backed API calls.
- `Backend/src/main/java/com/greenpulse/account/UserAccount.java` — persisted student profile.
- `Backend/src/main/java/com/greenpulse/account/AuthService.java` — registration, BCrypt login, and session handling.
- `Backend/src/main/java/com/greenpulse/action/CampusAction.java` and `ActionCatalog.java` — action contract, point/impact calculations, and catalog.
- `Backend/src/main/java/com/greenpulse/impact/ImpactEntry.java` and `ImpactService.java` — persisted actions, totals, streak, and campus ranks.
- `Backend/src/main/java/com/greenpulse/impact/ImpactController.java` — dashboard, history, action logging, and leaderboard API.

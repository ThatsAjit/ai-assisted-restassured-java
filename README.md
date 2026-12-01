# Hotel Reservation API Automation (REST Assured + Java, Cucumber BDD)

REST Assured / Cucumber-JVM / TestNG framework (Java 17, Maven) for the public
[Restful Booker](https://restful-booker.herokuapp.com/apidoc) hotel booking API. Covers the health
endpoint, token authentication and the full booking lifecycle: create, read, list, filter, full and
partial update, delete, plus the 403 and 404 paths.

The login (admin / password123) is the API's published demo account and lives in
`src/test/resources/config.properties` (`demo.username`, `demo.password`, overridable by
`-Ddemo.username=` or the env vars `DEMO_USERNAME` / `DEMO_PASSWORD`). It is not a secret.

Scenarios are written in Gherkin under `src/test/resources/features`. Step definitions call service
classes (one per API resource, the API equivalent of page objects) and share a per-scenario
`ScenarioContext` through PicoContainer. Every scenario's HTTP transcript is attached to the
Cucumber report, and bookings a scenario created are deleted afterwards.

Matching UI frameworks for the same site: `reservation-selenium-java` and `reservation-playwright-dotnet`.

Notes:

- The demo API is shared. Scenarios create their own booking with a run-unique last name and never rely on existing data.
- Restful Booker answers `418 I'm a teapot` when the `Accept` header lists several media types, which is REST Assured's default; the client sends a single `application/json`.
- The API's own quirks are asserted as they are: DELETE returns 201, a body missing required fields returns 500, and wrong credentials return 200 with a `reason`.

## Features and scenarios (14)

| Feature (tag) | Scenario |
|---|---|
| health (`@health`) | The health endpoint reports the service is up |
| auth (`@auth`) | Valid credentials return a token |
| auth | Wrong credentials are rejected with a reason |
| booking (`@booking`) | Creating a booking returns an id and echoes the booking |
| booking | A created booking can be fetched by id |
| booking | Fetching an unknown booking returns 404 |
| booking | The booking list includes a newly created booking |
| booking | Bookings can be filtered by last name |
| booking | Creating a booking without the required fields fails |
| changes (`@changes`) | A full update with a token replaces the booking |
| changes | A partial update changes only the given fields |
| changes | An update without a token is forbidden |
| changes | Deleting a booking with a token removes it |
| changes | Deleting a booking without a token is forbidden |

Responses are also validated against JSON schemas in `src/test/resources/schemas`.

## Running

Requirements: JDK 17 or newer and Maven 3.9.

```powershell
mvn test
```

Run one feature by tag:

```powershell
mvn test "-Dcucumber.filter.tags=@changes"
```

| Setting | Property / env var | Default |
|---|---|---|
| Base URL | `-Dbase.url` / `BASE_URL` | `https://restful-booker.herokuapp.com` |
| Demo account | `-Ddemo.username`, `-Ddemo.password` / `DEMO_USERNAME`, `DEMO_PASSWORD` | the published admin login |
| Timeout | `-Dtimeout.seconds` / `TIMEOUT_SECONDS` | `30` |

Reports: `target/cucumber-reports/cucumber.html` (with the HTTP transcript per scenario) and
`cucumber.json`; TestNG output under `target/surefire-reports`.

## Continuous integration

`.github/workflows/api-tests.yml` runs the suite on every push and pull request to `main` and uploads the reports.

## Layout

```
pom.xml
src/main/java/com/hotel/api/
  config/ConfigReader.java        config.properties + system property / env overrides
  client/ApiClient.java           base request specification (base URL, JSON, timeouts, log filter)
  client/TrafficLogFilter.java    records requests and responses for the report
  services/AuthService.java       POST /auth
  services/BookingService.java    /booking and /ping
src/test/java/com/hotel/api/bdd/
  hooks/Hooks.java                cleanup of created bookings, transcript attachment
  steps/                          CommonSteps, AuthSteps, BookingSteps
  support/ScenarioContext.java    per-scenario state (services, last response, token, booking id)
  runners/TestRunner.java         Cucumber + TestNG runner
src/test/resources/
  features/                       health, auth, booking, booking-changes
  schemas/                        booking, created-booking, booking-list
  config.properties
```

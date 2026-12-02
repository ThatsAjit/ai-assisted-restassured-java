# AI-Assisted API Automation Framework (REST Assured + Java, Cucumber BDD, Claude)

[![API tests](https://github.com/ThatsAjit/ai-assisted-restassured-java/actions/workflows/api-tests.yml/badge.svg)](https://github.com/ThatsAjit/ai-assisted-restassured-java/actions/workflows/api-tests.yml)

The [reservation-restassured-java](https://github.com/ThatsAjit/reservation-restassured-java) framework
(REST Assured 5, Cucumber-JVM 7, TestNG, service classes, JSON schema validation, Restful Booker API)
extended with an AI layer built on the Anthropic Java SDK. The existing services, steps and features
are unchanged; the AI layer sits underneath them.

| Capability | What it does | Offline fallback (no API key) |
|---|---|---|
| **Self-healing response fields** | When an expected JSON path no longer resolves (the API renamed or moved a field), the framework sends the value's *intent* ("the booking id", "guest first name"), the broken path and the actual response body to Claude, gets the current path back as JSON, verifies it against the response, caches it for the run and writes it to `target/ai/field-heals.json` for review. Every heal is attached to the scenario in the Cucumber report. | The intent and the broken path's leaf are matched against every key in the response by normalised name (case, spaces, underscores and dashes ignored), most specific variant first. |
| **Failure triage** | On a failed scenario the error and the scenario's HTTP transcript (every request and response) go to Claude, which attaches a short Markdown diagnosis (summary, likely cause, evidence, suggested fix, API defect vs contract change vs test vs data vs environment). | A structured summary of the same facts. |
| **Scenario drafting** | `ScenarioDrafter` turns a plain-English requirement into a `.feature` file that uses **only the step definitions that already exist** (it scans the step classes). Drafts land in `features/drafts/` tagged `@draft`. | Not available: the drafter reports that it needs a key. |

Every scenario's report also carries one line of Claude usage (calls, input/output tokens), or a note
that the run was offline.

## Scenarios (17)

The 14 scenarios of the base framework (health, auth, booking, booking changes) plus:

| Feature (tag) | Scenario |
|---|---|
| ai-assisted (`@ai`) | A booking id read through a legacy path is healed from the intent |
| ai-assisted | Two legacy guest-name paths are healed and the values still match what was sent |
| ai-assisted | A healed path is cached and reused instead of being healed again |

The `@ai` scenarios create a real booking, then read it back through paths from an older contract
(`id`, `booking.firstName`, `booking.dates.checkIn`, `booking.price`) and assert on the heal log: what
was healed, by whom (Claude when online, heuristic when offline), and that a healed path is served
from the cache afterwards. Offline, the four heal to `bookingid`, `booking.firstname`,
`booking.bookingdates.checkin` and `booking.totalprice`.

## Running

Requirements: JDK 17+, Maven 3.9.

```powershell
mvn test
```

With Claude (set the key in the environment, never in a file):

```powershell
$env:ANTHROPIC_API_KEY = "<your key>"; mvn test "-Dcucumber.filter.tags=@ai"
```

Draft a scenario from a requirement (needs the key):

```powershell
mvn -q compile exec:java "-Dai.requirement=A guest creates a booking, updates the price and deletes it"
```

| Setting | Property / env var | Default |
|---|---|---|
| AI on/off | `-Dai.enabled` / `AI_ENABLED` | `true` (still offline without `ANTHROPIC_API_KEY`) |
| Model | `-Dai.model` / `AI_MODEL` | `claude-opus-5-5` |
| Effort | `-Dai.effort` / `AI_EFFORT` | `low` |
| Body size sent | `-Dai.body.max.chars` | `12000` |
| Base URL / timeout / demo credentials | as in the base framework | restful-booker.herokuapp.com |

Reports: `target/cucumber-reports/cucumber.html` (HTTP transcript, self-healing log, failure triage and
AI usage per scenario) and `target/ai/field-heals.json` (every healed path of the run, to fix in the steps).

## Continuous integration

`.github/workflows/api-tests.yml` runs the suite on every push. It passes the `ANTHROPIC_API_KEY`
repository secret to the run when one is configured and runs offline otherwise, so the build is green
either way; `target/ai` is uploaded with the reports.

## Design notes

- `AiAssistant` is the only class that talks to the API. Any API error returns empty and the caller
  falls back, so the suite never fails *because of* the AI.
- `SelfHealingFields.read(response, path, intent)` is the entry point; the original path is always
  tried first, and a cached replacement is dropped if the original resolves again.
- A healed path is a contract-drift signal, not a fix: review `field-heals.json`, then update the
  steps and the JSON schemas.
- Only the response body, the intent, the error and the HTTP transcript are sent to the model.

## Layout

```
src/main/java/com/hotel/api/
  ai/AiAssistant.java            Anthropic SDK wrapper, online/offline switch, usage summary
  ai/SelfHealingFields.java      heal with Claude or heuristics, run cache, field-heals.json, heal events
  ai/FailureTriage.java          Markdown diagnosis of a failed scenario from the HTTP transcript
  ai/ScenarioDrafter.java        requirement -> .feature using existing steps (mvn exec:java)
  client/, config/, services/    base framework (ConfigReader gains getInt/getBoolean)
src/test/java/com/hotel/api/bdd/
  hooks/Hooks.java               transcript, heal log, triage on failure, AI usage line, cleanup
  steps/AiSteps.java             legacy-path steps for the @ai feature
  steps/, support/, runners/     base framework
src/test/resources/features/    health, auth, booking, booking-changes, ai-assisted; drafts/ for generated features
```

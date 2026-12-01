# Parking Availability Tracker

Práctica 2 – WebSockets + REST API (Arquitecturas para Aplicaciones en Red, URV 2026-2027).

## Authors

| Name | Email |
|---|---|
| Marceli Kitlowski | `marceli.kitlowski@estudiants.urv.cat` |

## Architecture overview

Two independent Java web applications, each deployed on its own Apache Tomcat 10.1 instance (they can run on different machines):

```text
              Postman (administrator)
                   │  GET / POST / DELETE + Bearer token
                   ▼
┌─────────────────────────────────────┐
│ parking-rest        (Tomcat :8080)  │  owns the parking data
│ • parking catalogue (REST, JSON)    │
│ • availability changes every 5 s    │
│ • checks the application token      │
└─────────────────────────────────────┘
                   ▲
                   │  every N s: GET /api/parkings + Bearer token
                   │  (one request per interval, whatever the number of users)
┌─────────────────────────────────────┐
│ parking-ws          (Tomcat :8081)  │  serves the users
│ • the only client that knows token  │
│ • last copy of the catalogue        │
│ • tracking panels shared per zone   │
│ • pushes every change to browsers   │
└─────────────────────────────────────┘
                   ▲  WebSocket (JSON messages, push)
         ┌─────────┼─────────┐
     browser    browser    browser
     (NORTH)    (NORTH)    (SOUTH)
```

| | `parking-rest` | `parking-ws` |
|---|---|---|
| Role | source of truth for parkings | application for the users |
| Talks to | Postman and `parking-ws` (HTTP) | `parking-rest` (HTTP) and browsers (WebSocket) |
| Stores | zones and parkings | tracking panels (parking IDs per zone) and the last catalogue |
| Technology | Jersey 3.1 (JAX-RS), JSON-B | Jakarta WebSocket, JSON-P, `java.net.http.HttpClient` |

The browser never talks to the REST service, so the token never reaches it and no CORS is needed. Both applications have the layered organisation from class (see [Design decisions](#design-decisions)).

## Repository contents

| Path | Contents |
|---|---|
| `parking-rest/` | REST service: Maven project, sources, unit tests, `target/parking-rest.war` after the build |
| `parking-ws/` | WebSocket application: Maven project, sources, unit tests, web interface, `target/parking-ws.war` after the build |
| `postman/parking-rest.postman_collection.json` | requests and tests for every REST operation |
| `README.md` | this file: authors, deployment, configuration, design decisions |

## Requirements

- Java 17 (JDK, `JAVA_HOME` set)
- Apache Tomcat 10.1.x, **one instance per application**
- Maven 3.9 (only to rebuild; the WAR files are included in the submission)
- Postman (to create and delete parkings)

## Build

```bash
cd parking-rest && mvn clean package     # -> parking-rest/target/parking-rest.war (13 unit tests)
cd parking-ws   && mvn clean package     # -> parking-ws/target/parking-ws.war     (10 unit tests)
```

## Deployment

### Two Tomcat instances

Unzip Tomcat 10.1 twice (e.g. `tomcat-rest` and `tomcat-ws`). Each instance needs its own ports in `conf/server.xml`:

| Instance | HTTP `<Connector port>` | `<Server port>` (shutdown) | Deploy |
|---|---|---|---|
| `tomcat-rest` | 8080 (default) | 8005 (default) | copy `parking-rest.war` to `webapps/` |
| `tomcat-ws` | **8081** | **8006** | copy `parking-ws.war` to `webapps/` |

Start each instance with `bin\startup.bat` (Windows) or `bin/startup.sh`. When the deployment has finished, `logs/catalina.<date>.log` shows `Availability simulation started` (REST) or `Catalogue polling started` (WebSocket).

### Everything on one machine

No configuration is needed: the defaults packed in the WARs point to `localhost` and share the same token.

- Web interface: `http://localhost:8081/parking-ws/`
- REST API (Postman): `http://localhost:8080/parking-rest/api`

### Several machines

Example: the REST service runs on machine **A** (`192.168.1.20`), the WebSocket application on machine **B** (`192.168.1.30`). Find each IP with `ipconfig` (Windows) or `ip addr` (Linux).

1. **Machine A** (optional, to use a token other than the default): create `tomcat-rest/conf/parking-rest.properties`:
   ```properties
   api.token=our-lab-token
   ```
2. **Machine B**: create `tomcat-ws/conf/parking-ws.properties` with the address of machine A and the same token:
   ```properties
   rest.base-url=http://192.168.1.20:8080/parking-rest/api
   rest.token=our-lab-token
   ```
3. **Firewall**: allow the incoming port on each machine (Windows, command prompt as administrator; the rules apply to every network profile, *Public* included):
   ```bat
   netsh advfirewall firewall add rule name="Tomcat parking-rest 8080" dir=in action=allow protocol=TCP localport=8080
   netsh advfirewall firewall add rule name="Tomcat parking-ws 8081" dir=in action=allow protocol=TCP localport=8081
   ```
   Machine A needs 8080 (for machine B and Postman), machine B needs 8081 (for the browsers).
4. Start (or restart) both Tomcats. The configuration is read only when the application starts, so after editing a `conf/` file restart that Tomcat (or redeploy the WAR) and reload the open browser pages. The order does not matter: if the REST service is not up yet, the WebSocket application retries every interval.
5. **Browsers** on any machine: `http://192.168.1.30:8081/parking-ws/`
6. **Postman**: set the collection variables `baseUrl` = `http://192.168.1.20:8080/parking-rest/api` and `token` = `our-lab-token`.

#### Check that it works

| Where | What to look for |
|---|---|
| Machine A, `tomcat-rest/logs/catalina.<date>.log` | `Configuration overridden by ...parking-rest.properties` (only if the file was created) and `Availability simulation started` |
| Machine B, `tomcat-ws/logs/catalina.<date>.log` | `Configuration overridden by ...parking-ws.properties`, `Catalogue polling started`, and **no** `Parking service unavailable` afterwards |
| Machine A, `tomcat-rest/logs/localhost_access_log.<date>.txt` | `GET /parking-rest/api/parkings ... 200` from **machine B's IP**, once per polling interval |
| Postman on any machine | *List parkings* → 200; with the old token → 401 |
| Browsers | zone buttons appear; *Track* in one browser shows up in the other browsers of the same zone |

**Troubleshooting:** the WebSocket application logs every failed poll with its cause in `tomcat-ws/logs/catalina.<date>.log`, and browsers show *Parking service unavailable*. `answered HTTP 401` means the two tokens differ; `Cannot reach ...` means a wrong address or a closed port on machine A.

#### Rehearsal on one machine

The same procedure can be checked on a single computer by using its network IP instead of `localhost` (e.g. `192.168.1.15`, from `ipconfig`): create both `conf/` files as in steps 1–2 with that IP and a new token, restart both applications, and use `http://192.168.1.15:8081/parking-ws/` and Postman with the same IP and token. The access log then shows the polls coming from `192.168.1.15` instead of `127.0.0.1`, and a token that differs between the two files shows the 401 case. Traffic to a machine's own IP does not pass the firewall, so step 3 can only be checked from a second device (e.g. a phone on the same network opening the web interface). Delete both `conf/` files and restart to return to the defaults.

## Configuration

Defaults live in `src/main/resources/application.properties` inside each WAR. A file with the same keys in the `conf/` folder of the Tomcat instance overrides them; it survives redeployments and needs no rebuild. A missing or invalid value stops the deployment with a message in `logs/localhost.<date>.log`.

| Application | Override file | Key | Default | Meaning |
|---|---|---|---|---|
| `parking-rest` | `conf/parking-rest.properties` | `api.token` | `parking-demo-token-2026` | token every API request must send |
| `parking-ws` | `conf/parking-ws.properties` | `rest.base-url` | `http://localhost:8080/parking-rest/api` | address of the REST API |
| | | `rest.token` | `parking-demo-token-2026` | must equal `api.token` of the REST service |
| | | `polling.interval.seconds` | `5` | seconds between polls (5–10 recommended) |
| | | `rest.timeout.seconds` | `3` | how long a poll waits for the REST service |

The availability simulation period (5 s) is fixed by the assignment and is not configurable.

## REST API

Base URL `http://<host>:8080/parking-rest/api`. Every request needs `Authorization: Bearer <token>`. Bodies are JSON.

| Method and path | Body | Success |
|---|---|---|
| `GET /zones` | – | `200` `[{"id": "NORTH", "name": "North"}, ...]` |
| `GET /parkings` | – | `200` list of parkings |
| `GET /parkings/{id}` | – | `200` one parking |
| `POST /parkings` | `{"name": "Port", "zone": "SOUTH", "capacity": 250}` | `201` the new parking, `Location: .../parkings/{id}` |
| `DELETE /parkings/{id}` | – | `204` |

Parking: `{"id": 8, "name": "Port", "zone": "SOUTH", "capacity": 250, "availableSpaces": 243, "lastUpdated": "2026-12-01T17:51:29Z"}`. Zones are predefined (`NORTH`, `CENTER`, `SOUTH`) and read-only; at start-up each zone has three parkings.

Every error has the body `{"error": "<reason>"}`:

| Situation | Status | Handled by |
|---|---|---|
| missing or wrong token (any path, any method) | 401 + `WWW-Authenticate: Bearer` | `ApiTokenFilter` |
| blank name, capacity ≤ 0, unknown zone | 400 | `InvalidParkingMapper` |
| capacity missing or not a whole number (`12.5`) | 400 | `BadRequestException` in the controller → `WebApplicationExceptionMapper` |
| broken JSON, `"capacity": "abc"` | 400 | `InvalidRequestBodyMapper` |
| parking ID that does not exist | 404 | `ParkingNotFoundMapper` |
| unknown path, ID not a number | 404 | `WebApplicationExceptionMapper` |
| wrong method (e.g. `PUT`) | 405 | `WebApplicationExceptionMapper` |
| body not `application/json` | 415 | `WebApplicationExceptionMapper` |
| unexpected server error | 500 (details only in the log) | `UnexpectedErrorMapper` |

## WebSocket application

Open `http://<host>:8081/parking-ws/`, choose a zone, then track and untrack parkings. The WebSocket endpoint is `ws://<host>:8081/parking-ws/actions`; its messages are described in [Messages from the browsers](#messages-from-the-browsers-websocket-application) and [Messages to the browsers](#messages-to-the-browsers-websocket-application).

## Testing

- **Unit tests (JUnit 5)**, run by `mvn package`: domain rules, services, repository and availability simulation (REST, 13 tests); tracking rules and parsing of the REST answers (WebSocket, 10 tests).
- **Postman**: import `postman/parking-rest.postman_collection.json`, set `baseUrl` and `token`, then *Run collection*: 23 requests covering 200/201/204/400/401/404/405/415.
- **Manual checks** used during development:
  - two browser tabs in the same zone and one in another zone: *Track* in one tab appears in the other tab of the same zone only; tracking the same parking twice gives no duplicate;
  - a new tab in a zone shows the shared panel immediately; closing tabs does not change it;
  - `POST`/`DELETE` in Postman: the parking appears in / disappears from the catalogue and the panels in the next poll cycle;
  - `tomcat-rest/logs/localhost_access_log.<date>.txt` shows the same number of `GET /parking-rest/api/parkings` per minute with one browser or with five;
  - a hand-written message in the browser console (`socket.send(...)` with a parking of another zone, or invalid JSON) gets an error in that tab only;
  - a wrong token or a stopped REST service shows *Parking service unavailable* in every browser, and the last data stays on screen.

## Known limitations

- **Data lives in memory** (allowed by the assignment): restarting `parking-rest` restores the initial nine parkings, and restarting `parking-ws` empties the panels.
- **Plain HTTP and WebSocket (`ws://`)**: the token travels unencrypted between the two applications. That is acceptable in the lab network; a real deployment would use HTTPS and `wss://`.
- **One instance of each application**: panels are kept in the memory of one `parking-ws` instance and are not shared between several instances.
- **Zones are read once** from the REST service (they are predefined); a new zone would need a restart of `parking-ws`.
- **Messages to one zone are sent one after another**: a browser that stops reading can delay its zone until Tomcat's send timeout drops it. Other zones are not affected.

## Submission

Build both projects (see [Build](#build)) so that the WAR files are in `target/`, then create `Prac2_KitlowskiJaroszek.zip` with the two application folders, the Postman collection and this file. From the repository root (the `tar` included in Windows 10/11, which writes portable `/` paths):

```bat
tar -a -cf Prac2_KitlowskiJaroszek.zip parking-rest parking-ws postman README.md
```

## Design decisions

### Layered architecture

Both applications follow the layered organisation from class (inspired by Clean Architecture), with dependencies pointing inwards:

```text
presentation ──► application ──► domain ◄── infrastructure
```

| Layer | Contains | Knows nothing about |
|---|---|---|
| `domain` | entities and repository interfaces | HTTP, JSON, storage, Tomcat |
| `application` | use cases (services) | HTTP, storage details |
| `presentation` | REST controllers / WebSocket endpoint | how data is stored |
| `infrastructure` | in-memory repositories, schedulers, HTTP client, `CompositionRoot` | – |

`CompositionRoot` is the only place that creates the objects and chooses the concrete implementations, as in the course examples.

### In-memory storage

The assignment allows keeping data in memory, so the REST service uses an in-memory repository instead of JPA/H2 (used in `restwsexample`). The repository is still hidden behind the `ParkingRepository` interface, so a database could replace it without touching the domain or the services.

### Immutable `Parking` (deviation from the course examples)

`User` and `Device` in the course examples are mutable (setters, `toggle()`) and are kept in an `ArrayList`. Here `Parking` is **immutable**: every change (`withId`, `withAvailabilityChange`) returns a new object, and the repository swaps the stored version.

Why: in this service the parkings are read by Tomcat's HTTP threads while a background scheduler changes them every 5 seconds. An object that never changes can be read by any number of threads without locking, and a reader always sees a consistent parking (spaces and timestamp from the same moment). The alternative – a mutable class with `synchronized` methods – needs more code and is easier to get wrong.

The repository uses a `ConcurrentHashMap` and an `AtomicLong` for IDs. Updates use `computeIfPresent`, so a parking deleted during an update cycle is never brought back by the scheduler.

### Validation where the rule belongs

- Rules about a single parking (name required, capacity must be a positive integer) live in `Parking.register`, so no invalid parking can be created.
- "The zone must exist" needs the zone repository, so it is checked in `ParkingService` (application layer); the entity does not know about repositories.

### DTOs between the domain and the API (deviation from the course examples)

`restwsexample` returns the domain class `User` directly from the controller. Here controllers return small records from `presentation/dto` (`ParkingResponse`, `ZoneResponse`, `ErrorResponse`). The JSON contract of the API is then defined in one place, and the domain can change (e.g. rename `zoneId`) without breaking the clients – the WebSocket application is one of them.

### Exceptions mapped to HTTP status codes

Services throw domain/application exceptions and know nothing about HTTP. The presentation layer turns them into responses with JAX-RS `ExceptionMapper`s, always with a JSON body `{"error": "..."}`:

| Exception | Status | Example |
|---|---|---|
| `InvalidParkingException` | 400 Bad Request | blank name, capacity not positive, unknown zone |
| `ProcessingException` (body cannot be read) | 400 Bad Request | broken JSON, `"capacity": "abc"` |
| `ParkingNotFoundException` | 404 Not Found | `GET /api/parkings/42` |
| `WebApplicationException` (raised by Jersey) | its own status | 404 unknown path, 405 wrong method, 415 not JSON |
| any other `Exception` | 500 Internal Server Error | a bug; details go to the server log only |

Jersey always picks the most specific mapper, so the catch-all 500 mapper never hides the others.

### Request validation in two places

- **Shape of the request** (presentation): body present, `capacity` present and a whole number. `capacity` is read as `BigDecimal`, because an `int` field would silently turn `12.5` into `12` and a missing value into `0`.
- **Business rules** (domain): name not blank, capacity positive, zone exists.

`POST` answers `201 Created` with a `Location` header pointing to the new resource, and `DELETE` answers `204 No Content`, as recommended for REST in class.

### `web.xml` version

The course example declares `version="10"` (the Jakarta EE version), which Tomcat reports as unknown. Tomcat 10.1 implements Servlet 6.0, so both applications declare `version="6.0"` with the matching schema.

### Application token

Every call to the API must send the preconfigured token as `Authorization: Bearer <token>`, the token-based scheme from class. The token is opaque: the assignment rules out JWT and OAuth, and only the WebSocket application's backend knows it, so it never reaches a browser.

- One JAX-RS `ContainerRequestFilter` (`ApiTokenFilter`) checks all requests, so no controller can forget the check.
- A missing or wrong token gets `401 Unauthorized` with `WWW-Authenticate: Bearer` and the usual `{"error": "..."}` body.
- The filter is `@PreMatching`: it runs before Jersey looks for the resource. Without a valid token, an unknown path or a wrong method also gets 401, so the API does not reveal what exists.
- Tokens are compared with `MessageDigest.isEqual`, which takes the same time wherever the first difference is, so response times do not help to guess the token.

### Configuration

Each application reads its settings in two layers:

1. `src/main/resources/application.properties`, packed into the WAR. Its defaults work when everything runs on one machine.
2. `<tomcat>/conf/parking-rest.properties` (or `parking-ws.properties`), if that file exists. Its keys override the defaults.

This way a lab machine can be reconfigured without rebuilding the WAR, and a redeploy does not delete the file. A missing required value stops the deployment with a clear message in Tomcat's `localhost.<date>.log` (`Missing configuration value: api.token`); the application never falls back to a guessed default. Values are never written to the log, because one of them is the token.

### Availability simulation

Every 5 seconds the free spaces of every parking change by a random amount between −5 and +5, kept between 0 and the capacity. The timestamp is updated even when the number does not change.

- **What happens** is a use case in the application layer (`AvailabilitySimulator.runCycle`). It knows nothing about threads or timers, so it is unit-tested with a fixed clock and a seeded random generator.
- **When it happens** is infrastructure (`AvailabilityScheduler`): a single-thread `ScheduledExecutorService` with `scheduleAtFixedRate`. A failed cycle is caught and logged; an exception that escaped would silently cancel all later runs.
- **Lifecycle:** a `ServletContextListener` (`@WebListener`) starts the scheduler when the application is deployed and stops it when the application is undeployed. Without the stop, the thread of an old version would keep running after a redeploy (a thread and memory leak that Tomcat warns about). The listener also builds `CompositionRoot` at deploy time, so configuration errors appear immediately.
- **Concurrency:** the cycle reads a snapshot of the catalogue and writes each parking back with `replaceIfPresent` (`computeIfPresent`). A parking created during a cycle changes in the next one, and a parking deleted during a cycle is not brought back. Only the scheduler changes the availability, so updates are never lost.

The course examples have no background tasks, so this part follows the standard Java and Servlet mechanisms rather than a course pattern.

### Testable time

Services receive a `java.time.Clock` instead of calling `Instant.now()`, and `withAvailabilityChange` receives the change and the time as parameters. This keeps the rules deterministic in unit tests (JUnit 5), which the course examples do not include.

Timestamps are `Instant`s in UTC, serialised as ISO-8601 (`2026-12-01T10:00:05Z`), so machines in different time zones agree; the browser shows them in local time. The application clock ticks in whole seconds to keep the JSON readable.

### Postman collection

`postman/parking-rest.postman_collection.json` covers every operation of the API (import it in Postman with *Import*):

- **Collection variables** `baseUrl` and `token`: on another machine only these two values change.
- **Bearer auth on the collection**, inherited by every request; the *Authentication* folder overrides it to check the 401 answers.
- **Tests on every request** (expected status, `Location` header, spaces within capacity, `WWW-Authenticate`), plus one collection-level test that every error has the `{"error": "..."}` body. The whole collection can be run with the *Collection Runner*: *Parkings* registers a parking, reads it, deletes it and checks it is gone.

### Shared tracking panels (WebSocket application)

- **One panel per zone**, created on first use (`computeIfAbsent`) and kept in memory for the life of the application, so users disconnecting never change it. The panel stores only parking IDs in a `LinkedHashSet`: tracking the same parking twice cannot create a duplicate, and the panel keeps the order in which parkings were added.
- **Parking data comes from the last poll.** The panel shows the current data of each tracked parking from the latest catalogue, so tracked parkings update with every poll.
- **The server checks every operation** against the catalogue of the last poll: the zone must exist, and the parking must exist and belong to the user's zone. A modified browser cannot change another zone's panel, and user actions never cause extra REST requests.
- **Deleted parkings** disappear from the catalogue and from every panel in the next poll cycle (`retainAll`); new parkings appear in the catalogue in the next cycle.
- **REST service unavailable:** the last catalogue and panels are kept, users are warned, and the next cycle tries again. Zones that could not be read at start-up are also retried.
- **Concurrency:** the poller thread and many WebSocket threads use the same service. The catalogue is an immutable map swapped through a `volatile` field after each poll, so readers always see one complete catalogue. Each panel change, together with building and publishing the new zone state, runs under that panel's lock, so the states of a zone reach the browsers in the same order as the changes.
- **Ports:** the application layer talks to the REST service through `ParkingCatalogClient` and to the browsers through `ZoneStatePublisher`. Both are interfaces, so `TrackingService` is unit-tested with a fake catalogue and a recording publisher, without a network.

### Polling the REST service (WebSocket application)

- **One poller for the whole application** (`CatalogPoller`, a single-thread `ScheduledExecutorService`): one `GET /api/parkings` per interval, whatever the number of connected users. Zones are read once (`GET /api/zones`) and retried only if that failed. User actions are checked against the last catalogue, so they never cause REST requests either. Browsers never poll; they receive changes through their WebSocket.
- **Interval, address, token and timeout are configurable** (`polling.interval.seconds`, `rest.base-url`, `rest.token`, `rest.timeout.seconds`) with the same two-layer configuration as the REST service.
- **Fixed delay, first poll at start-up:** the next poll is planned when the previous one has finished, so a slow REST service never causes polls to pile up; the first users already see data.
- **`java.net.http.HttpClient`** (part of the JDK) with a timeout on every request, so a REST service that hangs cannot block the poller. The JSON answers are read with JSON-P (`Json.createReader`), the same API that builds the WebSocket messages.
- **Every failure becomes `CatalogUnavailableException`**: the service cannot be reached, it answers with a status other than 200 (e.g. 401 for a wrong token, logged as `answered HTTP 401`), or the answer cannot be parsed. The application keeps the last data and warns the users (see above).

### Messages to the browsers (WebSocket application)

`WebSocketZoneNotifier` keeps the open sessions grouped by zone (sessions without a zone are kept apart) and implements the application's `ZoneStatePublisher`. Messages are JSON built with JSON-P, each with an `action` field as in the course WebSocket example:

| Message | Sent to |
|---|---|
| `{"action": "zones", "zones": [...]}` | users who have not chosen a zone yet |
| `{"action": "zoneState", "zone": ..., "catalogue": [...], "tracked": [...]}` | every user of the zone, after every poll and every change of its panel |
| `{"action": "serviceUnavailable", "message": ...}` | every user when the REST service is unavailable |
| `{"action": "error", "message": ...}` | only the sender of a rejected message (see below) |

The whole state of the zone is sent every time instead of differences: messages stay simple, and a browser can never drift away from the server state. A session's basic remote does not allow two sends at the same time, and both the poller thread and the WebSocket threads send messages, so sends are synchronized per session. A session that cannot receive is dropped, so one broken browser never stops the others.

### Messages from the browsers (WebSocket application)

`ParkingWebSocketEndpoint` (`/parking-ws/actions`) reads JSON messages with an `action` field, as in the course WebSocket example:

| Message | Rule |
|---|---|
| `{"action": "selectZone", "zone": "NORTH"}` | once per connection; to change zone the user reloads the page (allowed by the assignment) |
| `{"action": "track", "parkingId": 3}` | only after `selectZone`, only for a parking of that zone |
| `{"action": "untrack", "parkingId": 3}` | same rules |

- **Before a zone is chosen** the user receives only the list of zones: no parking data, and `track`/`untrack` are rejected.
- **After `selectZone`** the session joins the zone and immediately receives the zone's current state; from then on it receives every state of that zone.
- **The zone is stored in the session** (`session.getUserProperties()`), on the server. The browser never says which zone an operation is for, so it cannot act on another zone.
- **Invalid messages** (not JSON, unknown action, missing or wrongly typed field, parking of another zone, second `selectZone`...) get an `error` message back to their sender only. The connection stays open and nobody else notices. An unexpected exception is logged and reported to the sender as `Internal error`, again without affecting the others.
- **Closing a connection** only removes the session; the zone's panel stays as it is.

### Web interface (WebSocket application)

`index.html`, `style.css` and `websocket.js` in plain HTML, CSS and JavaScript, as in the course WebSocket example, without frameworks.

- **The browser talks only to the WebSocket application.** It never calls the REST service, never knows the token and never polls: every change arrives through the socket.
- **The WebSocket address comes from the page itself** (`window.location`), so the same files work on any machine and port. The course example hard-codes `ws://localhost:8080/...`.
- **Two steps:** zone buttons (from the `zones` message), then the zone view: the shared tracking panel (name, capacity, available spaces, last update in the browser's local time) and the catalogue, where tracked parkings are marked and have *Untrack* instead of *Track*.
- **The view is rebuilt from every `zoneState`.** A click only sends `track`/`untrack`; the page changes when the server's new state arrives, at the same moment for every user of the zone.
- **Two kinds of notices:** a rejected operation (`error`) is shown in red for 5 seconds; `serviceUnavailable` is shown in yellow until fresh data (`zoneState`) arrives. They are separate messages because they mean different things: a mistake of this user, or old data for everybody.
- **Text is inserted with `textContent`, never `innerHTML`** (deviation from the course example): a parking name created in Postman is always shown as text and can never run as HTML or a script (XSS).

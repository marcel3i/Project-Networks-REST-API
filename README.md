# Parking Availability Tracker

Práctica 2 – WebSockets + REST API (Arquitecturas para Aplicaciones en Red, URV 2026-2027).

Two independent Java web applications, each deployed on its own Apache Tomcat 10.1 instance:

| Application | Role |
|---|---|
| `parking-rest` | REST service (Jersey / JAX-RS): the parking catalogue, application token check, availability changes every 5 s |
| `parking-ws` | WebSocket web application: zone selection, tracking panels shared per zone, polls the REST service and pushes updates to browsers |

> Deployment and configuration instructions will be added when both applications are complete.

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

### Testable time

Services receive a `java.time.Clock` instead of calling `Instant.now()`, and `withAvailabilityChange` receives the change and the time as parameters. This keeps the rules deterministic in unit tests (JUnit 5), which the course examples do not include.

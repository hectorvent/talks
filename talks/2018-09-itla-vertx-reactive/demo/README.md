# Demo: a simple Vert.x web verticle

A minimal reactive web app: one verticle, one event loop, serving an HTML page and a small JSON API. Rebuilt for this talk folder (the original `vertx-lab` repo was not accessible at import time).

## Prerequisites

Pinned versions:

- Java 17 or newer (Temurin 17)
- Maven 3.9.x

Vert.x 4.5.10 and Vert.x Web are pulled by Maven; nothing else to install.

Check your versions:

```bash
java -version
mvn -version
```

## Environment variables

None. The server binds to port 8080 by default. Override it with a Vert.x config:

```bash
# optional: run on a different port
mvn compile exec:java -Dexec.args="run dev.hectorvent.vertx.MainVerticle -conf '{\"http.port\":9090}'"
```

## Run it

```bash
# Fastest: compile and run the verticle
mvn compile exec:java
```

Then open http://localhost:8080 and try the API:

```bash
curl http://localhost:8080/api/hello
# {"message":"Hello from Vert.x"}

curl http://localhost:8080/api/hello/santiago
# {"message":"Hello, santiago!"}
```

Stop with Ctrl+C.

## Run as a fat jar

```bash
mvn package
java -jar target/vertx-web-verticle-fat.jar
```

The jar uses the Vert.x `Launcher` with `Main-Verticle` set to `dev.hectorvent.vertx.MainVerticle`.

## What to point at during the talk

- `src/main/java/dev/hectorvent/vertx/MainVerticle.java` the whole app is one `AbstractVerticle`.
- Routes are registered on a `Router`; each handler runs on the event loop, so handlers must not block.
- `GET /api/hello/:name` shows path parameters and JSON responses via `ctx.json(...)`.

## Routes

| Method | Path | Response |
|--------|------|----------|
| GET | `/` | HTML landing page |
| GET | `/api/hello` | `{"message":"Hello from Vert.x"}` |
| GET | `/api/hello/:name` | `{"message":"Hello, <name>!"}` |

# JChat Agent Guide

## Build & Run

- **Java 21**, **Maven** (no wrapper), **JavaFX 21**
- Entry: `me.zzy2357.Main`
  - Server: `mvn javafx:run` with args `server` (listens on port 8080)
  - Client: `mvn javafx:run` (no args)
- Maven compiles with `mvn compile`

## Architecture

```
Client (JavaFX Application) ←→ raw Socket + Object serialization ←→ Server (ServerSocket)
```

- No Spring Boot, no DI framework, no logging framework (`System.out.println` everywhere)
- SQLite via `sqlite-jdbc`, DB file is `data.db` in working dir (created on first server start, gitignored)
- Tables auto-created (`CREATE TABLE IF NOT EXISTS`) in `Jdbc.initTables()`

## FXML / UI

- 4 FXML files under `src/main/resources/`: `View.fxml` (main), `Connect.fxml`, `Login.fxml`, `Signup.fxml`
- All use `fx:controller="me.zzy2357.client.Controller"` and `xmlns="http://javafx.com/javafx/21"`
- Controller access: controllers use `Client.currentClient` (static field set in `Client.start()`)
- UI updates from background threads MUST use `Platform.runLater()`
- `TextField.onAction` fires on Enter — already wired for message input + dialog fields

## Wire Protocol Rules

- **All objects sent over socket MUST implement `Serializable`** (User, Message, all Request/Response subclasses)
- `serialVersionUID` should be defined on all serializable classes
- **Order matters**: login/signup handling writes the `Response` FIRST, then historical `Message`s. This is intentional — the client must set its `user` field (from the response) before processing incoming messages, otherwise message coloring breaks
- `ObjectInputStream` constructor reads a stream header from the peer's `ObjectOutputStream`. Server creates `OOS` first then `OIS`; client does the same

## Threading

| Component | Detail |
|---|---|
| `Server.connectionPool` | `CopyOnWriteArrayList` — threadsafe for concurrent add/remove |
| `Server.stopped` | `volatile` — set by `stop()`, read by `start()` loop |
| `ConnectionThread.verified` | `volatile` — set by controller handlers, read by `handleMessage()` |
| Client listener | Daemon thread started in `Client.connect()`, runs `handleInput()` loop |
| Client `user` field | Set synchronously in `handleLoginResponse()` (not inside `Platform.runLater`) |
| DB access | Not synchronized — single-writer pattern per connection |

## Database Schema

- `user(username TEXT PK, password_hash TEXT)` — `getUser()` uses `PreparedStatement` (safe)
- `message(username TEXT, content TEXT, time TEXT)` — time stored as `LocalDateTime.toString()`

## Gotchas

- `User` is sent over the wire in `LoginResponse`/`SignupResponse` via `response.setUser(user)` — server MUST call this on success
- Client constructor is empty (`Client()`) — JavaFX creates its own instance via `Application.launch()`
- `.idea/` is gitignored but `data.db` was deleted; add `*.db` rule exists
- Login/Signup popup windows auto-close after submit via `((Stage) node.getScene().getWindow()).close()`

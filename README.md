# JChat

A federated chat application built with Java 25 + JavaFX 25 + SQLite.

## Features

| Category | Feature |
|----------|---------|
| 🔒 **Security** | Salted SHA-256 password hashing, privilege escalation prevention, impersonation protection |
| 👥 **Chat** | Public broadcast, private messaging (`/msg`), `@mentions`, channel rooms |
| 👑 **Admin** | `/kick`, `/ban`, `/mute`, `/role` commands with permission hierarchy (USER→MODERATOR→ADMIN) |
| 🤖 **Bot API** | Token-based bot authentication, programmatic message send/receive |
| 📎 **Files** | Send images (inline preview) and files via FileChooser, 10MB limit |
| 🌐 **Federation** | Server-to-server peering — users across servers can chat in unified channels |
| 🎨 **UX** | Message timestamps, auto-scroll, error dialogs, `@` autocomplete, online presence |

## Quick Start

### Prerequisites
- **Java 25+** (JDK)
- **Maven** (no wrapper required)

Build from source:

```bash
mvn compile
```

### Run Server
```bash
java -jar target/JChat-1.0-SNAPSHOT.jar server
# or: java -jar target/JChat-1.0-SNAPSHOT.jar server 9090
```

### Run Client
```bash
java -jar target/JChat-1.0-SNAPSHOT.jar client
# or just: java -jar target/JChat-1.0-SNAPSHOT.jar
```

### Help
```bash
java -jar target/JChat-1.0-SNAPSHOT.jar help
# or: java -jar target/JChat-1.0-SNAPSHOT.jar
```

### Default Admin
On first server start, a default admin account is created:
- **Username**: `admin`
- **Password**: `admin`

**Change this password immediately after first login.**

## Commands

All commands are typed directly in the chat input.

| Command | Description | Permission |
|---------|-------------|------------|
| `/help` | Show all available commands | Everyone |
| `/msg <user> <msg>` | Send private message | Everyone |
| `@username` | Mention a user (highlights for them) | Everyone |
| `/create #name` | Create a channel | Everyone |
| `/join #name` | Join a channel | Everyone |
| `/leave #name` | Leave a channel | Everyone |
| `/channel #name <msg>` | Send message to channel | Everyone |
| `/kick <user>` | Kick a user from server | MODERATOR+ |
| `/ban <user>` | Ban a user permanently | MODERATOR+ |
| `/unban <user>` | Remove a ban | MODERATOR+ |
| `/mute <user> [minutes]` | Mute user (default 10 min) | MODERATOR+ |
| `/unmute <user>` | Remove mute | MODERATOR+ |
| `/role <user> <USER\|MODERATOR\|ADMIN>` | Change user role | ADMIN only |
| `/bot create <name>` | Create a bot (get API token) | Everyone |
| `/bot list` | List your bots | Everyone |
| `/bot delete <name>` | Delete your bot | Everyone |

## Federation

JChat supports server-to-server federation — connect multiple JChat servers together so users across servers can chat in shared channels.

### Adding a Peer
```bash
# On Server A (port 8080), connect to Server B (port 9090):
/peer add localhost 9090
```

### How It Works
- When Server A peers with Server B, they exchange messages bidirectionally
- Messages from local users are forwarded to all peer servers
- Messages from peers are broadcast to local users (but NOT re-forwarded, preventing loops)
- Remote users appear as `username@host:port` in chat
- Shared channels sync across peer servers

## Architecture

```
┌──────────────────────┐         ┌──────────────────────┐
│  Client (JavaFX)     │         │  Client (JavaFX)     │
│  Socket + Object I/O │────────▶│  Socket + Object I/O │
└──────────┬───────────┘         └──────────┬───────────┘
           │                                │
           ▼                                ▼
┌──────────────────────┐    ◀────────▶    ┌──────────────────────┐
│   Server A :8080     │  Federation Link  │   Server B :9090     │
│   - ConnectionThread │                   │   - ConnectionThread │
│   - Jdbc (SQLite)    │                   │   - Jdbc (SQLite)    │
│   - onlineUsers      │                   │   - onlineUsers      │
│   - channels         │                   │   - channels         │
│   - peers            │                   │   - peers            │
└──────────────────────┘                   └──────────────────────┘
```

- **Protocol**: Raw Socket + Java Object Serialization
- **Database**: SQLite (`users`, `messages`, `channels`, `bot_account`)
- **Threading**: `CopyOnWriteArrayList` for connections, `ConcurrentHashMap` for online users and channels
- **Serialization**: All wire objects implement `Serializable` with unique `serialVersionUID`

## Bot API

See [BOT_API.md](BOT_API.md) for the bot API documentation.

## Project Structure

```
src/main/java/me/zzy2357/
├── Main.java                          # Entry point
├── client/
│   ├── Client.java                    # JavaFX Application, socket, auth
│   └── Controller.java               # FXML controller, UI logic
├── server/
│   ├── Server.java                    # ServerSocket, broadcast, admin state
│   ├── ConnectionThread.java          # Per-client thread, cleanup
│   ├── Controller.java               # Request routing, command handling
│   └── Jdbc.java                      # SQLite persistence
├── entity/
│   ├── User.java                      # Serializable user with role
│   ├── Message.java                   # Serializable message with attachments
│   ├── FileAttachment.java            # File data transfer object
│   ├── Channel.java                   # Channel with member list
│   ├── request/                       # LoginRequest, SignupRequest, etc.
│   └── response/                      # LoginResponse, SignupResponse, etc.
└── util/
    └── HashUtil.java                  # SHA-256 hashing
```

## Links

- **Source**: https://github.com/ok-komputer/JChat
- **Author**: ok-komputer

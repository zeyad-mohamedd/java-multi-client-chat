# 💬 Java Multi-Client Chat

A group chat in Java, built for the Computer Networks course to copy the basic idea of WhatsApp: several clients connect to one server over TCP and every message is broadcast to everyone else.

## ✨ Features

- One TCP server, any number of clients, one thread per connected client
- Name prompt on join, join and leave announcements
- Timestamped messages (`[HH:mm] name: message`)
- Colour per user by join order, red for leave notices (ANSI colours)
- Server-side filter: a message containing the word "bad" gets the sender kicked
- `/exit` to leave
- Custom port from the command line (1024 to 65535), default 9998
- Logging to the console and to `server.log` / `client.log`
- Clean shutdown and port reuse (`SO_REUSEADDR`)

## 🎬 Demo

![Chat demo](docs/chat_demo.gif)

![Chat session](docs/chat_session.png)

Captured from a real local run of the code in `src/`: the server and two clients on `localhost:9777`, with scripted input. The console output was rendered into the image above.

## 📁 Files

| File | Description |
|------|-------------|
| `src/Server.java` | The server and its `ClientHandler` thread class |
| `src/Client.java`, `src/Client2.java`, `src/Client3.java` | The chat client, three copies so three users can run side by side on one machine |
| `src/AnsiColor.java` | Colour helper |
| `logs/` | Sample client logs from test sessions |

## ▶️ Run

Same network: find the server machine's IP (`ipconfig` on Windows) and enter it in each client.

```
cd src
javac AnsiColor.java Server.java Client.java Client2.java Client3.java
java Server
java Client
java Client2
java Client3
```

Press Enter at the IP prompt to connect to `localhost`. To use another port, pass it as an argument, for example `java Server 10000` and `java Client 10000`.

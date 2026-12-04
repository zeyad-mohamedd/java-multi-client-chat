# 💬 Java Multi-Client Chat

A group chat in Java, built for the Computer Networks course. One server and any number of clients talk over TCP sockets: every message a client sends is broadcast to everyone else, like a small WhatsApp group. Clients can run on different devices on the same network, they only need the IP address of the machine that runs the server.

## ✨ Features

- One TCP server, any number of clients (not limited to three), one thread per connected client
- Works as a group chat across multiple devices on the same network: each client enters the server's IP address
- Name prompt on join, join and leave announcements
- Timestamped messages (`[HH:mm] name: message`)
- Colour per user by join order, red for leave notices (ANSI colours)
- Server-side filter: a message containing the word "bad" gets the sender kicked
- `/exit` to leave
- Custom port from the command line (1024 to 65535), default 9998
- Logging to the console and to `server.log` / `client.log`
- Clean shutdown and port reuse (`SO_REUSEADDR`)

## 🖼️ Screenshots

All screenshots come from real runs of the code in `src/`, with one server and several clients on `localhost` and scripted input. The console output of each window was rendered into the images, so the text is exactly what the programs printed.

### 1. Four Clients Joining the Server

Each client enters a name and the server announces it to everyone already connected.

![Four clients joining the server](docs/chat_four_joined.png)

### 2. Real-Time Message Broadcast

A message sent by one client reaches every other client, with a timestamp.

![Real-time message broadcast](docs/chat_broadcast.png)

### 3. Client Leaving the Chat

A client types `/exit`. The server announces the departure and the remaining clients keep chatting.

![Client leaving the chat](docs/chat_client_left.png)

### 4. Message Filtering and Error Handling

A message containing the filtered word gets the sender kicked and the others are told. A client started with no server running shows a clear error and exits cleanly.

![Message filtering and error handling](docs/chat_filter_and_errors.png)

## 📁 Files

| File | Description |
|------|-------------|
| `src/Server.java` | The server and its `ClientHandler` thread class |
| `src/Client.java`, `src/Client2.java`, `src/Client3.java` | The chat client. Three copies so three users can run side by side from one folder, any copy works for any number of devices |
| `src/AnsiColor.java` | Colour helper |
| `logs/` | Sample client logs from test sessions |
| `docs/` | Screenshots used in this README |

## ▶️ Run

Requires a JDK (`javac` and `java`).

1. Compile once:

```
cd src
javac AnsiColor.java Server.java Client.java Client2.java Client3.java
```

2. Start the server on one machine:

```
java Server
```

3. Start a client on each device. At the IP prompt, enter the server machine's IP address (`ipconfig` on Windows, `ifconfig` or `ip a` on Linux and macOS). Press Enter to use `localhost` when the client runs on the server machine. Then type a name:

```
java Client
```

Open as many clients as you like, on the same machine or on other devices on the same network.

To use another port, pass it to both sides, for example `java Server 10000` and `java Client 10000`. Open the port in the server machine's firewall if other devices cannot connect.

## 🧪 Status

Tested with one server and up to five clients running on one machine (the screenshots above). Connecting from other devices uses the same code path with the server's network IP, but has not been tested here on separate devices.

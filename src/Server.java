import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.*;

public class Server {
    private static final int DEFAULT_PORT = 9998;
    private static final SimpleDateFormat sdf = new SimpleDateFormat("HH:mm");
    private static final Logger LOGGER = Logger.getLogger(Server.class.getName());
    private static final Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger clientCount = new AtomicInteger(0);
    private static volatile boolean isRunning = true;
    private static ServerSocket serverSocket;

    public static void main(String[] args) {
        setupLogging();

        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
                if (port < 1024 || port > 65535) {
                    LOGGER.warning(AnsiColor.colorize("Port must be between 1024 and 65535. Using default port: " + DEFAULT_PORT, AnsiColor.RED));
                    port = DEFAULT_PORT;
                }
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid port number provided. Using default port: " + DEFAULT_PORT);
            }
        }

        try {
            serverSocket = new ServerSocket(port);
            serverSocket.setReuseAddress(true);
            LOGGER.info("Server started on port " + port);
            System.out.println(AnsiColor.colorize("Server started on port " + port, AnsiColor.GREEN));

            while (isRunning) {
                try {
                    Socket s = serverSocket.accept();
                    LOGGER.info("New client connected: " + s.getInetAddress().getHostAddress());
                    System.out.println(AnsiColor.colorize("New client connected: " + s.getInetAddress().getHostAddress(), AnsiColor.GREEN));

                    ClientHandler clientHandler = new ClientHandler(s);
                    clients.add(clientHandler);
                    new Thread(clientHandler).start();

                } catch (IOException e) {
                    if (isRunning) {
                        LOGGER.severe("Error accepting client connection: " + e.getMessage());
                        System.out.println(AnsiColor.colorize("Error accepting client connection: " + e.getMessage(), AnsiColor.RED));
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.severe("Could not start server on port " + port + ": " + e.getMessage());
            System.out.println(AnsiColor.colorize("Error: Could not start server on port " + port + ". " + e.getMessage(), AnsiColor.RED));
            System.out.println(AnsiColor.colorize("Try running the server with a different port, e.g., 'java Server 10000'.", AnsiColor.YELLOW));
        } finally {
            shutdown();
        }
    }

    private static void broadcast(String message, ClientHandler sender, boolean isJoining) {
        String formattedMessage = "[" + sdf.format(new Date()) + "] " +
                (sender != null ? sender.getClientName() : "Server") + ": " + message;

        String color;
        if (isJoining && sender != null) {
            int currentClientIndex = clientCount.get();
            if (currentClientIndex == 1) {
                sender.setColor(AnsiColor.BLUE);
                color = AnsiColor.BLUE;
            } else if (currentClientIndex == 2) {
                sender.setColor(AnsiColor.YELLOW);
                color = AnsiColor.YELLOW;
            } else {
                sender.setColor(AnsiColor.ORANGE);
                color = AnsiColor.ORANGE;
            }
        } else if (message.contains("has left the chat")) {
            color = AnsiColor.RED;
        } else {
            color = sender != null ? sender.getColor() : AnsiColor.CYAN;
        }

        String coloredMessage = color + formattedMessage + AnsiColor.RESET;

        for (ClientHandler client : clients) {
            if (client != sender) {
                client.sendMessage(coloredMessage);
            }
        }
        LOGGER.info("Broadcast: " + formattedMessage);
        System.out.println(AnsiColor.colorize(formattedMessage, color));
    }

    private static void removeClient(ClientHandler client) {
        clients.remove(client);
        LOGGER.info("Client disconnected: " + client.getClientName());
        broadcast(client.getClientName() + " has left the chat.", null, false);
    }

    private static void shutdown() {
        isRunning = false;
        for (ClientHandler client : clients) {
            client.disconnect();
        }
        clients.clear();
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                int port = serverSocket.getLocalPort();
                serverSocket.close();
                LOGGER.info("Server socket closed. Port " + port + " released.");
                System.out.println(AnsiColor.colorize("Server socket closed. Port " + port + " released.", AnsiColor.GREEN));
            } catch (IOException e) {
                LOGGER.severe("Error closing server socket: " + e.getMessage());
                System.out.println(AnsiColor.colorize("Error closing server socket: " + e.getMessage(), AnsiColor.RED));
            }
        }
        LOGGER.info("Server shutdown.");
        System.out.println(AnsiColor.colorize("Server shutdown.", AnsiColor.GREEN));
    }

    private static void setupLogging() {
        try {
            FileHandler fileHandler = new FileHandler("server.log", true);
            fileHandler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fileHandler);
            LOGGER.setLevel(Level.ALL);
        } catch (IOException e) {
            LOGGER.severe("Failed to setup logging: " + e.getMessage());
            System.out.println(AnsiColor.colorize("Failed to setup logging: " + e.getMessage(), AnsiColor.RED));
        }
    }

    private static class ClientHandler implements Runnable {
        private final Socket socket;
        private final BufferedReader reader;
        private final PrintWriter writer;
        private String clientName;
        private volatile boolean isConnected = true;
        private String color;

        public ClientHandler(Socket socket) throws IOException {
            this.socket = socket;
            this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.writer = new PrintWriter(socket.getOutputStream(), true);
            this.clientName = "Client-" + socket.getInetAddress().getHostAddress();
        }

        public String getClientName() {
            return clientName;
        }

        public String getColor() {
            return color;
        }

        public void setColor(String color) {
            this.color = color;
        }

        public void sendMessage(String message) {
            if (isConnected) {
                writer.println(message);
                if (writer.checkError()) {
                    disconnect();
                }
            }
        }

        public void disconnect() {
            isConnected = false;
            try {
                reader.close();
                writer.close();
                socket.close();
            } catch (IOException e) {
                LOGGER.warning("Error closing client resources: " + e.getMessage());
                System.out.println(AnsiColor.colorize("Error closing client resources: " + e.getMessage(), AnsiColor.RED));
            } finally {
                removeClient(this);
            }
        }

        @Override
        public void run() {
            try {
                writer.println("Please enter your name:");
                clientName = reader.readLine();
                if (clientName == null || clientName.trim().isEmpty()) {
                    clientName = "Anonymous-" + socket.getInetAddress().getHostAddress();
                }
                clientCount.incrementAndGet();
                broadcast(clientName + " has joined the chat!", this, true);

                String message;
                while (isConnected && (message = reader.readLine()) != null) {
                    if ("/exit".equalsIgnoreCase(message)) {
                        break;
                    }
                    if (!message.trim().isEmpty()) {
                        if (message.toLowerCase().contains("bad")) {
                            String kickMessage = AnsiColor.colorize("Server: Thank you for your kindness. You've been kicked from the chat.", AnsiColor.RED);
                            writer.println(kickMessage);
                            writer.flush();
                            LOGGER.info("Kicked client " + clientName + " for sending message: " + message);
                            System.out.println(AnsiColor.colorize("Kicked client " + clientName + " for sending message: " + message, AnsiColor.RED));
                            break;
                        }
                        broadcast(message, this, true);
                    }
                }
            } catch (IOException e) {
                LOGGER.warning("Error handling client " + clientName + ": " + e.getMessage());
                System.out.println(AnsiColor.colorize("Error handling client " + clientName + ": " + e.getMessage(), AnsiColor.RED));
            } finally {
                disconnect();
            }
        }
    }
}

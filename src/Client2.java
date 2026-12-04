import java.io.*;
import java.net.*;
import java.util.Scanner;
import java.util.logging.*;

public class Client2 {
    private static final int DEFAULT_PORT = 9998;
    private static final Logger LOGGER = Logger.getLogger(Client2.class.getName());
    private static volatile boolean isRunning = true;

    public static void main(String[] args) {
        setupLogging();

        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter server IP address : ");
        String serverIp = scanner.nextLine().trim();
        if (serverIp.isEmpty()) {
            serverIp = "localhost";
        }

        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
                if (port < 1024 || port > 65535) {
                    LOGGER.warning("Port must be between 1024 and 65535. Using default port: " + DEFAULT_PORT);
                    port = DEFAULT_PORT;
                }
            } catch (NumberFormatException e) {
                LOGGER.warning("Invalid port number provided. Using default port: " + DEFAULT_PORT);
            }
        }

        try (Socket socket = new Socket();
            BufferedReader consoleReader = new BufferedReader(new InputStreamReader(System.in))) {
            socket.setReuseAddress(true);
            socket.connect(new InetSocketAddress(serverIp, port));

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {

                LOGGER.info("Connected to server at " + serverIp + ":" + port);
                System.out.println(AnsiColor.colorize("Connected to server at " + serverIp + ":" + port + ". Type '/exit' to quit.", AnsiColor.GREEN));

                Thread receiverThread = new Thread(() -> {
                    try {
                        String message;
                        while (isRunning && (message = reader.readLine()) != null) {
                            System.out.println(message);
                        }
                    } catch (IOException e) {
                        if (isRunning) {
                            LOGGER.warning("Connection to server lost: " + e.getMessage());
                            System.out.println(AnsiColor.colorize("Disconnected from server: " + e.getMessage(), AnsiColor.RED));
                        }
                    } finally {
                        isRunning = false;
                    }
                });
                receiverThread.start();

                while (isRunning) {
                    String message = consoleReader.readLine();
                    if (message == null || "/exit".equalsIgnoreCase(message)) {
                        isRunning = false;
                        break;
                    }
                    if (!message.trim().isEmpty()) {
                        writer.println(message);
                        if (writer.checkError()) {
                            LOGGER.warning("Failed to send message. Server may be unreachable.");
                            System.out.println(AnsiColor.colorize("Failed to send message. Check connection.", AnsiColor.RED));
                            isRunning = false;
                        }
                    }
                }
            } catch (IOException e) {
                LOGGER.severe("Connection error: " + e.getMessage());
                System.out.println(AnsiColor.colorize("Connection error: " + e.getMessage(), AnsiColor.RED));
            }
        } catch (ConnectException e) {
            LOGGER.severe("Server is not available at " + serverIp + ":" + port + ": " + e.getMessage());
            System.out.println(AnsiColor.colorize("Server is not available at " + serverIp + ":" + port + ". Please check if the server is running.", AnsiColor.RED));
        } catch (IOException e) {
            LOGGER.severe("Connection error: " + e.getMessage());
            System.out.println(AnsiColor.colorize("Connection error: " + e.getMessage(), AnsiColor.RED));
        } finally {
            isRunning = false;
            LOGGER.info("Client shutdown.");
            System.out.println(AnsiColor.colorize("Client shutdown.", AnsiColor.GREEN));
            scanner.close();
        }
    }

    private static void setupLogging() {
        try {
            FileHandler fileHandler = new FileHandler("client.log", true);
            fileHandler.setFormatter(new SimpleFormatter());
            LOGGER.addHandler(fileHandler);
            LOGGER.setLevel(Level.ALL);
        } catch (IOException e) {
            LOGGER.severe("Failed to setup logging: " + e.getMessage());
            System.out.println(AnsiColor.colorize("Failed to setup logging: " + e.getMessage(), AnsiColor.RED));
        }
    }
}

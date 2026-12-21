package com.teamdesk.socket;

import com.teamdesk.db.DatabaseConnection;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.IntConsumer;

/** Small TCP event hub for live chat updates. */
public final class ChatSocketHub {

    public static final ChatSocketHub INSTANCE = new ChatSocketHub();

    private final CopyOnWriteArrayList<IntConsumer> listeners = new CopyOnWriteArrayList<>();
    private final CopyOnWriteArrayList<Socket> clients = new CopyOnWriteArrayList<>();
    private final AtomicBoolean running = new AtomicBoolean();

    private ServerSocket serverSocket;
    private Socket clientSocket;
    private Thread serverThread;
    private Thread clientThread;

    private ChatSocketHub() {
    }

    public synchronized void start() {
        if (running.get()) {
            return;
        }

        int port = Integer.parseInt(DatabaseConnection.getSetting("chat.port", "9876"));
        try {
            serverSocket = new ServerSocket(port);
            running.set(true);
            serverThread = new Thread(this::acceptClients, "chat-socket-server");
            serverThread.setDaemon(true);
            serverThread.start();
        } catch (IOException serverError) {
            connectAsClient(port);
        }
    }

    public void addListener(IntConsumer listener) {
        listeners.addIfAbsent(listener);
    }

    public void removeListener(IntConsumer listener) {
        listeners.remove(listener);
    }

    /** Publishes a room update to every connected app and to local listeners. */
    public synchronized void publish(int roomId) {
        if (roomId <= 0) {
            throw new IllegalArgumentException("Room id must be positive.");
        }
        publishEvent("MESSAGE " + roomId, roomId);
    }

    /** Notifies connected apps that a user's room list may have changed. */
    public synchronized void publishRoomListChanged() {
        publishEvent("ROOMS", -1);
    }

    private void publishEvent(String event, int roomId) {
        notifyListeners(roomId);

        if (serverSocket != null && !serverSocket.isClosed()) {
            broadcast(event);
        } else if (clientSocket != null && clientSocket.isConnected()) {
            try {
                PrintWriter writer = new PrintWriter(
                        clientSocket.getOutputStream(), true, StandardCharsets.UTF_8);
                writer.println(event);
            } catch (IOException e) {
                System.err.println("Could not publish chat update: " + e.getMessage());
            }
        }
    }

    public synchronized void stop() {
        running.set(false);
        listeners.clear();
        closeQuietly(clientSocket);
        clientSocket = null;
        for (Socket socket : clients) {
            closeQuietly(socket);
        }
        clients.clear();
        closeQuietly(serverSocket);
        serverSocket = null;
        clientThread = null;
        serverThread = null;
    }

    private void connectAsClient(int port) {
        String host = DatabaseConnection.getSetting("chat.host", "127.0.0.1");
        try {
            Socket socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 3000);
            clientSocket = socket;
            running.set(true);
            clientThread = new Thread(() -> readEvents(socket), "chat-socket-client");
            clientThread.setDaemon(true);
            clientThread.start();
        } catch (IOException e) {
            running.set(false);
            System.err.println("Chat socket unavailable: " + e.getMessage());
        }
    }

    private void acceptClients() {
        while (running.get()) {
            try {
                Socket socket = serverSocket.accept();
                clients.add(socket);
                new Thread(() -> readEvents(socket), "chat-socket-client-" + socket.getPort())
                        .start();
            } catch (IOException e) {
                if (running.get()) {
                    System.err.println("Chat socket accept failed: " + e.getMessage());
                }
            }
        }
    }

    private void readEvents(Socket socket) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            String event;
            while ((event = reader.readLine()) != null) {
                int roomId = parseRoomUpdate(event);
                if (roomId != 0) {
                    if (serverSocket != null && !serverSocket.isClosed()) {
                        broadcast(event);
                    }
                    notifyListeners(roomId);
                }
            }
        } catch (IOException e) {
            if (running.get()) {
                System.err.println("Chat socket connection closed: " + e.getMessage());
            }
        } finally {
            clients.remove(socket);
            closeQuietly(socket);
        }
    }

    private void broadcast(String event) {
        for (Socket socket : clients) {
            if (socket.isClosed()) {
                continue;
            }
            try {
                PrintWriter writer = new PrintWriter(
                        socket.getOutputStream(), true, StandardCharsets.UTF_8);
                writer.println(event);
            } catch (IOException e) {
                clients.remove(socket);
                closeQuietly(socket);
            }
        }
    }

    private void notifyListeners(int roomId) {
        for (IntConsumer listener : listeners) {
            listener.accept(roomId);
        }
    }

    private int parseRoomUpdate(String event) {
        if ("ROOMS".equals(event)) {
            return -1;
        }
        if (event == null || !event.startsWith("MESSAGE ")) {
            return 0;
        }
        try {
            int roomId = Integer.parseInt(event.substring("MESSAGE ".length()).trim());
            return roomId > 0 ? roomId : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ignored) {
            // Closing the socket is best-effort.
        }
    }
}

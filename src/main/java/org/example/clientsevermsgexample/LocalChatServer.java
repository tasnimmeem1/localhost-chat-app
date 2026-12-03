package org.example.clientsevermsgexample;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class LocalChatServer implements AutoCloseable {
    private final int port;
    private final Set<PrintWriter> clients = ConcurrentHashMap.newKeySet();
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final ExecutorService clientTasks = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running;
    private ServerSocket serverSocket;

    LocalChatServer(int port) {
        this.port = port;
    }

    int port() {
        return serverSocket == null ? port : serverSocket.getLocalPort();
    }

    void start() throws IOException {
        serverSocket = new ServerSocket();
        serverSocket.setReuseAddress(true);
        serverSocket.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port));
        running = true;
        Thread.ofVirtual().name("local-chat-accept").start(this::acceptClients);
        System.out.println("Local chat server listening on 127.0.0.1:" + port);
    }

    private void acceptClients() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                socket.setTcpNoDelay(true);
                sockets.add(socket);
                clientTasks.submit(() -> handleClient(socket));
            } catch (IOException e) {
                if (running) {
                    System.err.println("Local chat accept failed: " + e.getMessage());
                }
            }
        }
    }

    private void handleClient(Socket socket) {
        PrintWriter output = null;
        try (Socket client = socket;
             BufferedReader input = new BufferedReader(
                     new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter writer = new PrintWriter(
                     new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true)) {
            output = writer;
            clients.add(writer);
            String frame;
            while ((frame = input.readLine()) != null) {
                broadcast(frame);
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Local chat client disconnected: " + e.getMessage());
            }
        } finally {
            if (output != null) {
                clients.remove(output);
            }
            sockets.remove(socket);
        }
    }

    private void broadcast(String frame) {
        for (PrintWriter client : clients) {
            client.println(frame);
            if (client.checkError()) {
                clients.remove(client);
            }
        }
    }

    @Override
    public void close() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
                // The accept loop is being stopped.
            }
        }
        for (Socket socket : sockets) {
            try {
                socket.close();
            } catch (IOException ignored) {
                // The client handler will remove the closed socket.
            }
        }
        clientTasks.shutdownNow();
    }
}

package org.example.clientsevermsgexample;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

final class ChatConnection implements AutoCloseable {
    private final Socket socket = new Socket();
    private final BufferedReader input;
    private final BufferedWriter output;
    private final Consumer<ChatMessage> messageListener;
    private final Consumer<String> statusListener;

    ChatConnection(int port, Consumer<ChatMessage> messageListener, Consumer<String> statusListener)
            throws IOException {
        this.messageListener = messageListener;
        this.statusListener = statusListener;
        socket.connect(new InetSocketAddress("127.0.0.1", port), 2_000);
        input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        output = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        Thread.ofVirtual().name("chat-reader").start(this::readMessages);
    }

    synchronized void send(String sender, String text) throws IOException {
        if (socket.isClosed()) {
            throw new IOException("The connection is closed.");
        }
        output.write(clean(sender));
        output.write('\t');
        output.write(clean(text));
        output.newLine();
        output.flush();
    }

    private void readMessages() {
        try {
            String frame;
            while ((frame = input.readLine()) != null) {
                String[] fields = frame.split("\\t", 2);
                if (fields.length == 2) {
                    messageListener.accept(new ChatMessage(fields[0], fields[1]));
                }
            }
        } catch (IOException e) {
            if (!socket.isClosed()) {
                statusListener.accept("Connection to the local server was interrupted");
            }
        }
    }

    private static String clean(String value) {
        return value.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ');
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // The connection is already closing.
        }
    }
}

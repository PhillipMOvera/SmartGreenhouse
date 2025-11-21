package com.smartfarm.utils;

import com.smartfarm.protocol.Message;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * Wrapper around a Socket to facilitate sending and receiving Messages.
 */
public class SmartFarmSocket implements AutoCloseable {
    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    /**
     * Creates a new SmartFarmSocket wrapper.
     *
     * @param socket The underlying TCP socket.
     * @throws IOException If creating the I/O streams fails.
     */
    public SmartFarmSocket(Socket socket) throws IOException {
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.out = new PrintWriter(socket.getOutputStream(), true);
    }

    /**
     * Sends a message to the remote peer.
     *
     * @param message The message to send.
     */
    public void send(Message message) {
        out.println(message.toString());
    }

    /**
     * Reads a message from the remote peer.
     *
     * @return The received Message, or null if the connection is closed.
     * @throws IOException If an I/O error occurs or the message format is invalid.
     */
    public Message receive() throws IOException {
        String line = in.readLine();
        if (line == null) {
            return null;
        }
        try {
            return Message.fromString(line);
        } catch (IllegalArgumentException e) {
            throw new IOException("Received invalid message format: " + line, e);
        }
    }

    /**
     * Checks if the underlying socket is closed.
     *
     * @return true if the socket is closed, false otherwise.
     */
    public boolean isClosed() {
        return socket.isClosed();
    }

    /**
     * Closes the underlying socket and its streams.
     *
     * @throws IOException If an I/O error occurs while closing.
     */
    @Override
    public void close() throws IOException {
        socket.close();
    }
    
    /**
     * Retrieves the underlying Socket object.
     *
     * @return The raw Socket.
     */
    public Socket getSocket() {
        return socket;
    }
}

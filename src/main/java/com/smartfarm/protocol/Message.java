package com.smartfarm.protocol;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Represents a message in the Smart Farming Protocol.
 * Format: TYPE;KEY1=VAL1,KEY2=VAL2\n
 */
public class Message {
    private MessageType type;
    private Map<String, String> payload;

    public Message(MessageType type) {
        this.type = type;
        this.payload = new HashMap<>();
    }

    public Message(MessageType type, Map<String, String> payload) {
        this.type = type;
        this.payload = payload;
    }

    public MessageType getType() {
        return type;
    }

    public Map<String, String> getPayload() {
        return payload;
    }

    public String get(String key) {
        return payload.get(key);
    }

    public void put(String key, String value) {
        payload.put(key, value);
    }

    /**
     * Serializes the message to a string.
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(type.name());
        if (!payload.isEmpty()) {
            sb.append(";");
            String payloadStr = payload.entrySet().stream()
                    .map(e -> e.getKey() + "=" + e.getValue())
                    .collect(Collectors.joining("|"));
            sb.append(payloadStr);
        }
        return sb.toString();
    }

    /**
     * Deserializes a string to a Message object.
     * @param rawMessage The raw message string (without newline).
     * @return The parsed Message object.
     * @throws IllegalArgumentException if the format is invalid.
     */
    public static Message fromString(String rawMessage) {
        if (rawMessage == null || rawMessage.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty message");
        }

        String[] parts = rawMessage.trim().split(";", 2);
        MessageType type;
        try {
            type = MessageType.valueOf(parts[0]);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid message type: " + parts[0]);
        }

        Message message = new Message(type);

        if (parts.length > 1 && !parts[1].isEmpty()) {
            String[] pairs = parts[1].split("\\|");
            for (String pair : pairs) {
                String[] kv = pair.split("=", 2);
                if (kv.length == 2) {
                    message.put(kv[0].trim(), kv[1].trim());
                }
            }
        }

        return message;
    }
}

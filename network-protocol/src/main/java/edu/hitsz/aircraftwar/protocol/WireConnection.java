package edu.hitsz.aircraftwar.protocol;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;

public final class WireConnection implements AutoCloseable {
    private static final int MAX_LINE_LENGTH = 256 * 1024;
    private static final int MAX_PENDING_MESSAGES = 64;

    private final Socket socket;
    private final BufferedReader reader;
    private final BufferedWriter writer;
    private final ArrayDeque<Message> pending = new ArrayDeque<>();
    private Message latestFrame;
    private boolean finishing;
    private boolean closed;

    public WireConnection(Socket socket) throws IOException {
        this.socket = socket;
        socket.setSoTimeout(Protocol.TIMEOUT_MILLIS);
        socket.setTcpNoDelay(true);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
        new Thread(this::writeLoop, "AircraftWar-SocketWrite").start();
    }

    public Message read() throws IOException {
        StringBuilder line = new StringBuilder();
        int character;
        while ((character = reader.read()) != -1 && character != '\n') {
            if (line.length() == MAX_LINE_LENGTH) {
                throw new IOException("网络消息过长");
            }
            line.append((char) character);
        }
        if (character == -1) {
            throw new EOFException("连接已关闭");
        }
        return Protocol.message(line.toString());
    }

    public synchronized void send(Message message) {
        if (closed || finishing) {
            return;
        }
        if (message.type() == Message.Type.SPECTATE_FRAME) {
            latestFrame = message;
        } else if (pending.size() < MAX_PENDING_MESSAGES) {
            if (message.type() == Message.Type.SPECTATE_STOP || message.type() == Message.Type.FINISH) {
                latestFrame = null;
            }
            pending.add(message);
        } else {
            close();
        }
        notifyAll();
    }

    public synchronized void finish(Message message) {
        send(message);
        latestFrame = null;
        finishing = true;
        notifyAll();
    }

    @Override
    public synchronized void close() {
        if (!closed) {
            closed = true;
            pending.clear();
            latestFrame = null;
            notifyAll();
            try {
                socket.close();
            } catch (IOException ignored) {
                // Socket 的关闭结果不影响连接已经结束的状态。
            }
        }
    }

    private synchronized Message take() throws InterruptedException {
        while (!closed && !finishing && pending.isEmpty() && latestFrame == null) {
            wait();
        }
        if (closed) {
            return null;
        }
        if (!pending.isEmpty()) {
            return pending.remove();
        }
        Message frame = latestFrame;
        latestFrame = null;
        return frame;
    }

    private void writeLoop() {
        try {
            Message next;
            while ((next = take()) != null) {
                String line = Protocol.encode(next);
                if (line.length() > MAX_LINE_LENGTH) {
                    continue;
                }
                writer.write(line);
                writer.write('\n');
                writer.flush();
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (IOException ignored) {
            // 关闭 Socket 会同时唤醒读取线程。
        } finally {
            close();
        }
    }
}

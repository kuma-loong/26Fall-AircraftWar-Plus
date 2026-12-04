package edu.hitsz.aircraftwarplus.network;

import edu.hitsz.aircraftwar.protocol.Message;
import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwar.protocol.WireConnection;

import java.io.IOException;
import java.net.Socket;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public final class MatchClient implements AutoCloseable {
    private final Socket socket = new Socket();
    private final ScheduledExecutorService heartbeats = Executors.newSingleThreadScheduledExecutor();
    private volatile WireConnection wire;
    private volatile boolean closed;

    public void connect(ServerEndpoint endpoint, String difficulty,
                        Consumer<Message> receive, Runnable disconnected) {
        new Thread(() -> listen(endpoint, difficulty, receive, disconnected), "AircraftWar-SocketRead").start();
    }

    private void listen(ServerEndpoint endpoint, String difficulty,
                        Consumer<Message> receive, Runnable disconnected) {
        try {
            socket.connect(endpoint.matchAddress(), 4000);
            try (WireConnection connection = new WireConnection(socket)) {
                wire = connection;
                connection.send(Message.join(difficulty));
                heartbeats.scheduleWithFixedDelay(() -> send(Message.signal(Message.Type.PING)),
                        Protocol.HEARTBEAT_SECONDS, Protocol.HEARTBEAT_SECONDS, TimeUnit.SECONDS);
                while (!closed) {
                    Message message = connection.read();
                    if (message.type() != Message.Type.PONG) {
                        receive.accept(message);
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // 页面根据比赛阶段显示连接失败或对战中断。
        } finally {
            if (!closed) {
                disconnected.run();
            }
            close();
        }
    }

    public void send(Message message) {
        WireConnection connection = wire;
        if (connection != null && !closed) {
            connection.send(message);
        }
    }

    @Override
    public void close() {
        closed = true;
        heartbeats.shutdownNow();
        try {
            socket.close();
        } catch (IOException ignored) {
            // Socket 的关闭结果不影响页面退出。
        }
    }
}

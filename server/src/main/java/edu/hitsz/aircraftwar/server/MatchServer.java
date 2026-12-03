package edu.hitsz.aircraftwar.server;

import edu.hitsz.aircraftwar.protocol.WireConnection;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

final class MatchServer implements AutoCloseable {
    private static final int MAX_CONNECTIONS = 8;
    private final ServerSocket listener;
    private final ExecutorService clients = Executors.newFixedThreadPool(MAX_CONNECTIONS);
    private final Set<Socket> sockets = ConcurrentHashMap.newKeySet();
    private final MatchRoom room = new MatchRoom();

    MatchServer(int port) throws IOException {
        listener = new ServerSocket(port);
    }

    void run() throws IOException {
        while (!listener.isClosed()) {
            Socket socket;
            try {
                socket = listener.accept();
            } catch (SocketException exception) {
                if (listener.isClosed()) {
                    return;
                }
                throw exception;
            }
            if (sockets.size() >= MAX_CONNECTIONS) {
                closeSocket(socket);
                continue;
            }
            sockets.add(socket);
            try {
                clients.execute(() -> listen(socket));
            } catch (RejectedExecutionException exception) {
                sockets.remove(socket);
                closeSocket(socket);
            }
        }
    }

    private void listen(Socket socket) {
        try (WireConnection connection = new WireConnection(socket)) {
            try {
                while (!socket.isClosed()) {
                    room.receive(connection, connection.read());
                }
            } finally {
                room.disconnected(connection);
            }
        } catch (IOException | RuntimeException ignored) {
            // 单个连接关闭、超时或报文格式错误时，服务端继续接受连接。
        } finally {
            sockets.remove(socket);
            closeSocket(socket);
        }
    }

    @Override
    public void close() {
        closeSocket(listener);
        sockets.forEach(MatchServer::closeSocket);
        clients.shutdownNow();
    }

    private static void closeSocket(AutoCloseable socket) {
        try {
            socket.close();
        } catch (Exception ignored) {
            // 服务端继续关闭其余资源。
        }
    }
}

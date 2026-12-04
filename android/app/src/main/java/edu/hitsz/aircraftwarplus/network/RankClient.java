package edu.hitsz.aircraftwarplus.network;

import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwar.protocol.RankEntry;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class RankClient {
    private static final int MAX_RESPONSE_BYTES = 64 * 1024;
    private final ServerEndpoint endpoint;

    public RankClient(ServerEndpoint endpoint) {
        this.endpoint = endpoint;
    }

    public List<RankEntry> list(String difficulty) throws IOException {
        return Protocol.ranks(request("difficulty=" + difficulty, null));
    }

    public void upload(RankEntry score) throws IOException {
        request(null, Protocol.encode(score).getBytes(StandardCharsets.UTF_8));
    }

    private String request(String query, byte[] body) throws IOException {
        HttpURLConnection connection;
        try {
            connection = (HttpURLConnection) endpoint.rankUri(query).toURL().openConnection();
        } catch (URISyntaxException | IllegalArgumentException exception) {
            throw new IOException("排行榜地址无效", exception);
        }
        try {
            connection.setConnectTimeout(4000);
            connection.setReadTimeout(5000);
            connection.setInstanceFollowRedirects(false);
            if (body != null) {
                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(body.length);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (var output = connection.getOutputStream()) {
                    output.write(body);
                }
            }
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("排行榜请求失败");
            }
            try (var input = connection.getInputStream(); var buffer = new ByteArrayOutputStream()) {
                int count;
                byte[] chunk = new byte[4096];
                while ((count = input.read(chunk)) != -1) {
                    if (buffer.size() + count > MAX_RESPONSE_BYTES) {
                        throw new IOException("排行榜响应过长");
                    }
                    buffer.write(chunk, 0, count);
                }
                return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            connection.disconnect();
        }
    }
}

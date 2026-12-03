package edu.hitsz.aircraftwar.protocol;

import com.google.gson.Gson;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

public final class Protocol {
    public static final int VERSION = 1;
    public static final int MATCH_PORT = 8888;
    public static final int RANK_PORT = 8080;
    public static final String SERVICE_TYPE = "_aw26-kuma._tcp";
    public static final String RANK_PATH = "/api/ranks";
    public static final int NAME_LIMIT = 40;
    public static final int TIMEOUT_MILLIS = 15_000;
    public static final int HEARTBEAT_SECONDS = 3;
    private static final Set<String> DIFFICULTIES = Set.of("EASY", "NORMAL", "HARD");
    private static final Gson JSON = new Gson();

    private Protocol() {
    }

    public static boolean validDifficulty(String value) {
        return value != null && DIFFICULTIES.contains(value);
    }

    public static String encode(Object value) {
        return JSON.toJson(value);
    }

    public static Message message(String json) {
        Message message = decode(json, Message.class);
        if (message == null || message.type() == null) {
            throw new IllegalArgumentException("缺少消息类型");
        }
        return message;
    }

    public static <T> T decode(String json, Class<T> type) {
        return JSON.fromJson(json, type);
    }

    public static List<RankEntry> ranks(String json) {
        RankEntry[] entries = decode(json, RankEntry[].class);
        if (entries == null) {
            throw new IllegalArgumentException("缺少排行榜数据");
        }
        return Arrays.asList(entries);
    }
}

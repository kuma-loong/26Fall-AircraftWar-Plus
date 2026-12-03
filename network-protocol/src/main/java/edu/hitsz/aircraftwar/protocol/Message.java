package edu.hitsz.aircraftwar.protocol;

public record Message(Type type, Integer version, String difficulty, Integer score,
                      RoomState room, SceneFrame frame, String reason) {
    public enum Type {
        JOIN, ROOM, READY, START, SCORE, FINISH, RESULT, INTERRUPTED, REJECTED, PING, PONG,
        SPECTATE_REQUEST, SPECTATE_START, SPECTATE_STOP, SPECTATE_FRAME
    }

    public static Message signal(Type type) {
        return new Message(type, null, null, null, null, null, null);
    }

    public static Message join(String difficulty) {
        return new Message(Type.JOIN, Protocol.VERSION, difficulty, null, null, null, null);
    }

    public static Message score(Type type, int score) {
        return new Message(type, null, null, score, null, null, null);
    }

    public static Message room(Type type, RoomState room) {
        return new Message(type, null, null, null, room, null, null);
    }

    public static Message frame(SceneFrame frame) {
        return new Message(Type.SPECTATE_FRAME, null, null, null, null, frame, null);
    }

    public static Message reject(String reason) {
        return new Message(Type.REJECTED, null, null, null, null, null, reason);
    }
}

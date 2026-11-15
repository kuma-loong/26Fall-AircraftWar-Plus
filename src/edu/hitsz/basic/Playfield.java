package edu.hitsz.basic;

/** 游戏使用的逻辑坐标范围。 */
public final class Playfield {
    public static final int DEFAULT_WIDTH = 512;
    public static final int DEFAULT_HEIGHT = 768;

    private static int width = DEFAULT_WIDTH;
    private static int height = DEFAULT_HEIGHT;

    private Playfield() {
    }

    public static synchronized void configure(int width, int height) {
        Playfield.width = Math.max(1, width);
        Playfield.height = Math.max(1, height);
    }

    public static synchronized int getWidth() {
        return width;
    }

    public static synchronized int getHeight() {
        return height;
    }
}

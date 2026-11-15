package edu.hitsz.application;

import edu.hitsz.basic.Playfield;

import javax.swing.SwingUtilities;

/**
 * 程序入口
 * @author hitsz
 */
public class Main {

    public static final int WINDOW_WIDTH = Playfield.DEFAULT_WIDTH;
    public static final int WINDOW_HEIGHT = Playfield.DEFAULT_HEIGHT;

    public static void main(String[] args) {

        System.out.println("Hello Aircraft War");

        SwingUtilities.invokeLater(GameMainFrame::new);
    }
}

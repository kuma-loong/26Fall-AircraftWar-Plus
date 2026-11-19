package edu.hitsz.aircraftwarplus;

import android.app.Activity;
import android.graphics.Insets;
import android.view.View;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import edu.hitsz.dao.GameDifficulty;

final class GameUi {
    private GameUi() {
    }

    static void setContent(Activity activity, View content) {
        activity.getWindow().setDecorFitsSystemWindows(false);
        FrameLayout root = new FrameLayout(activity);
        root.addView(content, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return windowInsets;
        });
        activity.setContentView(root);
    }

    static GameDifficulty parseDifficulty(String name) {
        if (name != null) {
            for (GameDifficulty difficulty : GameDifficulty.values()) {
                if (difficulty.name().equals(name)) {
                    return difficulty;
                }
            }
        }
        return GameDifficulty.NORMAL;
    }
}

package edu.hitsz.aircraftwarplus;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.WindowInsets;
import android.widget.FrameLayout;

import edu.hitsz.dao.GameDifficulty;

final class GameUi {
    private GameUi() {
    }

    @SuppressWarnings("deprecation")
    static FrameLayout createContent(Activity activity) {
        if (Build.VERSION.SDK_INT <= 34) {
            activity.getWindow().setDecorFitsSystemWindows(false);
        }
        FrameLayout root = new FrameLayout(activity);
        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return windowInsets;
        });
        activity.setContentView(root);
        return root;
    }

    static int difficultyLabel(GameDifficulty difficulty) {
        return switch (difficulty) {
            case EASY -> R.string.difficulty_easy;
            case NORMAL -> R.string.difficulty_normal;
            case HARD -> R.string.difficulty_hard;
        };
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

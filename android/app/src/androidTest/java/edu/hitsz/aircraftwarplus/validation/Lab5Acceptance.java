package edu.hitsz.aircraftwarplus.validation;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.accessibility.AccessibilityNodeInfo;

import edu.hitsz.aircraftwarplus.game.BaseGame;
import edu.hitsz.aircraftwarplus.game.SpectatorView;
import edu.hitsz.application.GameEngine;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public final class Lab5Acceptance extends Instrumentation {
    private String mode;
    private static final String APP = "edu.hitsz.aircraftwarplus";

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        mode = arguments.getString("mode");
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        try {
            Activity menu = startActivitySync(new Intent().setClassName(APP, APP + ".menu.MainActivity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            invoke(() -> menu.findViewById(id(menu, "normal")).performClick());
            switch (mode) {
                case "first" -> match(menu, true);
                case "second" -> match(menu, false);
                case "upload" -> single(menu, 4311, true, false);
                case "local" -> single(menu, 4242, false, false);
                case "offline_upload" -> single(menu, 4801, true, true);
                case "read" -> showRank(menu);
                default -> throw new IllegalArgumentException(mode);
            }
            result.putString("stream", "\n通过 " + mode + "\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            result.putString("stream", "\n失败 " + mode + ": " + android.util.Log.getStackTraceString(failure));
            finish(1, result);
        }
    }

    private void match(Activity menu, boolean first) {
        Activity match = open(menu, "open_match", ".match.MatchActivity");
        await(() -> text(match, "match_action", "准备"), "双方准备");
        invoke(() -> match.findViewById(id(match, "match_action")).performClick());
        await(() -> childCount(match, "match_surface") == 1, "双方开局");
        SystemClock.sleep(400);
        if (first) {
            setRound(match, 120, false);
            await(() -> text(match, "match_scores", "对手 270"), "接收对手得分");
            setRound(match, 120, true);
            await(() -> text(match, "match_action", "观战对手"), "阵亡后可以观战");
            invoke(() -> match.findViewById(id(match, "match_action")).performClick());
            await(() -> hasScene(match), "观战画面已渲染");
            checkSpectatorDraws(match);
            invoke(() -> match.findViewById(id(match, "match_exit")).performClick());
            await(() -> text(match, "match_status", "正在等待对手结束"), "退出观战后等待");
            invoke(() -> match.findViewById(id(match, "match_action")).performClick());
            await(() -> hasScene(match), "再次收到观战画面");
            await(() -> text(match, "match_status", "你输了"), "观战转入结算");
        } else {
            await(() -> text(match, "match_scores", "对手 120"), "接收对手得分");
            setRound(match, 270, false);
            await(() -> text(match, "match_scores", "对手 120（已阵亡）"), "观看者阵亡");
            SystemClock.sleep(4200);
            setRound(match, 270, true);
            await(() -> text(match, "match_status", "你赢了"), "胜方结果");
        }
        String scores = first ? "本方 120 · 对手 270" : "本方 270 · 对手 120";
        if (!text(match, "match_final_scores", scores) || text(match, "match_scores", "本方")) {
            throw new AssertionError("最终比分没有显示在结算区");
        }
        saveResult(match, first);
    }

    private void saveResult(Activity match, boolean local) {
        ActivityMonitor monitor = addMonitor(APP + (local
                ? ".rank.LeaderboardActivity" : ".rank.OnlineLeaderboardActivity"), null, false);
        invoke(() -> match.findViewById(id(match, "match_save")).performClick());
        verifySaveButtons();
        await(() -> clickAccessible("取消"), "取消保存");
        await(() -> text(match, "match_save", "保存成绩"), "取消后显示结算");
        invoke(() -> match.findViewById(id(match, "match_save")).performClick());
        await(() -> clickAccessible(local ? "仅保存本地" : "保存并上传"), "打开对战成绩保存入口");
        if (waitForMonitorWithTimeout(monitor, 8000) == null) {
            throw new AssertionError("未打开对战排行榜");
        }
        await(() -> containsAccessible(local ? "120" : "270"), "排行榜显示对战成绩");
    }

    private void checkSpectatorDraws(Activity match) {
        ViewGroup surface = match.findViewById(id(match, "match_surface"));
        View view = onMain(() -> surface.getChildAt(0));
        Field lastFrame;
        try {
            lastFrame = SpectatorView.class.getDeclaredField("frame");
            lastFrame.setAccessible(true);
        } catch (NoSuchFieldException failure) {
            throw new IllegalStateException(failure);
        }
        AtomicInteger frames = new AtomicInteger();
        AtomicReference<Object> previous = new AtomicReference<>();
        ViewTreeObserver.OnDrawListener observer = () -> {
            try {
                Object current = lastFrame.get(view);
                if (current != null && previous.getAndSet(current) != current) {
                    frames.incrementAndGet();
                }
            } catch (IllegalAccessException failure) {
                throw new IllegalStateException(failure);
            }
        };
        invoke(() -> view.getViewTreeObserver().addOnDrawListener(observer));
        SystemClock.sleep(1000);
        invoke(() -> view.getViewTreeObserver().removeOnDrawListener(observer));
        Bundle report = new Bundle();
        report.putString("stream", "\n观战一秒绘制 " + frames.get() + " 帧新画面\n");
        sendStatus(0, report);
        if (frames.get() < 14) {
            throw new AssertionError("观战画面更新未达到每秒 14 帧");
        }
    }

    private void single(Activity menu, int score, boolean upload, boolean offline) {
        Activity game = open(menu, "start_game", ".game.GameActivity");
        SystemClock.sleep(500);
        setRound(game, score, true);
        await(() -> text(game, "game_result_save", "保存成绩"), "单机结算");
        ActivityMonitor monitor = addMonitor(APP + (upload
                ? ".rank.OnlineLeaderboardActivity" : ".rank.LeaderboardActivity"), null, false);
        invoke(() -> game.findViewById(id(game, "game_result_save")).performClick());
        verifySaveButtons();
        String choice = upload ? "保存并上传" : "仅保存本地";
        await(() -> clickAccessible(choice), "单机结算按钮 " + choice);
        Activity rank = waitForMonitorWithTimeout(monitor, 8000);
        if (rank == null) {
            throw new AssertionError("未打开排行榜");
        }
        if (offline) {
            await(() -> containsAccessible("成绩已保存到本地，上传失败"), "上传失败时保留本地成绩");
        } else {
            await(() -> containsAccessible(String.valueOf(score)), "榜单可见成绩 " + score);
        }
        if (upload) {
            invoke(rank::finish);
            open(menu, "open_leaderboard", ".rank.LeaderboardActivity");
            await(() -> containsAccessible(String.valueOf(score)), "保存并上传也写入本地榜单");
        }
    }

    private void verifySaveButtons() {
        await(() -> buttonLeft("保存并上传") >= 0, "成绩保存弹窗");
        int cancel = buttonLeft("取消");
        int local = buttonLeft("仅保存本地");
        int upload = buttonLeft("保存并上传");
        if (cancel < 0 || local <= cancel || upload <= local) {
            throw new AssertionError("保存按钮必须由左至右排列为取消、仅保存本地、保存并上传");
        }
    }

    private int buttonLeft(String label) {
        for (AccessibilityNodeInfo node : accessible(label)) {
            if (node.isClickable() && label.contentEquals(node.getText()) && node.isVisibleToUser()) {
                Rect bounds = new Rect();
                node.getBoundsInScreen(bounds);
                return bounds.left;
            }
        }
        return -1;
    }

    private void showRank(Activity menu) {
        open(menu, "open_online_leaderboard", ".rank.OnlineLeaderboardActivity");
        await(() -> containsAccessible("4311"), "另一设备看到上传成绩");
    }

    private Activity open(Activity activity, String button, String target) {
        ActivityMonitor monitor = addMonitor(APP + target, null, false);
        invoke(() -> activity.findViewById(id(activity, button)).performClick());
        Activity opened = waitForMonitorWithTimeout(monitor, 8000);
        if (opened == null) {
            throw new AssertionError("页面未打开 " + target);
        }
        return opened;
    }

    private void setRound(Activity activity, int score, boolean finished) {
        invoke(() -> {
            try {
                // 控制分数和阵亡时机，让两台模拟器稳定覆盖实时更新和观战。
                BaseGame game = findGame(activity.getWindow().getDecorView());
                if (game == null) {
                    throw new AssertionError("游戏画面未就绪");
                }
                Field engineField = BaseGame.class.getDeclaredField("engine");
                engineField.setAccessible(true);
                GameEngine engine = (GameEngine) engineField.get(game);
                engine.getHeroAircraft().setShootStrategy(null);
                if (!finished) {
                    engine.getHeroAircraft().setLocation(-1000, 0);
                }
                Field scoreField = GameEngine.class.getDeclaredField("score");
                scoreField.setAccessible(true);
                scoreField.setInt(engine, score);
                if (finished) {
                    engine.getHeroAircraft().decreaseHp(Integer.MAX_VALUE);
                }
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private BaseGame findGame(View view) {
        if (view instanceof BaseGame game) {
            return game;
        }
        if (view instanceof ViewGroup group) {
            for (int index = 0; index < group.getChildCount(); index++) {
                BaseGame found = findGame(group.getChildAt(index));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private int id(Activity activity, String name) {
        return activity.getResources().getIdentifier(name, "id", APP);
    }

    private boolean text(Activity activity, String name, String expected) {
        return onMain(() -> {
            TextView view = activity.findViewById(id(activity, name));
            return view != null && view.isShown() && view.getText().toString().contains(expected);
        });
    }

    private int childCount(Activity activity, String name) {
        return onMain(() -> ((ViewGroup) activity.findViewById(id(activity, name))).getChildCount());
    }

    private boolean hasScene(Activity activity) {
        return onMain(() -> {
            ViewGroup surface = activity.findViewById(id(activity, "match_surface"));
            View view = surface.getChildAt(0);
            return view != null && view.isShown() && "对手实时画面".contentEquals(
                    view.getContentDescription() == null ? "" : view.getContentDescription());
        });
    }

    private boolean clickAccessible(String text) {
        for (AccessibilityNodeInfo entry : accessible(text)) {
            if (entry.isClickable()) {
                return entry.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            }
        }
        return false;
    }

    private boolean containsAccessible(String text) {
        return !accessible(text).isEmpty();
    }

    private List<AccessibilityNodeInfo> accessible(String text) {
        AccessibilityNodeInfo root = getUiAutomation().getRootInActiveWindow();
        return root == null ? List.of() : root.findAccessibilityNodeInfosByText(text);
    }

    private static void await(Supplier<Boolean> check, String description) {
        long end = SystemClock.uptimeMillis() + 12000;
        do {
            if (check.get()) {
                return;
            }
            SystemClock.sleep(90);
        } while (SystemClock.uptimeMillis() < end);
        throw new AssertionError(description);
    }

    private void invoke(Runnable runner) {
        onMain(() -> {
            runner.run();
            return null;
        });
    }

    private <T> T onMain(Supplier<T> supplier) {
        AtomicReference<T> value = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        runOnMainSync(() -> {
            try {
                value.set(supplier.get());
            } catch (Throwable failure) {
                error.set(failure);
            }
        });
        if (error.get() != null) {
            throw new IllegalStateException(error.get());
        }
        return value.get();
    }
}

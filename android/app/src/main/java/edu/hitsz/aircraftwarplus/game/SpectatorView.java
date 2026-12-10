package edu.hitsz.aircraftwarplus.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

import edu.hitsz.aircraftwar.protocol.SceneFrame;
import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.dao.GameDifficulty;

@SuppressLint("ViewConstructor")
public final class SpectatorView extends View {
    private final GameRenderer renderer;
    private SceneFrame frame;

    public SpectatorView(Context context, GameDifficulty difficulty) {
        super(context);
        renderer = new GameRenderer(getResources(), difficulty);
        setContentDescription(context.getString(R.string.spectate_loading));
    }

    public void showFrame(SceneFrame next) {
        if (next != null && next.poses() != null) {
            if (frame == null) {
                setContentDescription(getContext().getString(R.string.spectating));
            }
            frame = next;
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (frame == null) {
            canvas.drawColor(Color.BLACK);
        } else {
            renderer.draw(canvas, frame);
        }
    }
}

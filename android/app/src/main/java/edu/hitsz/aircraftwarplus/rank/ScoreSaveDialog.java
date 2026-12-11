package edu.hitsz.aircraftwarplus.rank;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;

import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.application.mode.GameOverInfo;

import java.util.function.Consumer;

public final class ScoreSaveDialog {
    private ScoreSaveDialog() {
    }

    public static AlertDialog show(Activity activity, GameOverInfo result,
                                   Consumer<String> saveLocal, Consumer<String> saveAndUpload) {
        View content = activity.getLayoutInflater().inflate(R.layout.dialog_save_score, null);
        EditText name = content.findViewById(R.id.save_player_name);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Protocol.NAME_LIMIT)});
        TextView score = content.findViewById(R.id.save_final_score);
        score.setText(activity.getString(R.string.final_score, result.score()));
        AlertDialog dialog = new AlertDialog.Builder(activity).create();
        dialog.setView(content, 0, 0, 0, 0);
        content.findViewById(R.id.cancel_save_score).setOnClickListener(view -> dialog.dismiss());
        content.findViewById(R.id.save_score_local).setOnClickListener(view -> {
            dialog.dismiss();
            saveLocal.accept(playerName(name));
        });
        content.findViewById(R.id.save_and_upload_score).setOnClickListener(view -> {
            dialog.dismiss();
            saveAndUpload.accept(playerName(name));
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            float density = activity.getResources().getDisplayMetrics().density;
            int screenWidth = activity.getWindowManager().getCurrentWindowMetrics().getBounds().width();
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setLayout(Math.min(screenWidth - Math.round(24 * density), Math.round(460 * density)),
                    WindowManager.LayoutParams.WRAP_CONTENT);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        }
        return dialog;
    }

    private static String playerName(EditText field) {
        String name = field.getText().toString().trim();
        return name.isEmpty() ? field.getContext().getString(R.string.default_player_name) : name;
    }
}

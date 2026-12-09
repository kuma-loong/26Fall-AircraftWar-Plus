package edu.hitsz.aircraftwarplus.rank;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.FrameLayout;

import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.application.mode.GameOverInfo;

import java.util.function.Consumer;

public final class ScoreSaveDialog {
    private ScoreSaveDialog() {
    }

    public static AlertDialog.Builder create(Activity activity, GameOverInfo result,
                                             Consumer<String> saveLocal, Consumer<String> upload) {
        EditText name = new EditText(activity);
        name.setSingleLine();
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        name.setFilters(new InputFilter[]{new InputFilter.LengthFilter(Protocol.NAME_LIMIT)});
        name.setHint(R.string.player_name);

        FrameLayout form = new FrameLayout(activity);
        int padding = Math.round(24 * activity.getResources().getDisplayMetrics().density);
        form.setPadding(padding, 0, padding, 0);
        form.addView(name, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT));

        return new AlertDialog.Builder(activity)
                .setMessage(activity.getString(R.string.final_score, result.score()))
                .setView(form)
                .setPositiveButton(R.string.save_score, (dialog, which) -> saveLocal.accept(playerName(name)))
                .setNeutralButton(R.string.upload_score, (dialog, which) -> upload.accept(playerName(name)));
    }

    private static String playerName(EditText field) {
        String name = field.getText().toString().trim();
        return name.isEmpty() ? field.getContext().getString(R.string.default_player_name) : name;
    }
}

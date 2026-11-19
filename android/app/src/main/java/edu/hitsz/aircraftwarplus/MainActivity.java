package edu.hitsz.aircraftwarplus;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.Switch;

import edu.hitsz.dao.GameDifficulty;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        View menu = getLayoutInflater().inflate(R.layout.activity_main, null);
        GameUi.setContent(this, menu);

        GamePreferences preferences = new GamePreferences(this);
        RadioGroup difficulties = menu.findViewById(R.id.difficulties);
        difficulties.check(switch (preferences.getDifficulty()) {
            case EASY -> R.id.easy;
            case NORMAL -> R.id.normal;
            case HARD -> R.id.hard;
        });
        difficulties.setOnCheckedChangeListener((group, selected) ->
                preferences.setDifficulty(selectedDifficulty(selected)));

        Switch music = menu.findViewById(R.id.music);
        music.setChecked(preferences.isMusicEnabled());
        music.setOnCheckedChangeListener((button, checked) -> preferences.setMusicEnabled(checked));

        menu.findViewById(R.id.start_game).setOnClickListener(view ->
                startActivity(GameActivity.intent(this, selectedDifficulty(difficulties.getCheckedRadioButtonId()))));
    }

    private GameDifficulty selectedDifficulty(int checkedId) {
        if (checkedId == R.id.easy) {
            return GameDifficulty.EASY;
        }
        if (checkedId == R.id.hard) {
            return GameDifficulty.HARD;
        }
        return GameDifficulty.NORMAL;
    }
}

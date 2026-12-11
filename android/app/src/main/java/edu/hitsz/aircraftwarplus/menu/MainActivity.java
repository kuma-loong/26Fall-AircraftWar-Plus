package edu.hitsz.aircraftwarplus.menu;

import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.Switch;

import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.aircraftwarplus.game.GameActivity;
import edu.hitsz.aircraftwarplus.match.MatchActivity;
import edu.hitsz.aircraftwarplus.rank.LeaderboardActivity;
import edu.hitsz.aircraftwarplus.rank.OnlineLeaderboardActivity;
import edu.hitsz.aircraftwarplus.settings.GamePreferences;
import edu.hitsz.aircraftwarplus.ui.GameUi;
import edu.hitsz.dao.GameDifficulty;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ViewGroup menu = GameUi.createContent(this);
        getLayoutInflater().inflate(R.layout.activity_main, menu, true);
        menu.findViewById(R.id.menu_banner).setClipToOutline(true);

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
        menu.findViewById(R.id.open_match).setOnClickListener(view ->
                startActivity(MatchActivity.intent(this, selectedDifficulty(difficulties.getCheckedRadioButtonId()))));
        menu.findViewById(R.id.open_online_leaderboard).setOnClickListener(view ->
                startActivity(OnlineLeaderboardActivity.intent(this, selectedDifficulty(difficulties.getCheckedRadioButtonId()))));
        menu.findViewById(R.id.open_leaderboard).setOnClickListener(view ->
                startActivity(LeaderboardActivity.intent(this, selectedDifficulty(difficulties.getCheckedRadioButtonId()))));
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

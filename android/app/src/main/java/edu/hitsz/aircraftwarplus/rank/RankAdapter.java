package edu.hitsz.aircraftwarplus.rank;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import edu.hitsz.aircraftwarplus.R;
import edu.hitsz.dao.ScoreRecord;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

final class RankAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final Consumer<ScoreRecord> onDelete;
    private List<ScoreRecord> records = Collections.emptyList();

    RankAdapter(LayoutInflater inflater, Consumer<ScoreRecord> onDelete) {
        this.inflater = inflater;
        this.onDelete = onDelete;
    }

    void show(List<ScoreRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return records.size();
    }

    @Override
    public ScoreRecord getItem(int position) {
        return records.get(position);
    }

    @Override
    public long getItemId(int position) {
        return onDelete == null ? position : SqliteScoreRecordDao.idOf(getItem(position));
    }

    @Override
    public boolean hasStableIds() {
        return onDelete != null;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView;
        if (row == null) {
            row = inflater.inflate(R.layout.rank_row, parent, false);
            row.setTag(new Row(row.findViewById(R.id.rank_number), row.findViewById(R.id.rank_name),
                    row.findViewById(R.id.rank_time), row.findViewById(R.id.rank_score),
                    row.findViewById(R.id.rank_delete)));
        }
        Row views = (Row) row.getTag();
        ScoreRecord record = getItem(position);
        views.number().setText(String.format(Locale.getDefault(), "%d", position + 1));
        views.name().setText(record.getPlayerName());
        views.name().setTypeface(position == 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        views.time().setText(record.formatRecordTime());
        views.score().setText(String.format(Locale.getDefault(), "%d", record.getScore()));
        views.delete().setVisibility(onDelete == null ? View.GONE : View.VISIBLE);
        if (onDelete != null) {
            views.delete().setContentDescription(parent.getContext().getString(
                    R.string.delete_named_score, record.getPlayerName()));
            views.delete().setOnClickListener(view -> onDelete.accept(record));
        }
        return row;
    }

    private record Row(TextView number, TextView name, TextView time, TextView score, Button delete) {
    }
}

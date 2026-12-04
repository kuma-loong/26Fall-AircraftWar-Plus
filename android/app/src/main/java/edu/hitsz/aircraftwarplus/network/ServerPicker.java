package edu.hitsz.aircraftwarplus.network;

import android.app.Activity;
import android.app.AlertDialog;

import edu.hitsz.aircraftwar.protocol.Protocol;
import edu.hitsz.aircraftwarplus.BuildConfig;
import edu.hitsz.aircraftwarplus.R;

import java.util.List;
import java.util.function.Consumer;

public final class ServerPicker implements AutoCloseable {
    private final Activity activity;
    private LanDiscovery discovery;
    private AlertDialog choices;

    public ServerPicker(Activity activity) {
        this.activity = activity;
    }

    public void select(Consumer<ServerEndpoint> selected, Runnable unavailable) {
        close();
        if (!BuildConfig.SERVER_HOST.isBlank()) {
            selected.accept(new ServerEndpoint(BuildConfig.SERVER_HOST, BuildConfig.SERVER_HOST,
                    Protocol.MATCH_PORT, BuildConfig.RANK_SCHEME, BuildConfig.RANK_PORT));
            return;
        }
        discovery = new LanDiscovery(activity, endpoints -> show(endpoints, selected, unavailable));
        discovery.start();
    }

    private void show(List<ServerEndpoint> endpoints, Consumer<ServerEndpoint> selected, Runnable unavailable) {
        if (endpoints.isEmpty()) {
            unavailable.run();
        } else if (endpoints.size() == 1) {
            selected.accept(endpoints.get(0));
        } else {
            String[] names = endpoints.stream().map(ServerEndpoint::name).toArray(String[]::new);
            choices = new AlertDialog.Builder(activity).setTitle(R.string.select_server)
                    .setItems(names, (dialog, position) -> selected.accept(endpoints.get(position)))
                    .setOnCancelListener(dialog -> unavailable.run())
                    .show();
        }
    }

    @Override
    public void close() {
        if (discovery != null) {
            discovery.close();
            discovery = null;
        }
        if (choices != null) {
            choices.dismiss();
            choices = null;
        }
    }
}

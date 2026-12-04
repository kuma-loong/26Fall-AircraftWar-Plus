package edu.hitsz.aircraftwarplus.network;

import android.content.Context;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import edu.hitsz.aircraftwar.protocol.Protocol;

import java.net.InetAddress;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@SuppressWarnings("deprecation")
final class LanDiscovery implements AutoCloseable {
    private static final int SCAN_MILLIS = 4000;
    private final NsdManager manager;
    private final WifiManager wifi;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ArrayDeque<NsdServiceInfo> candidates = new ArrayDeque<>();
    private final Map<String, ServerEndpoint> endpoints = new LinkedHashMap<>();
    private final Consumer<List<ServerEndpoint>> onComplete;
    private final Runnable timeout = this::deliver;
    private WifiManager.MulticastLock multicast;
    private boolean resolving;
    private boolean closed;

    private final NsdManager.DiscoveryListener discovery = new NsdManager.DiscoveryListener() {
        @Override
        public void onDiscoveryStarted(String type) {
        }

        @Override
        public void onDiscoveryStopped(String type) {
        }

        @Override
        public void onStartDiscoveryFailed(String type, int error) {
            main.post(LanDiscovery.this::deliver);
        }

        @Override
        public void onStopDiscoveryFailed(String type, int error) {
        }

        @Override
        public void onServiceFound(NsdServiceInfo service) {
            main.post(() -> {
                if (!closed) {
                    candidates.add(service);
                    resolveNext();
                }
            });
        }

        @Override
        public void onServiceLost(NsdServiceInfo service) {
            main.post(() -> endpoints.remove(service.getServiceName()));
        }
    };

    LanDiscovery(Context context, Consumer<List<ServerEndpoint>> onComplete) {
        manager = context.getSystemService(NsdManager.class);
        wifi = context.getApplicationContext().getSystemService(WifiManager.class);
        this.onComplete = onComplete;
    }

    void start() {
        if (manager == null) {
            deliver();
            return;
        }
        if (Build.VERSION.SDK_INT <= 32 && wifi != null && wifi.isWifiEnabled()) {
            multicast = wifi.createMulticastLock("AircraftWar");
            multicast.acquire();
        }
        try {
            manager.discoverServices(Protocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discovery);
            main.postDelayed(timeout, SCAN_MILLIS);
        } catch (IllegalArgumentException | IllegalStateException | SecurityException exception) {
            deliver();
        }
    }

    private void resolveNext() {
        if (closed || resolving || candidates.isEmpty()) {
            return;
        }
        NsdServiceInfo candidate = candidates.remove();
        resolving = true;
        try {
            manager.resolveService(candidate, new NsdManager.ResolveListener() {
                @Override
                public void onResolveFailed(NsdServiceInfo service, int error) {
                    main.post(() -> resolved(null));
                }

                @Override
                public void onServiceResolved(NsdServiceInfo service) {
                    main.post(() -> resolved(service));
                }
            });
        } catch (IllegalArgumentException | IllegalStateException | SecurityException exception) {
            resolved(null);
        }
    }

    private void resolved(NsdServiceInfo service) {
        resolving = false;
        if (closed) {
            return;
        }
        if (service != null) {
            InetAddress address = service.getHost();
            if (address != null && service.getPort() > 0) {
                String name = service.getServiceName();
                endpoints.put(name, new ServerEndpoint(name, address.getHostAddress(),
                        service.getPort(), "http", Protocol.RANK_PORT));
            }
        }
        resolveNext();
    }

    private void deliver() {
        if (!closed) {
            close();
            onComplete.accept(List.copyOf(endpoints.values()));
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        main.removeCallbacks(timeout);
        if (manager != null) {
            try {
                manager.stopServiceDiscovery(discovery);
            } catch (IllegalArgumentException | IllegalStateException | SecurityException ignored) {
                // 搜索可能已经终止。
            }
        }
        if (multicast != null) {
            multicast.release();
            multicast = null;
        }
    }
}

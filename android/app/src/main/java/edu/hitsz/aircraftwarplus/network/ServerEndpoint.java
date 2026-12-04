package edu.hitsz.aircraftwarplus.network;

import edu.hitsz.aircraftwar.protocol.Protocol;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;

public record ServerEndpoint(String name, String host, int matchPort, String rankScheme, int rankPort) {
    public InetSocketAddress matchAddress() {
        return new InetSocketAddress(host, matchPort);
    }

    public URI rankUri(String query) throws URISyntaxException {
        return new URI(rankScheme, null, host, rankPort, Protocol.RANK_PATH, query, null);
    }
}

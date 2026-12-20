package com.birunet.vpn;

import android.content.Context;
import android.util.Base64;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Free public VPN servers from VPN Gate (University of Tsukuba).
 * API format: CSV, OpenVPN config base64 encoded in the last column.
 */
public final class VpnGate {

    private static final String[] API_URLS = {
            "https://www.vpngate.net/api/iphone/",
            "http://www.vpngate.net/api/iphone/"
    };
    private static final String CACHE = "vpngate_servers.csv";

    public static final class Server {
        public String host, ip, countryLong, countryShort, configB64;
        public long score, speed, sessions;
        public int ping;          // ms, as measured by VPN Gate (-1 unknown)
        public int rtt = -1;      // ms, measured from this phone (-1 unknown)
        public String proto = "udp";
        public int port = 1194;

        public String config() {
            return new String(Base64.decode(configB64, Base64.DEFAULT), StandardCharsets.UTF_8);
        }

        public double mbps() {
            return speed / 1_000_000.0;
        }

        /** Lower is better: our own latency if measured, otherwise VPN Gate's. */
        public int effectivePing() {
            if (rtt >= 0) return rtt;
            return ping >= 0 ? ping + 120 : 999;
        }
    }

    public static final class Country {
        public final String code, name;
        public final List<Server> servers = new ArrayList<>();

        Country(String code, String name) {
            this.code = code;
            this.name = name;
        }

        public Server best() {
            return servers.isEmpty() ? null : servers.get(0);
        }
    }

    private VpnGate() {
    }

    /** Downloads the list (and caches it). Falls back to the cache on failure. */
    public static List<Server> load(Context c, boolean forceNetwork) {
        File cache = new File(c.getFilesDir(), CACHE);
        String csv = null;
        if (forceNetwork || !cache.exists() || System.currentTimeMillis() - cache.lastModified() > 3 * 3600_000L) {
            for (String u : API_URLS) {
                try {
                    csv = download(u);
                    if (csv != null && csv.contains("#HostName")) {
                        try (FileOutputStream fo = new FileOutputStream(cache)) {
                            fo.write(csv.getBytes(StandardCharsets.UTF_8));
                        }
                        break;
                    }
                    csv = null;
                } catch (Exception ignored) {
                    csv = null;
                }
            }
        }
        if (csv == null && cache.exists()) {
            try (FileInputStream fi = new FileInputStream(cache)) {
                csv = readAll(fi);
            } catch (Exception ignored) {
            }
        }
        return csv == null ? new ArrayList<>() : parse(csv);
    }

    private static String download(String u) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(u).openConnection();
        con.setConnectTimeout(12000);
        con.setReadTimeout(25000);
        con.setRequestProperty("User-Agent", "BiruNetVPN/1.0");
        try {
            if (con.getResponseCode() != 200) return null;
            try (InputStream in = con.getInputStream()) {
                return readAll(in);
            }
        } finally {
            con.disconnect();
        }
    }

    private static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
        return new String(bo.toByteArray(), StandardCharsets.UTF_8);
    }

    static List<Server> parse(String csv) {
        List<Server> out = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new StringReader(csv))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("*") || line.startsWith("#")) continue;
                String[] p = line.split(",", -1);
                if (p.length < 15) continue;
                try {
                    Server s = new Server();
                    s.host = p[0];
                    s.ip = p[1];
                    s.score = parseLong(p[2]);
                    s.ping = (int) parseLongOr(p[3], -1);
                    s.speed = parseLong(p[4]);
                    s.countryLong = p[5];
                    s.countryShort = p[6].toUpperCase(Locale.ROOT);
                    s.sessions = parseLong(p[7]);
                    s.configB64 = p[p.length - 1];
                    if (s.configB64.length() < 100 || s.countryShort.length() != 2) continue;
                    readRemote(s);
                    out.add(s);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    private static void readRemote(Server s) {
        try (BufferedReader br = new BufferedReader(new StringReader(s.config()))) {
            String l;
            while ((l = br.readLine()) != null) {
                l = l.trim();
                if (l.startsWith("proto ")) {
                    s.proto = l.substring(6).trim().toLowerCase(Locale.ROOT);
                } else if (l.startsWith("remote ")) {
                    String[] r = l.split("\\s+");
                    if (r.length >= 3) s.port = Integer.parseInt(r[2]);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static long parseLong(String v) {
        return parseLongOr(v, 0);
    }

    private static long parseLongOr(String v, long def) {
        try {
            return Long.parseLong(v.trim());
        } catch (Exception e) {
            return def;
        }
    }

    /** Groups by country, servers sorted best first (speed, ping, load). */
    public static List<Country> byCountry(List<Server> servers) {
        Map<String, Country> map = new LinkedHashMap<>();
        for (Server s : servers) {
            Country c = map.get(s.countryShort);
            if (c == null) {
                c = new Country(s.countryShort, s.countryLong);
                map.put(s.countryShort, c);
            }
            c.servers.add(s);
        }
        List<Country> list = new ArrayList<>(map.values());
        for (Country c : list) Collections.sort(c.servers, VpnGate::compareQuality);
        Collections.sort(list, (a, b) -> a.name.compareToIgnoreCase(b.name));
        return list;
    }

    /** Quality ranking: favour fast, low-ping, lightly loaded servers. */
    public static int compareQuality(Server a, Server b) {
        return Double.compare(quality(b), quality(a));
    }

    private static double quality(Server s) {
        double mbps = Math.min(s.mbps(), 300);
        double ping = s.effectivePing();
        double load = Math.min(s.sessions, 300);
        return mbps * 2.0 - ping * 0.35 - load * 0.15 + Math.log10(Math.max(1, s.score));
    }

    /**
     * Measures TCP connect time from this phone to the candidates (in parallel)
     * and returns them sorted fastest first. UDP servers keep their estimate.
     */
    public static List<Server> rankByLatency(List<Server> candidates, int max) {
        List<Server> top = new ArrayList<>(candidates.subList(0, Math.min(max, candidates.size())));
        ExecutorService ex = Executors.newFixedThreadPool(Math.max(1, top.size()));
        Map<Server, Future<Integer>> fut = new HashMap<>();
        for (Server s : top) {
            fut.put(s, ex.submit(() -> tcpPing(s.ip, s.port)));
        }
        for (Server s : top) {
            try {
                Integer r = fut.get(s).get(2500, TimeUnit.MILLISECONDS);
                if (r != null && r >= 0) s.rtt = r;
                else if ("tcp".equals(s.proto)) s.rtt = 5000; // unreachable over TCP
            } catch (Exception e) {
                if ("tcp".equals(s.proto)) s.rtt = 5000;
            }
        }
        ex.shutdownNow();
        Collections.sort(top, VpnGate::compareQuality);
        return top;
    }

    private static int tcpPing(String ip, int port) {
        long t = System.nanoTime();
        try (Socket so = new Socket()) {
            so.connect(new InetSocketAddress(ip, port), 2000);
            return (int) ((System.nanoTime() - t) / 1_000_000);
        } catch (Exception e) {
            return -1;
        }
    }

    public static String flag(String cc) {
        if (cc == null || cc.length() != 2) return "🌐";
        int a = Character.codePointAt(cc.toUpperCase(Locale.ROOT), 0) - 'A' + 0x1F1E6;
        int b = Character.codePointAt(cc.toUpperCase(Locale.ROOT), 1) - 'A' + 0x1F1E6;
        return new String(Character.toChars(a)) + new String(Character.toChars(b));
    }

    public static String speedText(double mbps) {
        return String.format(Locale.US, "%.0f Mbps", mbps);
    }
}

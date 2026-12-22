package pro.sketchware.mcp;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Automatic public tunnel for the MCP server — one tap, no commands,
 * no IP editing, no account.
 *
 * Primary provider: bore.pub (https://github.com/ekzhang/bore). The bore
 * protocol is null-delimited JSON over TCP 7835: the client sends
 * {"Hello":0} and the server assigns a public port; each incoming
 * connection is announced as {"Connection":"<uuid>"} and accepted on a
 * fresh TCP connection with {"Accept":"<uuid>"}, after which bytes are
 * proxied raw. Public address: http://bore.pub:<port>.
 *
 * Fallback provider: localtunnel.me. GET https://localtunnel.me/?new
 * returns a public https://<id>.loca.lt URL plus a TCP port; the client
 * keeps a small pool of sockets to that port and proxies each to the
 * local MCP server.
 *
 * The tunnel only runs after the user's explicit tap in McpActivity and
 * stops instantly (with the MCP token) on stop.
 */
public final class ForgeTunnel {

    public enum State { OFF, CONNECTING, CONNECTED, ERROR }

    public interface Listener {
        void onTunnelChanged();
    }

    private static ForgeTunnel instance;

    private volatile State state = State.OFF;
    private volatile String publicUrl = "";
    private volatile String provider = "";
    private volatile String error = "";
    private volatile boolean stopping;
    private int localPort;
    private Socket control;
    private final List<Socket> proxies = new CopyOnWriteArrayList<>();
    private Listener listener;

    private ForgeTunnel() {}

    public static synchronized ForgeTunnel get() {
        if (instance == null) instance = new ForgeTunnel();
        return instance;
    }

    public State state() { return state; }
    public String publicUrl() { return publicUrl; }
    public String provider() { return provider; }
    public String error() { return error; }
    public boolean isConnected() { return state == State.CONNECTED; }

    public void setListener(Listener l) { listener = l; }

    private void notifyChanged() {
        Listener l = listener;
        if (l != null) l.onTunnelChanged();
    }

    private void setState(State s) {
        state = s;
        notifyChanged();
    }

    public synchronized void start(int localPort) {
        if (state == State.CONNECTING || state == State.CONNECTED) return;
        this.localPort = localPort;
        stopping = false;
        publicUrl = "";
        provider = "";
        error = "";
        setState(State.CONNECTING);
        Thread t = new Thread(this::run, "forge-tunnel");
        t.setDaemon(true);
        t.start();
    }

    public synchronized void stop() {
        stopping = true;
        closeQuietly(control);
        control = null;
        for (Socket s : new ArrayList<>(proxies)) closeQuietly(s);
        proxies.clear();
        publicUrl = "";
        provider = "";
        error = "";
        setState(State.OFF);
    }

    private void run() {
        String boreError;
        try {
            runBore();
            return; // bore ran until stopped/disconnected
        } catch (Exception e) {
            boreError = String.valueOf(e.getMessage());
        }
        if (stopping) return;
        // Automatic fallback: localtunnel, also account-free.
        try {
            runLocaltunnel();
            return;
        } catch (Exception e) {
            if (stopping) return;
            error = "bore.pub: " + boreError + " | localtunnel: " + e.getMessage();
            publicUrl = "";
            provider = "";
            setState(State.ERROR);
        }
    }

    // ---------- bore.pub ----------

    private void runBore() throws Exception {
        Socket ctrl = new Socket();
        ctrl.setKeepAlive(true);
        ctrl.connect(new InetSocketAddress("bore.pub", 7835), 15000);
        control = ctrl;
        OutputStream out = ctrl.getOutputStream();
        out.write("{\"Hello\":0}\0".getBytes(StandardCharsets.UTF_8));
        out.flush();
        InputStream in = ctrl.getInputStream();
        JSONObject hello = readFrame(in);
        if (hello.has("Challenge")) {
            throw new Exception("bore server requires a secret");
        }
        int remotePort = hello.optInt("Hello", 0);
        if (remotePort <= 0) throw new Exception("bore assigned no port: " + hello);
        provider = "bore.pub";
        publicUrl = "http://bore.pub:" + remotePort;
        setState(State.CONNECTED);
        // Control loop: announce each incoming public connection.
        while (!stopping) {
            JSONObject msg = readFrame(in);
            String uuid = msg.optString("Connection", "");
            if (!uuid.isEmpty()) {
                Thread t = new Thread(() -> acceptBore(uuid), "forge-tunnel-conn");
                t.setDaemon(true);
                t.start();
            }
        }
    }

    private void acceptBore(String uuid) {
        Socket remote = null;
        Socket local = null;
        try {
            remote = new Socket();
            remote.connect(new InetSocketAddress("bore.pub", 7835), 15000);
            proxies.add(remote);
            OutputStream out = remote.getOutputStream();
            out.write(("{\"Accept\":\"" + uuid + "\"}\0").getBytes(StandardCharsets.UTF_8));
            out.flush();
            local = connectLocal();
            proxies.add(local);
            proxy(remote, local);
        } catch (Exception ignored) {
        } finally {
            proxies.remove(remote);
            proxies.remove(local);
            closeQuietly(remote);
            closeQuietly(local);
        }
    }

    private JSONObject readFrame(InputStream in) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int b;
        while ((b = in.read()) != -1) {
            if (b == 0) break;
            buf.write(b);
            if (buf.size() > 512) throw new Exception("bore frame too large");
        }
        if (buf.size() == 0) throw new Exception("bore control connection closed");
        return new JSONObject(buf.toString(StandardCharsets.UTF_8.name()));
    }

    // ---------- localtunnel.me fallback ----------

    private void runLocaltunnel() throws Exception {
        HttpURLConnection conn = (HttpURLConnection)
                new URL("https://localtunnel.me/?new").openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "SketchForge-Studio");
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
        }
        JSONObject info = new JSONObject(sb.toString());
        int port = info.optInt("port", 0);
        String url = info.optString("url", "");
        int maxConn = Math.max(2, Math.min(10, info.optInt("max_conn_count", 10)));
        if (port <= 0 || url.isEmpty()) {
            throw new Exception("localtunnel returned no url/port");
        }
        provider = "localtunnel";
        publicUrl = url;
        setState(State.CONNECTED);
        List<Thread> pool = new ArrayList<>();
        for (int i = 0; i < maxConn; i++) {
            Thread t = new Thread(() -> localtunnelSlot(port), "forge-tunnel-lt");
            t.setDaemon(true);
            t.start();
            pool.add(t);
        }
        for (Thread t : pool) t.join();
        if (!stopping) throw new Exception("localtunnel connection closed");
    }

    private void localtunnelSlot(int port) {
        while (!stopping) {
            Socket remote = null;
            Socket local = null;
            try {
                remote = new Socket();
                remote.setKeepAlive(true);
                remote.connect(new InetSocketAddress("localtunnel.me", port), 15000);
                proxies.add(remote);
                local = connectLocal();
                proxies.add(local);
                proxy(remote, local);
            } catch (Exception ignored) {
            } finally {
                proxies.remove(remote);
                proxies.remove(local);
                closeQuietly(remote);
                closeQuietly(local);
            }
            if (!stopping) {
                try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            }
        }
    }

    // ---------- shared proxying ----------

    private Socket connectLocal() throws Exception {
        Socket local = new Socket();
        local.connect(new InetSocketAddress("127.0.0.1", localPort), 10000);
        return local;
    }

    private void proxy(Socket a, Socket b) {
        Thread t = new Thread(() -> pump(a, b), "forge-tunnel-pump");
        t.setDaemon(true);
        t.start();
        pump(b, a);
    }

    private void pump(Socket from, Socket to) {
        try {
            InputStream in = from.getInputStream();
            OutputStream out = to.getOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) != -1) {
                out.write(buf, 0, n);
                out.flush();
            }
        } catch (Exception ignored) {
        } finally {
            try { to.shutdownOutput(); } catch (Exception ignored) {}
        }
    }

    private void closeQuietly(Socket s) {
        try { if (s != null) s.close(); } catch (Exception ignored) {}
    }
}

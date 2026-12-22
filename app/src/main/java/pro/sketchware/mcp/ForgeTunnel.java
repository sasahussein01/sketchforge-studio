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
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Iterator;
import java.util.Map;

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
        StringBuilder errors = new StringBuilder();
        // Primary: Tunnelmole (free HTTPS URL, no account, WebSocket).
        try {
            runTunnelmole();
            return;
        } catch (Exception e) {
            errors.append("tunnelmole: ").append(describe(e));
        }
        if (stopping) return;
        try {
            runBore();
            return;
        } catch (Exception e) {
            errors.append(" | bore.pub: ").append(describe(e));
        }
        if (stopping) return;
        try {
            runLocaltunnel();
            return;
        } catch (Exception e) {
            if (stopping) return;
            errors.append(" | localtunnel: ").append(describe(e));
            error = errors.toString();
            publicUrl = "";
            provider = "";
            setState(State.ERROR);
        }
    }

    private String describe(Exception e) {
        String m = e.getMessage();
        return e.getClass().getSimpleName() + (m == null || m.isEmpty() ? "" : ": " + m);
    }

    // ---------- Tunnelmole (primary) ----------
    // Protocol from the open-source MIT client (robbie-cahill/tunnelmole-client):
    // WebSocket to service.tunnelmole.com, send {"type":"initialise","clientId":...},
    // server replies {"type":"hostnameAssigned","hostname":"<id>.tunnelmole.net"} and
    // forwards each public HTTP request as {"type":"forwardedRequest",requestId,url,
    // method,headers,body(base64)}; client answers {"type":"forwardedResponse",
    // requestId,url,statusCode,headers,body(base64)}.

    private final Object wsSendLock = new Object();
    private OutputStream wsOut;

    private void runTunnelmole() throws Exception {
        // service.tunnelmole.com:80 answers 301 to HTTPS, so connect wss on 443.
        Socket ws = javax.net.ssl.SSLSocketFactory.getDefault().createSocket();
        ws.setKeepAlive(true);
        ws.setTcpNoDelay(true);
        ws.connect(new InetSocketAddress("service.tunnelmole.com", 443), 15000);
        ((javax.net.ssl.SSLSocket) ws).startHandshake();
        control = ws;
        wsOut = ws.getOutputStream();
        InputStream in = ws.getInputStream();
        // WebSocket upgrade handshake (RFC 6455).
        byte[] keyBytes = new byte[16];
        new SecureRandom().nextBytes(keyBytes);
        String key = Base64.getEncoder().encodeToString(keyBytes);
        String handshake = "GET / HTTP/1.1\r\n"
                + "Host: service.tunnelmole.com\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Key: " + key + "\r\n"
                + "Sec-WebSocket-Version: 13\r\n\r\n";
        wsOut.write(handshake.getBytes(StandardCharsets.UTF_8));
        wsOut.flush();
        String headers = readHttpHeaders(in);
        if (!headers.contains(" 101")) {
            throw new Exception("websocket upgrade refused: "
                    + headers.split("\r\n")[0]);
        }
        JSONObject init = new JSONObject();
        init.put("type", "initialise");
        init.put("clientId", randomClientId());
        JSONObject info = new JSONObject();
        info.put("isCli", false);
        info.put("isNpm", false);
        info.put("nodeVersion", "android");
        info.put("tunnelmoleVersion", "sketchforge");
        init.put("connectionInfo", info);
        wsSendText(init.toString());
        // Message loop.
        ByteArrayOutputStream fragment = null;
        while (!stopping) {
            WsFrame frame = readWsFrame(in);
            if (frame == null) throw new Exception("tunnelmole connection closed");
            if (frame.opcode == 0x9) { // ping -> pong
                wsSendFrame(0xA, frame.payload);
                continue;
            }
            if (frame.opcode == 0x8) throw new Exception("tunnelmole closed the tunnel");
            if (frame.opcode == 0x0) { // continuation
                if (fragment != null) fragment.write(frame.payload);
                if (frame.fin && fragment != null) {
                    handleTunnelmoleMessage(fragment.toString(StandardCharsets.UTF_8.name()));
                    fragment = null;
                }
                continue;
            }
            if (frame.opcode == 0x1 || frame.opcode == 0x2) {
                if (frame.fin) {
                    handleTunnelmoleMessage(new String(frame.payload, StandardCharsets.UTF_8));
                } else {
                    fragment = new ByteArrayOutputStream();
                    fragment.write(frame.payload);
                }
            }
        }
    }

    private void handleTunnelmoleMessage(String text) {
        try {
            JSONObject msg = new JSONObject(text);
            String type = msg.optString("type", "");
            if ("hostnameAssigned".equals(type)) {
                String hostname = msg.optString("hostname", "");
                if (!hostname.isEmpty()) {
                    provider = "tunnelmole";
                    publicUrl = "https://" + hostname;
                    setState(State.CONNECTED);
                }
            } else if ("forwardedRequest".equals(type)) {
                Thread t = new Thread(() -> forwardTunnelmoleRequest(msg),
                        "forge-tunnel-tm-req");
                t.setDaemon(true);
                t.start();
            }
        } catch (Exception ignored) {
        }
    }

    private void forwardTunnelmoleRequest(JSONObject msg) {
        String requestId = msg.optString("requestId", "");
        String url = msg.optString("url", "/");
        int status = 502;
        JSONObject respHeaders = new JSONObject();
        byte[] respBody = new byte[0];
        try {
            HttpURLConnection conn = (HttpURLConnection) new URL(
                    "http://127.0.0.1:" + localPort + url).openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(60000);
            conn.setInstanceFollowRedirects(false);
            String method = msg.optString("method", "GET");
            conn.setRequestMethod(method);
            JSONObject headers = msg.optJSONObject("headers");
            if (headers != null) {
                Iterator<String> keys = headers.keys();
                while (keys.hasNext()) {
                    String k = keys.next();
                    String lk = k.toLowerCase();
                    if (lk.equals("host") || lk.equals("content-length")
                            || lk.equals("connection")) continue;
                    conn.setRequestProperty(k, headers.optString(k, ""));
                }
            }
            String body64 = msg.optString("body", "");
            if (!body64.isEmpty() && !method.equals("GET") && !method.equals("HEAD")) {
                byte[] body = Base64.getDecoder().decode(body64);
                conn.setDoOutput(true);
                conn.setFixedLengthStreamingMode(body.length);
                try (OutputStream o = conn.getOutputStream()) { o.write(body); }
            }
            status = conn.getResponseCode();
            for (Map.Entry<String, java.util.List<String>> e
                    : conn.getHeaderFields().entrySet()) {
                if (e.getKey() == null || e.getValue() == null || e.getValue().isEmpty()) continue;
                String lk = e.getKey().toLowerCase();
                if (lk.equals("content-length") || lk.equals("transfer-encoding")
                        || lk.equals("connection")) continue;
                respHeaders.put(e.getKey(), e.getValue().get(0));
            }
            InputStream rin = status >= 400 ? conn.getErrorStream() : conn.getInputStream();
            if (rin != null) {
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                byte[] chunk = new byte[16384];
                int n;
                while ((n = rin.read(chunk)) != -1) buf.write(chunk, 0, n);
                respBody = buf.toByteArray();
            }
        } catch (Exception e) {
            respBody = ("SketchForge MCP unreachable: " + e.getMessage())
                    .getBytes(StandardCharsets.UTF_8);
            try { respHeaders.put("content-type", "text/plain; charset=utf-8"); }
            catch (Exception ignored) {}
        }
        try {
            JSONObject resp = new JSONObject();
            resp.put("type", "forwardedResponse");
            resp.put("requestId", requestId);
            resp.put("url", url);
            resp.put("statusCode", status);
            resp.put("headers", respHeaders);
            resp.put("body", Base64.getEncoder().encodeToString(respBody));
            wsSendText(resp.toString());
        } catch (Exception ignored) {
        }
    }

    private String randomClientId() {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 21; i++) sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        return sb.toString();
    }

    private String readHttpHeaders(InputStream in) throws Exception {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        int matched = 0;
        byte[] end = {'\r', '\n', '\r', '\n'};
        int b;
        while ((b = in.read()) != -1) {
            buf.write(b);
            if (b == end[matched]) {
                matched++;
                if (matched == 4) break;
            } else {
                matched = (b == '\r') ? 1 : 0;
            }
            if (buf.size() > 16384) throw new Exception("websocket headers too large");
        }
        return buf.toString(StandardCharsets.UTF_8.name());
    }

    private static final class WsFrame {
        boolean fin;
        int opcode;
        byte[] payload;
    }

    private WsFrame readWsFrame(InputStream in) throws Exception {
        int b0 = in.read();
        if (b0 == -1) return null;
        int b1 = in.read();
        if (b1 == -1) return null;
        WsFrame frame = new WsFrame();
        frame.fin = (b0 & 0x80) != 0;
        frame.opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        long len = b1 & 0x7F;
        if (len == 126) {
            len = ((long) readByte(in) << 8) | readByte(in);
        } else if (len == 127) {
            len = 0;
            for (int i = 0; i < 8; i++) len = (len << 8) | readByte(in);
        }
        if (len > 16 * 1024 * 1024) throw new Exception("websocket frame too large");
        byte[] mask = null;
        if (masked) {
            mask = new byte[4];
            readFully(in, mask);
        }
        frame.payload = new byte[(int) len];
        readFully(in, frame.payload);
        if (masked) {
            for (int i = 0; i < frame.payload.length; i++) {
                frame.payload[i] ^= mask[i % 4];
            }
        }
        return frame;
    }

    private int readByte(InputStream in) throws Exception {
        int b = in.read();
        if (b == -1) throw new Exception("websocket stream ended");
        return b;
    }

    private void readFully(InputStream in, byte[] buf) throws Exception {
        int off = 0;
        while (off < buf.length) {
            int n = in.read(buf, off, buf.length - off);
            if (n == -1) throw new Exception("websocket stream ended");
            off += n;
        }
    }

    private void wsSendText(String text) throws Exception {
        wsSendFrame(0x1, text.getBytes(StandardCharsets.UTF_8));
    }

    private void wsSendFrame(int opcode, byte[] payload) throws Exception {
        synchronized (wsSendLock) {
            OutputStream out = wsOut;
            if (out == null) throw new Exception("tunnel not connected");
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            buf.write(0x80 | opcode);
            byte[] mask = new byte[4];
            new SecureRandom().nextBytes(mask);
            int len = payload.length;
            if (len < 126) {
                buf.write(0x80 | len);
            } else if (len <= 0xFFFF) {
                buf.write(0x80 | 126);
                buf.write((len >> 8) & 0xFF);
                buf.write(len & 0xFF);
            } else {
                buf.write(0x80 | 127);
                for (int i = 7; i >= 0; i--) buf.write((len >> (8 * i)) & 0xFF);
            }
            buf.write(mask);
            for (int i = 0; i < len; i++) buf.write(payload[i] ^ mask[i % 4]);
            out.write(buf.toByteArray());
            out.flush();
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

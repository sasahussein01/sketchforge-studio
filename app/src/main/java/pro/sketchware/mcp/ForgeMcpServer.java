package pro.sketchware.mcp;

import android.content.Context;
import android.os.Environment;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import a.a.a.lC;

/**
 * Local MCP (Model Context Protocol) server inside SketchForge Studio.
 * HTTP JSON-RPC: initialize, ping, tools/list, tools/call.
 * Runs only while explicitly enabled by the user; every request must
 * carry the strong random token as a Bearer credential. Personal use.
 */
public final class ForgeMcpServer {

    public static final int PORT = 8765;
    private static ForgeMcpServer instance;

    private final Context context;
    private ServerSocket socket;
    private Thread thread;
    private volatile boolean running;
    private String token = "";
    public final List<String> log = new CopyOnWriteArrayList<>();

    private ForgeMcpServer(Context context) {
        this.context = context.getApplicationContext();
    }

    public static synchronized ForgeMcpServer get(Context context) {
        if (instance == null) instance = new ForgeMcpServer(context);
        return instance;
    }

    public boolean isRunning() { return running; }
    public String token() { return token; }

    public synchronized String start() throws Exception {
        if (running) return token;
        byte[] raw = new byte[24];
        new SecureRandom().nextBytes(raw);
        StringBuilder sb = new StringBuilder();
        for (byte b : raw) sb.append(String.format("%02x", b));
        token = sb.toString();
        socket = new ServerSocket(PORT);
        running = true;
        thread = new Thread(this::loop, "forge-mcp");
        thread.setDaemon(true);
        thread.start();
        addLog("started on port " + PORT);
        return token;
    }

    public synchronized void stop() {
        running = false;
        token = "";
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        addLog("stopped");
    }

    public String localAddress() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (!addr.isLoopbackAddress() && addr.getHostAddress() != null
                            && addr.getHostAddress().indexOf(':') < 0) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {}
        return "127.0.0.1";
    }

    private void addLog(String s) {
        log.add(0, new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
                .format(new java.util.Date()) + "  " + s);
        while (log.size() > 40) log.remove(log.size() - 1);
    }

    private void loop() {
        while (running) {
            try {
                Socket client = socket.accept();
                new Thread(() -> handle(client)).start();
            } catch (Exception e) {
                if (running) addLog("accept error: " + e.getMessage());
            }
        }
    }

    private void handle(Socket client) {
        try (Socket c = client) {
            BufferedReader in = new BufferedReader(new InputStreamReader(
                    c.getInputStream(), StandardCharsets.UTF_8));
            String line = in.readLine();
            if (line == null) return;
            int length = 0;
            String auth = "";
            while ((line = in.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase();
                if (lower.startsWith("content-length:")) {
                    length = Integer.parseInt(line.substring(15).trim());
                } else if (lower.startsWith("authorization:")) {
                    auth = line.substring(14).trim();
                }
            }
            char[] buf = new char[Math.max(0, length)];
            int read = 0;
            while (read < length) {
                int n = in.read(buf, read, length - read);
                if (n < 0) break;
                read += n;
            }
            String body = new String(buf, 0, read);
            OutputStream out = c.getOutputStream();
            boolean ok = running && !token.isEmpty() && MessageDigest.isEqual(
                    ("Bearer " + token).getBytes(StandardCharsets.UTF_8),
                    auth.getBytes(StandardCharsets.UTF_8));
            if (!ok) {
                respond(out, 401, "{\"error\":\"unauthorized: missing or wrong token\"}");
                addLog("rejected request (bad token)");
                return;
            }
            JSONObject req = new JSONObject(body.isEmpty() ? "{}" : body);
            Object id = req.opt("id");
            String method = req.optString("method");
            JSONObject result;
            try {
                result = dispatch(method, req.optJSONObject("params"));
            } catch (Exception e) {
                JSONObject err = new JSONObject();
                err.put("jsonrpc", "2.0");
                err.put("id", id == null ? JSONObject.NULL : id);
                JSONObject eo = new JSONObject();
                eo.put("code", -32000);
                eo.put("message", String.valueOf(e.getMessage()));
                err.put("error", eo);
                respond(out, 200, err.toString());
                return;
            }
            JSONObject resp = new JSONObject();
            resp.put("jsonrpc", "2.0");
            resp.put("id", id == null ? JSONObject.NULL : id);
            resp.put("result", result);
            respond(out, 200, resp.toString());
        } catch (Exception ignored) {}
    }

    private void respond(OutputStream out, int code, String body) throws Exception {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        String head = "HTTP/1.1 " + code + " OK\r\nContent-Type: application/json\r\n"
                + "Content-Length: " + bytes.length + "\r\nConnection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.UTF_8));
        out.write(bytes);
        out.flush();
    }

    private JSONObject dispatch(String method, JSONObject params) throws Exception {
        switch (method) {
            case "initialize": {
                JSONObject r = new JSONObject();
                r.put("protocolVersion", "2024-11-05");
                JSONObject caps = new JSONObject();
                caps.put("tools", new JSONObject());
                r.put("capabilities", caps);
                JSONObject info = new JSONObject();
                info.put("name", "sketchforge-studio");
                info.put("version", "1.0.0");
                r.put("serverInfo", info);
                return r;
            }
            case "ping":
                return new JSONObject();
            case "tools/list": {
                JSONObject r = new JSONObject();
                r.put("tools", toolSchemas());
                return r;
            }
            case "tools/call": {
                String name = params == null ? "" : params.optString("name");
                JSONObject args = params == null ? null : params.optJSONObject("arguments");
                if (args == null) args = new JSONObject();
                addLog("tool: " + name);
                String text = callTool(name, args);
                JSONObject r = new JSONObject();
                JSONArray content = new JSONArray();
                JSONObject item = new JSONObject();
                item.put("type", "text");
                item.put("text", text);
                content.put(item);
                r.put("content", content);
                r.put("isError", false);
                return r;
            }
            default:
                throw new Exception("unknown method: " + method);
        }
    }

    private JSONArray toolSchemas() throws Exception {
        String[][] tools = {
                {"list_projects", "List all SketchForge projects with id, name, package"},
                {"get_project", "Get one project metadata. args: sc_id"},
                {"create_project", "Create project. args: app_name, package_name, workspace_name?"},
                {"update_project", "Update name/package/version/colors/icon flag. args: sc_id, app_name?, package_name?, version_name?, version_code?"},
                {"list_project_files", "List files of a project. args: sc_id"},
                {"read_project_file", "Read a project data file (relative path). args: sc_id, path"},
                {"write_project_file", "Write a project data file (relative path). args: sc_id, path, content"},
                {"add_element", "Add a REAL UI element to a screen (visible in editor and built app). args: sc_id, screen, type (Material 3 like M3FilledButton/M3AssistChip/M3TextFieldOutlined or classic textview/edittext/button/listview), id, properties? {text,hint,textSize,textColor,background,width,height,margin,padding,gravity,cornerRadius,icon,checked,visibility,parent}"},
                {"add_block", "Add a REAL logic block. args: sc_id, screen, event (send_onClick, onClick:send, initializeLogic), code (Java Add Source) — or legacy block description"},
                {"add_variable", "Add a variable declaration to a screen. args: sc_id, screen, declaration"},
                {"create_custom_block", "Append a custom block to the project custom_blocks file. args: sc_id, name, spec?, code?"},
                {"set_permissions", "Set requested Android permissions list for project. args: sc_id, permissions[]"},
                {"build_project", "Request a build: writes forge_build_request.json; build runs from the editor Run button. args: sc_id"},
                {"terminal_info", "Describe the restricted MCP terminal: allowed programs, limits, workspace. args: none"},
                {"run_command", "Run a restricted shell command inside the project data dir (allowlisted file/project commands only, 15s timeout, no network/root/package commands). args: sc_id, command"},
                {"app_info", "SketchForge Studio info: version, project count, Material 3 elements, icon library, features. args: none"},
                {"project_stats", "Project statistics: file count, total size bytes, last modified. args: sc_id"},
        };
        JSONArray arr = new JSONArray();
        for (String[] t : tools) {
            JSONObject o = new JSONObject();
            o.put("name", t[0]);
            o.put("description", t[1]);
            JSONObject schema = new JSONObject();
            schema.put("type", "object");
            schema.put("properties", new JSONObject());
            o.put("inputSchema", schema);
            arr.put(o);
        }
        return arr;
    }

    private File sketchwareDir() {
        return new File(Environment.getExternalStorageDirectory(), ".sketchware");
    }

    private File projectDataDir(String scId) {
        return new File(sketchwareDir(), "data/" + scId);
    }

    private File safeFile(String scId, String rel) throws Exception {
        File base = projectDataDir(scId).getCanonicalFile();
        File f = new File(base, rel).getCanonicalFile();
        if (!f.getPath().startsWith(base.getPath())) throw new Exception("path escapes project");
        return f;
    }

    private String readText(File f) throws Exception {
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) Math.min(f.length(), 2_000_000)];
            int n = in.read(buf);
            return new String(buf, 0, Math.max(0, n), StandardCharsets.UTF_8);
        }
    }

    private void writeText(File f, String content) throws Exception {
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }

    private JSONObject projectJson(HashMap<String, Object> m) throws Exception {
        JSONObject o = new JSONObject();
        for (String k : new String[]{"sc_id", "my_app_name", "my_ws_name",
                "my_sc_pkg_name", "sc_ver_name", "sc_ver_code", "custom_icon"}) {
            Object v = m.get(k);
            o.put(k, v == null ? "" : String.valueOf(v));
        }
        return o;
    }

    private String callTool(String name, JSONObject a) throws Exception {
        switch (name) {
            case "list_projects": {
                JSONArray arr = new JSONArray();
                for (HashMap<String, Object> m : lC.a()) arr.put(projectJson(m));
                return arr.toString(2);
            }
            case "get_project": {
                HashMap<String, Object> m = lC.b(a.getString("sc_id"));
                if (m == null) throw new Exception("project not found");
                return projectJson(m).toString(2);
            }
            case "create_project": {
                String id = lC.b();
                HashMap<String, Object> m = new HashMap<>();
                m.put("sc_id", id);
                m.put("my_app_name", a.optString("app_name", "New App"));
                m.put("my_ws_name", a.optString("workspace_name", "NewProject" + id));
                m.put("my_sc_pkg_name", a.optString("package_name", "com.example.app" + id));
                m.put("sc_ver_name", "1.0");
                m.put("sc_ver_code", "1");
                m.put("sketchware_ver", "7.0.0");
                m.put("color_primary", -16777216);
                m.put("color_primary_dark", -16777216);
                m.put("color_accent", -3550822);
                m.put("color_control_highlight", -3550822);
                m.put("color_control_normal", -3550822);
                m.put("custom_icon", false);
                lC.a(id, m);
                projectDataDir(id).mkdirs();
                ForgeProjectWriter.ensureMainPage(id);
                return "created project sc_id=" + id;
            }
            case "update_project": {
                String id = a.getString("sc_id");
                HashMap<String, Object> cur = lC.b(id);
                if (cur == null) throw new Exception("project not found");
                HashMap<String, Object> upd = new HashMap<>(cur);
                if (a.has("app_name")) upd.put("my_app_name", a.getString("app_name"));
                if (a.has("package_name")) upd.put("my_sc_pkg_name", a.getString("package_name"));
                if (a.has("version_name")) upd.put("sc_ver_name", a.getString("version_name"));
                if (a.has("version_code")) upd.put("sc_ver_code", a.getString("version_code"));
                if (a.has("custom_icon")) upd.put("custom_icon", a.getBoolean("custom_icon"));
                if (a.has("color_primary")) upd.put("color_primary", a.getInt("color_primary"));
                if (a.has("color_accent")) upd.put("color_accent", a.getInt("color_accent"));
                lC.b(id, upd);
                return "updated project " + id;
            }
            case "list_project_files": {
                File dir = projectDataDir(a.getString("sc_id"));
                List<String> names = new ArrayList<>();
                collect(dir, dir, names);
                return new JSONArray(names).toString(2);
            }
            case "read_project_file":
                return readText(safeFile(a.getString("sc_id"), a.getString("path")));
            case "write_project_file": {
                writeText(safeFile(a.getString("sc_id"), a.getString("path")),
                        a.optString("content", ""));
                return "written";
            }
            case "add_element":
                return ForgeProjectWriter.addElement(a.getString("sc_id"), a);
            case "add_block":
                return ForgeProjectWriter.addBlock(a.getString("sc_id"), a);
            case "add_variable":
                return ForgeProjectWriter.addVariable(a.getString("sc_id"), a);
            case "create_custom_block":
                return ForgeProjectWriter.createCustomBlock(a.getString("sc_id"), a);
            case "set_permissions": {
                JSONObject o = new JSONObject();
                o.put("permissions", a.optJSONArray("permissions"));
                writeText(safeFile(a.getString("sc_id"), "forge_permissions.json"), o.toString(2));
                String applied = ForgeProjectWriter.setPermissions(
                        a.getString("sc_id"), a.optJSONArray("permissions"));
                // Already applied as real blocks; do not re-apply on open.
                File pf = safeFile(a.getString("sc_id"), "forge_permissions.json");
                File done = safeFile(a.getString("sc_id"), "forge_permissions.json.applied");
                if (done.exists()) done.delete();
                pf.renameTo(done);
                return applied;
            }
            case "build_project": {
                int pending = ForgeProjectWriter.applyPending(a.getString("sc_id"));
                JSONObject o = new JSONObject();
                o.put("requested_at", System.currentTimeMillis());
                o.put("note", "Open the project in SketchForge and press Run to build.");
                writeText(safeFile(a.getString("sc_id"), "forge_build_request.json"), o.toString(2));
                return "build requested (" + pending + " pending spec(s) applied); press Run in the editor to compile";
            }
            case "terminal_info":
                return "Forge Terminal (MCP restricted)\n"
                        + "cwd: project data dir of sc_id\n"
                        + "allowed programs: ls cat head tail grep find wc du echo pwd "
                        + "mkdir cp mv touch stat file sort uniq cut tr sed awk zip unzip "
                        + "tar md5sum sha256sum date whoami uname env printenv\n"
                        + "blocked: rm, su, network, package/system commands, paths outside workspace\n"
                        + "timeout: 15s, output cap: 64KB. Token required; server only runs while enabled.";
            case "run_command": {
                File cwd = projectDataDir(a.getString("sc_id"));
                pro.sketchware.terminal.ForgeShell.Result r =
                        pro.sketchware.terminal.ForgeShell.runRestricted(
                                a.getString("command"), cwd);
                addLog("run_command exit=" + r.exitCode);
                return "[exit " + r.exitCode + "]\n" + r.output;
            }
            case "app_info": {
                JSONObject o = new JSONObject();
                o.put("app", "SketchForge Studio");
                o.put("base", "Sketchware Pro v7.0.0 (personal use)");
                o.put("projects", lC.a().size());
                o.put("material3_elements", 49);
                o.put("material_icons", "2191 x 5 styles");
                o.put("features", "Forge Hub, templates, favorites, backup/restore, "
                        + "Material 3 palette, icon library, preview, Terminal, "
                        + "MCP token control, Sketchware<->Android Studio conversion");
                return o.toString(2);
            }
            case "project_stats": {
                File dir = projectDataDir(a.getString("sc_id"));
                long[] acc = new long[2];
                accumulate(dir, acc);
                JSONObject o = new JSONObject();
                o.put("sc_id", a.getString("sc_id"));
                o.put("files", acc[0]);
                o.put("size_bytes", acc[1]);
                o.put("last_modified", dir.lastModified());
                return o.toString(2);
            }
            default:
                throw new Exception("unknown tool: " + name);
        }
    }

    private String appendSpec(JSONObject a, String file) throws Exception {
        File f = safeFile(a.getString("sc_id"), file);
        JSONArray arr = f.exists() ? new JSONArray(readText(f)) : new JSONArray();
        arr.put(new JSONObject(a.toString()));
        writeText(f, arr.toString(2));
        return "queued in " + file + " (total " + arr.length() + ")";
    }

    private void accumulate(File f, long[] acc) {
        if (f.isFile()) {
            acc[0]++;
            acc[1] += f.length();
            return;
        }
        File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) accumulate(k, acc);
    }

    private void collect(File base, File dir, List<String> out) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) collect(base, k, out);
            else out.add(base.toPath().relativize(k.toPath()).toString());
        }
    }
}

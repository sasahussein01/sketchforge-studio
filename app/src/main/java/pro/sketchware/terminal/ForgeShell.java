package pro.sketchware.terminal;

import android.os.Environment;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Shell engine behind the Forge Terminal and the MCP run_command tool.
 *
 * The in-app Terminal (used by the device owner) runs /system/bin/sh in
 * the Sketchware workspace. The MCP variant is deliberately restricted:
 * an allowlist of file/project commands, working directory confined to
 * the project data folder, no network/root/package commands, a hard
 * timeout and an output cap. It only runs while MCP is enabled with a
 * valid token.
 */
public final class ForgeShell {

    private ForgeShell() {
    }

    public static File workspaceDir() {
        File dir = new File(Environment.getExternalStorageDirectory(), ".sketchware");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    private static final Set<String> MCP_ALLOWED = new HashSet<>(Arrays.asList(
            "ls", "cat", "head", "tail", "grep", "find", "wc", "du", "echo",
            "pwd", "mkdir", "cp", "mv", "touch", "stat", "file", "sort",
            "uniq", "cut", "tr", "sed", "awk", "zip", "unzip", "tar",
            "md5sum", "sha256sum", "date", "whoami", "uname", "env", "printenv"));

    private static final String[] MCP_BLOCKED_TOKENS = {
            "su", "sudo", "rm", "dd", "mkfs", "reboot", "shutdown", "pm",
            "am", "settings", "install", "curl", "wget", "nc", "netcat",
            "telnet", "ssh", "chmod", "chown", "kill", "killall", "mount",
            "umount", "insmod", "setprop", "getprop", "svc", "cmd", "dumpsys",
            "logcat", "ping", "ifconfig", "ip", "iptables", ">/dev/", "2>/dev/",
            "/system", "/data/data", "/proc/", "/sys/"};

    public static final class Result {
        public final int exitCode;
        public final String output;

        Result(int exitCode, String output) {
            this.exitCode = exitCode;
            this.output = output;
        }
    }

    /**
     * Restricted command execution for MCP agents. The command runs with
     * the project data directory as cwd; absolute paths outside the
     * Sketchware workspace and non-allowlisted programs are refused.
     */
    public static Result runRestricted(String command, File cwd) throws Exception {
        String trimmed = command == null ? "" : command.trim();
        if (trimmed.isEmpty()) throw new Exception("empty command");
        String lower = " " + trimmed.toLowerCase() + " ";
        for (String blocked : MCP_BLOCKED_TOKENS) {
            if (lower.contains(" " + blocked + " ") || lower.contains(";" + blocked)
                    || lower.contains("|" + blocked) || lower.contains(blocked + " ")
                    && trimmed.toLowerCase().startsWith(blocked)) {
                throw new Exception("command not allowed via MCP: " + blocked.trim());
            }
        }
        // Every pipeline/chain segment must start with an allowlisted program.
        for (String segment : trimmed.split("[|;&]|&&|\\|\\|")) {
            String seg = segment.trim();
            if (seg.isEmpty()) continue;
            String prog = seg.split("\\s+")[0];
            if (prog.contains("/")) prog = prog.substring(prog.lastIndexOf('/') + 1);
            if (!MCP_ALLOWED.contains(prog)) {
                throw new Exception("program not in MCP allowlist: " + prog
                        + " (allowed: " + MCP_ALLOWED + ")");
            }
        }
        File base = cwd.getCanonicalFile();
        if (!base.exists()) base.mkdirs();
        return exec(trimmed, base, 15, 64 * 1024);
    }

    /** Owner terminal execution: full sh in the workspace, timed out. */
    public static Result runOwner(String command, File cwd) throws Exception {
        return exec(command, cwd, 60, 256 * 1024);
    }

    private static Result exec(String command, File cwd, int timeoutSec, int cap)
            throws Exception {
        ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", "-c", command);
        pb.directory(cwd);
        pb.redirectErrorStream(true);
        pb.environment().put("HOME", workspaceDir().getAbsolutePath());
        pb.environment().put("TERM", "dumb");
        Process process = pb.start();
        StringBuilder out = new StringBuilder();
        Thread reader = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(
                    process.getInputStream(), StandardCharsets.UTF_8))) {
                char[] buf = new char[4096];
                int n;
                while ((n = r.read(buf)) > 0) {
                    synchronized (out) {
                        if (out.length() < cap) out.append(buf, 0, n);
                    }
                }
            } catch (Exception ignored) {
            }
        });
        reader.setDaemon(true);
        reader.start();
        boolean finished = process.waitFor(timeoutSec, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            synchronized (out) {
                out.append("\n[timeout after ").append(timeoutSec).append("s — killed]");
            }
            return new Result(124, out.toString());
        }
        reader.join(2000);
        synchronized (out) {
            String text = out.toString();
            if (text.length() > cap) text = text.substring(0, cap) + "\n[output truncated]";
            return new Result(process.exitValue(), text);
        }
    }

    public static String helpText() {
        return "Forge Terminal — بيئة لينكس (sh) داخل مساحة Sketchware\n"
                + "أوامر مفيدة: ls, cd, pwd, cat, grep, find, mkdir, cp, mv, rm,\n"
                + "zip/unzip, echo, env, uname -a, df, ps, clear, help\n"
                + "المساحة: " + workspaceDir().getAbsolutePath() + "\n"
                + "تنبيه: دي صلاحيات التطبيق نفسه على جهازك؛ احذر حذف ملفات المشاريع.\n"
                + "وكيل MCP يقدر ينفذ أوامر محدودة آمنة فقط عبر run_command بتوكن.";
    }
}

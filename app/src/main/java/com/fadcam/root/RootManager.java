package com.fadcam.root;

import android.content.Context;
import android.os.Build;

import com.fadcam.FLog;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;

/**
 * Minimal, deliberate root access for the Magisk-root build.
 * Root is never used by the non-root build. Commands are internal-only and
 * must never be built from network or user-controlled input.
 */
public final class RootManager {
    private static final String TAG = "RootManager";
    private static volatile RootManager instance;

    public interface CheckCallback {
        void onResult(boolean available, String detail);
    }

    private final Context context;

    private RootManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public static synchronized RootManager getInstance(Context context) {
        if (instance == null) instance = new RootManager(context);
        return instance;
    }

    public void checkAsync(CheckCallback callback) {
        new Thread(() -> {
            String su = findSu();
            if (su == null) {
                callback.onResult(false, "su not found");
                return;
            }
            Result r = run(su, "id", 20000);
            boolean ok = r.exitCode == 0 && r.stdout.contains("uid=0");
            callback.onResult(ok, ok ? "uid=0" : ("exit=" + r.exitCode + " " + r.stderr));
        }, "root-check").start();
    }

    /**
     * Enables this app's accessibility service without opening Settings.
     * Preserves any services already enabled. Root-only.
     */
    public Result enableAccessibilityService(String component) {
        Result current = runRootCommand(
                "settings get secure enabled_accessibility_services", 5000);
        String list = current.stdout == null ? "" : current.stdout.trim();
        if (list.equals("null")) list = "";
        boolean present = false;
        for (String part : list.split(":")) {
            if (part.equals(component)) {
                present = true;
                break;
            }
        }
        String updated = present || list.isEmpty() ? list : list + ":" + component;
        if (!present) updated = list.isEmpty() ? component : updated;
        String quoted = updated.replace("'", "'\\''");
        return runRootCommand(
                "settings put secure enabled_accessibility_services '" + quoted + "'"
                        + " && settings put secure accessibility_enabled 1",
                15000);
    }

    /**
     * Grants the normal app permissions and special accesses for this package.
     * Root-only convenience; location is deliberately left for the user to opt in.
     */
    public Result grantSetupPermissions(String packageName, boolean modernMedia) {
        String media = modernMedia
                ? "pm grant " + packageName + " android.permission.READ_MEDIA_VIDEO;"
                : "pm grant " + packageName + " android.permission.READ_EXTERNAL_STORAGE;"
                  + " pm grant " + packageName + " android.permission.WRITE_EXTERNAL_STORAGE;";
        String command =
                "pm grant " + packageName + " android.permission.CAMERA;"
                + " pm grant " + packageName + " android.permission.RECORD_AUDIO;"
                + " " + media
                + " pm grant " + packageName + " android.permission.POST_NOTIFICATIONS;"
                + " appops set " + packageName + " SYSTEM_ALERT_WINDOW allow;"
                + " appops set " + packageName + " MANAGE_EXTERNAL_STORAGE allow;"
                + " cmd deviceidle whitelist +" + packageName + ";"
                + " echo ROOT_SETUP_OK";
        return runRootCommand(command, 20000);
    }

    /** Run an internal, fixed command. Never pass untrusted input here. */
    public Result runRootCommand(String command, long timeoutMs) {
        String su = findSu();
        if (su == null) return new Result(-1, "", "su not found");
        return run(su, command, timeoutMs);
    }

    private String findSu() {
        String[] paths = {
                "/system/bin/su", "/system/xbin/su", "/sbin/su",
                "/vendor/bin/su", "/debug_ramdisk/su", "/magisk/bin/su", "/magisk/su"
        };
        for (String path : paths) {
            if (new java.io.File(path).exists()) return path;
        }
        return null;
    }

    private Result run(String su, String command, long timeoutMs) {
        Process process = null;
        try {
            process = new ProcessBuilder(su, "-c", command)
                    .redirectErrorStream(true)
                    .start();
            StringBuilder out = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) out.append(line).append('\n');
            }
            boolean finished;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            } else {
                process.waitFor();
                finished = true;
            }
            if (!finished) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    process.destroyForcibly();
                } else {
                    process.destroy();
                }
                return new Result(-1, out.toString(), "timeout");
            }
            return new Result(process.exitValue(), out.toString(), "");
        } catch (Exception e) {
            FLog.w(TAG, "Root command failed", e);
            return new Result(-1, "", e.getMessage() == null ? "error" : e.getMessage());
        } finally {
            if (process != null) process.destroy();
        }
    }

    public static final class Result {
        public final int exitCode;
        public final String stdout;
        public final String stderr;

        Result(int exitCode, String stdout, String stderr) {
            this.exitCode = exitCode;
            this.stdout = stdout;
            this.stderr = stderr;
        }

        public boolean isSuccess() {
            return exitCode == 0;
        }
    }
}

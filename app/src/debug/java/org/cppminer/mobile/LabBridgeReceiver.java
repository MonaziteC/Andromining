package org.cppminer.mobile;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Debug-only AutoLab bridge. This receiver deliberately operates without
 * MainActivity so commands are not lost when the UI has not been created.
 */
public final class LabBridgeReceiver extends BroadcastReceiver {
    public static final String ACTION = "org.andromining.mobile.LAB_COMMAND";
    private static final String TAG = "AndrominingLabBridge";
    private static final String PREFS = "MainActivity_preferences";
    private static final Object TASK_LOCK = new Object();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newCachedThreadPool(r -> {
        Thread t = new Thread(r, "andromining-lab-bridge");
        t.setDaemon(true);
        return t;
    });
    private static final ConcurrentHashMap<String, LabRun> RUNS = new ConcurrentHashMap<>();

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !ACTION.equals(intent.getAction())) return;

        String command = first(intent.getStringExtra("action"),
                first(intent.getStringExtra("command"), first(intent.getStringExtra("cmd"), intent.getStringExtra("operation"))));
        if (command == null) command = "";
        command = command.trim().toUpperCase(Locale.ROOT);

        String taskId = intent.getStringExtra("task_id");
        if (taskId == null) taskId = "unknown";
        taskId = taskId.trim();
        if (!validTaskId(taskId)) {
            event(taskId, command.isEmpty() ? "UNKNOWN" : command, "FAIL", "error=INVALID_TASK_ID");
            return;
        }

        final String id = taskId;
        final String op = command;
        final Context app = context.getApplicationContext();
        final BroadcastReceiver.PendingResult pending = goAsync();

        if ("IMPORT".equals(op)) {
            final String relativePath = intent.getStringExtra("relative_path");
            IO.execute(() -> {
                try {
                    importPayload(app, id, relativePath);
                } catch (Throwable ex) {
                    event(id, "IMPORT", "FAIL", "error=" + clean(ex.toString()));
                } finally {
                    pending.finish();
                }
            });
            return;
        }

        if ("START".equals(op)) {
            final String payloadDir = intent.getStringExtra("payload_dir");
            IO.execute(() -> startPayload(app, id, payloadDir, pending));
            return;
        }

        if ("EXPORT".equals(op)) {
            IO.execute(() -> {
                try {
                    exportLog(app, id);
                } catch (Throwable ex) {
                    event(id, "EXPORT", "FAIL", "error=" + clean(ex.toString()));
                } finally {
                    pending.finish();
                }
            });
            return;
        }

        event(id, op.isEmpty() ? "UNKNOWN" : op, "FAIL", "error=UNKNOWN_COMMAND");
        pending.finish();
    }

    private static void importPayload(Context context, String taskId, String relativePath) throws Exception {
        File amp = resolveIncoming(context, relativePath);
        synchronized (TASK_LOCK) {
            if (taskFile(context, taskId).exists()) {
                throw new IOException("TASK_ID_ALREADY_EXISTS");
            }
        }

        final PayloadStore.Payload payload;
        try (InputStream in = new FileInputStream(amp)) {
            payload = PayloadStore.install(context, in);
        }

        JSONObject task = new JSONObject();
        task.put("task_id", taskId);
        task.put("payload_dir", payload.dir.getCanonicalPath());
        task.put("payload_name", payload.dir.getName());
        task.put("import_relative_path", relativePath);
        task.put("selected", true);
        task.put("created_at_ms", System.currentTimeMillis());
        synchronized (TASK_LOCK) {
            writeTask(context, taskId, task);
        }

        // Match Activity.getPreferences(0), so the next UI creation also shows
        // the bridge-selected payload. The bridge itself does not depend on UI state.
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString("payload", payload.dir.getName()).apply();

        event(taskId, "IMPORT", "PASS", "payload_dir=" + clean(payload.dir.getCanonicalPath()));
        event(taskId, "SELECT", "PASS", "payload_dir=" + clean(payload.dir.getCanonicalPath()));
    }

    private static File resolveIncoming(Context context, String relativePath) throws IOException {
        if (relativePath == null || !relativePath.startsWith("lab/incoming/")) {
            throw new IOException("INVALID_RELATIVE_PATH");
        }
        String name = relativePath.substring("lab/incoming/".length());
        if (!name.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,180}\\.amp")
                || name.contains("..") || name.contains("/") || name.contains("\\")) {
            throw new IOException("INVALID_AMP_FILENAME");
        }
        File root = new File(context.getFilesDir(), "lab/incoming").getCanonicalFile();
        File candidate = new File(root, name);
        if (Files.isSymbolicLink(candidate.toPath())) throw new IOException("AMP_SYMLINK_NOT_ALLOWED");
        File file = candidate.getCanonicalFile();
        if (!root.equals(file.getParentFile()) || !file.isFile()) {
            throw new IOException("AMP_NOT_FOUND_OR_UNSAFE");
        }
        return file;
    }

    private static void startPayload(Context context, String taskId, String requestedPayloadDir,
                                     BroadcastReceiver.PendingResult pending) {
        LabRun run = null;
        try {
            run = createRunSession(context, taskId, pending);
            RUNS.put(taskId, run);

            JSONObject task = readTask(context, taskId);
            String expected = task.optString("payload_dir", "");
            if (expected.isEmpty() || requestedPayloadDir == null || requestedPayloadDir.trim().isEmpty()) {
                throw new IOException("PAYLOAD_DIR_MISSING");
            }

            File payloadRoot = new File(context.getFilesDir(), "payloads").getCanonicalFile();
            File suppliedInput = new File(requestedPayloadDir);
            if (Files.isSymbolicLink(suppliedInput.toPath())) throw new IOException("PAYLOAD_SYMLINK_NOT_ALLOWED");
            File supplied = suppliedInput.getCanonicalFile();
            File imported = new File(expected).getCanonicalFile();
            if (!supplied.equals(imported) || !payloadRoot.equals(supplied.getParentFile())
                    || !supplied.isDirectory()) {
                throw new IOException("PAYLOAD_DIR_MISMATCH_OR_UNSAFE");
            }

            PayloadStore.Payload payload = new PayloadStore.Payload(supplied);
            String compatibility = payload.compatibility();
            if (compatibility != null) throw new IOException(compatibility);

            run.args = rawManifestArgs(payload);
            run.payloadDir = supplied.getCanonicalPath();

            event(taskId, "START", "ACCEPTED", "session=" + run.session.getName());
            run.bindAndStart();
        } catch (Throwable ex) {
            if (run != null) {
                run.complete(70, ex.toString());
            } else {
                event(taskId, "START", "FAIL", "rc=70 error=" + clean(ex.toString()));
                pending.finish();
            }
        }
    }

    private static LabRun createRunSession(Context context, String taskId, BroadcastReceiver.PendingResult pending) throws Exception {
        synchronized (TASK_LOCK) {
            JSONObject task = readTaskIfExists(context, taskId);
            if (task != null && task.optBoolean("started", false)) {
                throw new IOException("TASK_ALREADY_STARTED");
            }

            File root = new File(context.getFilesDir(), "logs");
            if (!root.isDirectory() && !root.mkdirs()) throw new IOException("CANNOT_CREATE_LOGS");
            File marker = File.createTempFile("Andromining-" + System.currentTimeMillis() + "-", ".session", root);
            if (!marker.delete() || !marker.mkdir()) throw new IOException("CANNOT_CREATE_LOG_SESSION");

            File appLog = new File(marker, "app.log");
            File engineLog = new File(marker, "engine.log");
            if (!appLog.createNewFile() || !engineLog.createNewFile()) {
                throw new IOException("CANNOT_CREATE_SESSION_LOGS");
            }

            if (task == null) {
                task = new JSONObject();
                task.put("task_id", taskId);
            }
            task.put("session_name", marker.getName());
            task.put("session_dir", marker.getCanonicalPath());
            task.put("started", true);
            task.put("finished", false);
            task.put("exit_code", -1);
            task.put("started_at_ms", System.currentTimeMillis());
            writeTask(context, taskId, task);
            appendAppLine(appLog, "[LAB] START task_id=" + taskId);
            return new LabRun(context, taskId, marker, engineLog, pending);
        }
    }

    private static String[] rawManifestArgs(PayloadStore.Payload payload) throws Exception {
        JSONArray source = payload.m.getJSONArray("args");
        String[] args = new String[source.length()];
        for (int i = 0; i < args.length; i++) args[i] = source.getString(i);
        return args;
    }

    private static void exportLog(Context context, String taskId) throws Exception {
        final JSONObject task;
        synchronized (TASK_LOCK) {
            task = readTask(context, taskId);
        }
        String sessionPath = task.optString("session_dir", "");
        if (sessionPath.isEmpty()) throw new IOException("SESSION_NOT_FOUND");
        File session = new File(sessionPath).getCanonicalFile();
        File logsRoot = new File(context.getFilesDir(), "logs").getCanonicalFile();
        if (!logsRoot.equals(session.getParentFile()) || !session.isDirectory()) {
            throw new IOException("INVALID_SESSION_DIR");
        }
        File appLog = new File(session, "app.log");
        if (!containsExitMarker(appLog)) throw new IOException("ENGINE_NOT_FINISHED");

        File outgoing = new File(context.getFilesDir(), "lab/outgoing");
        if (!outgoing.isDirectory() && !outgoing.mkdirs()) throw new IOException("CANNOT_CREATE_OUTGOING");
        String name = session.getName() + ".log";
        File target = new File(outgoing, name);
        File temp = new File(outgoing, name + ".tmp");

        try (FileOutputStream out = new FileOutputStream(temp, false)) {
            writeFullLog(session, out);
            out.getFD().sync();
        }
        replaceFile(temp, target);
        String digest = sha256(target);
        String relative = "files/lab/outgoing/" + name;

        synchronized (TASK_LOCK) {
            JSONObject updated = readTask(context, taskId);
            updated.put("exported", true);
            updated.put("export_relative_path", relative);
            updated.put("export_sha256", digest);
            updated.put("exported_at_ms", System.currentTimeMillis());
            writeTask(context, taskId, updated);
        }
        event(taskId, "EXPORT", "PASS", "relative_path=" + relative + " sha256=" + digest);
    }

    private static void writeFullLog(File session, OutputStream out) throws IOException {
        File engine = new File(session, "engine.log");
        File events = new File(session, "app.log");
        long engineBytes = engine.isFile() ? engine.length() : 0;
        long eventBytes = events.isFile() ? events.length() : 0;
        out.write(("[Andromining] 1.1-preview7 full log snapshot " + session.getName()
                + "\n--- ENGINE stdout/stderr ---\n").getBytes(StandardCharsets.UTF_8));
        copyLogBytes(engine, out, engineBytes);
        out.write("\n--- APP lifecycle / sensor log (Unix ms) ---\n".getBytes(StandardCharsets.UTF_8));
        copyLogBytes(events, out, eventBytes);
        out.flush();
    }

    private static void copyLogBytes(File file, OutputStream out, long limit) throws IOException {
        if (!file.isFile()) return;
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[65536];
            int n;
            while (limit > 0 && (n = in.read(buffer, 0, (int) Math.min((long) buffer.length, limit))) != -1) {
                out.write(buffer, 0, n);
                limit -= n;
            }
        }
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[65536];
            int n;
            while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
        }
        StringBuilder result = new StringBuilder(64);
        for (byte value : digest.digest()) result.append(String.format(Locale.US, "%02x", value & 255));
        return result.toString();
    }

    private static boolean containsExitMarker(File appLog) throws IOException {
        if (!appLog.isFile()) return false;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(appLog), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("载荷引擎退出:")) return true;
            }
        }
        return false;
    }

    private static void finishTask(Context context, String taskId, File session,
                                   int rc, String error) throws Exception {
        synchronized (TASK_LOCK) {
            File appLog = new File(session, "app.log");
            if (!containsExitMarker(appLog)) {
                if (error != null && !error.isEmpty()) {
                    appendAppLine(appLog, "[LAB] ERROR " + clean(error));
                } else if (rc != 0) {
                    appendAppLine(appLog, "[LAB] JNI returned non-zero rc=" + rc);
                }
                appendAppLine(appLog, "载荷引擎退出: " + rc);
            }
            JSONObject task = readTask(context, taskId);
            task.put("finished", true);
            task.put("exit_code", rc);
            task.put("error", error == null ? "" : clean(error));
            task.put("finished_at_ms", System.currentTimeMillis());
            writeTask(context, taskId, task);
        }
    }

    private static void appendAppLine(File appLog, String line) throws IOException {
        try (FileOutputStream out = new FileOutputStream(appLog, true)) {
            String record = line + " app_timestamp_ms=" + System.currentTimeMillis() + "\n";
            out.write(record.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    private static JSONObject readTask(Context context, String taskId) throws Exception {
        JSONObject task = readTaskIfExists(context, taskId);
        if (task == null) throw new IOException("TASK_NOT_FOUND");
        return task;
    }

    private static JSONObject readTaskIfExists(Context context, String taskId) throws Exception {
        File file = taskFile(context, taskId);
        if (!file.isFile()) return null;
        try (InputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            return new JSONObject(out.toString("UTF-8"));
        }
    }

    private static void writeTask(Context context, String taskId, JSONObject task) throws Exception {
        File file = taskFile(context, taskId);
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp, false)) {
            out.write(task.toString().getBytes(StandardCharsets.UTF_8));
            out.getFD().sync();
        }
        replaceFile(temp, file);
    }

    private static File taskFile(Context context, String taskId) throws IOException {
        File root = new File(context.getFilesDir(), "lab/tasks");
        if (!root.isDirectory() && !root.mkdirs()) throw new IOException("CANNOT_CREATE_TASK_STORE");
        return new File(root, taskId + ".json").getCanonicalFile();
    }

    private static void replaceFile(File temp, File target) throws IOException {
        try {
            Files.move(temp.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static boolean validTaskId(String taskId) {
        return taskId != null && taskId.length() >= 1 && taskId.length() <= 120
                && taskId.matches("[A-Za-z0-9_.-]+") && !".".equals(taskId) && !"..".equals(taskId);
    }

    private static String first(String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value;
    }

    private static String clean(String value) {
        if (value == null) return "";
        return value.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
    }

    private static void event(String taskId, String action, String status, String extra) {
        String line = "task_id=" + clean(taskId) + " action=" + clean(action) + " status=" + status;
        if (extra != null && !extra.isEmpty()) line += " " + clean(extra);
        if ("FAIL".equals(status)) Log.e(TAG, line);
        else Log.i(TAG, line);
    }

    private static final class LabRun implements ServiceConnection {
        final Context context;
        final String taskId;
        final File session;
        final File engineLog;
        final BroadcastReceiver.PendingResult pending;
        final AtomicBoolean completed = new AtomicBoolean(false);
        final AtomicBoolean bound = new AtomicBoolean(false);
        final AtomicBoolean pendingFinished = new AtomicBoolean(false);
        volatile String payloadDir;
        volatile String[] args;
        final Messenger response;

        LabRun(Context context, String taskId, File session, File engineLog, BroadcastReceiver.PendingResult pending) {
            this.context = context;
            this.taskId = taskId;
            this.session = session;
            this.engineLog = engineLog;
            this.pending = pending;
            this.response = new Messenger(new Handler(Looper.getMainLooper()) {
                @Override public void handleMessage(Message msg) {
                    if (msg.what == GpuService.FINISHED) {
                        Bundle data = msg.getData();
                        String error = data == null ? "" : data.getString("error", "");
                        complete(msg.arg1, error);
                    }
                }
            });
        }

        void bindAndStart() throws Exception {
            if (RUNS.get(taskId) != this) RUNS.put(taskId, this);
            bound.set(true);
            boolean ok = context.bindService(new Intent(context, DspService.class), this,
                    Context.BIND_AUTO_CREATE);
            if (!ok) {
                bound.set(false);
                complete(76, "SERVICE_BIND_FAILED");
                return;
            }
            MAIN.postDelayed(startupCheck, 30000);
        }

        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            if (completed.get()) {
                unbind();
                return;
            }
            try {
                Message request = Message.obtain(null, GpuService.START);
                Bundle data = new Bundle();
                data.putStringArray("args", args);
                data.putString("log", engineLog.getAbsolutePath());
                data.putString("payloadDir", payloadDir);
                request.setData(data);
                request.replyTo = response;
                new Messenger(binder).send(request);
                finishPending();
            } catch (Throwable ex) {
                complete(76, "SERVICE_START_SEND_FAILED: " + ex);
            }
        }

        @Override public void onServiceDisconnected(ComponentName name) {
            if (!completed.get()) complete(74, "DSP_SERVICE_DISCONNECTED_BEFORE_FINISHED");
        }

        @Override public void onBindingDied(ComponentName name) {
            if (!completed.get()) complete(74, "DSP_SERVICE_BINDING_DIED");
        }

        @Override public void onNullBinding(ComponentName name) {
            if (!completed.get()) complete(74, "DSP_SERVICE_NULL_BINDING");
        }

        private final Runnable startupCheck = () -> {
            if (!completed.get() && (!engineLog.isFile() || engineLog.length() == 0)) {
                complete(75, "DSP_START_NOT_ACCEPTED: no JNI startup log after 30 seconds");
            }
        };

        private void finishPending() {
            if (pendingFinished.compareAndSet(false, true)) {
                // The receiver's async lifetime ends once the DSP service has accepted
                // the binding and the START request has been sent.
                try {
                    if (pending != null) pending.finish();
                } catch (IllegalStateException ignored) { }
            }
        }

        void complete(int rc, String error) {
            if (!completed.compareAndSet(false, true)) return;
            MAIN.removeCallbacks(startupCheck);
            String failure = error == null ? "" : error;
            try {
                finishTask(context, taskId, session, rc, failure);
            } catch (Throwable ex) {
                failure = failure.isEmpty() ? "APP_LOG_FINISH_FAILED: " + ex
                        : failure + " | APP_LOG_FINISH_FAILED: " + ex;
            }
            boolean pass = rc == 0 && failure.isEmpty();
            event(taskId, "START", pass ? "PASS" : "FAIL",
                    "rc=" + rc + (failure.isEmpty() ? "" : " error=" + clean(failure)));
            finishPending();
            unbind();
            RUNS.remove(taskId, this);
        }

        private void unbind() {
            if (bound.compareAndSet(true, false)) {
                try { context.unbindService(this); }
                catch (IllegalArgumentException ignored) { }
            }
        }
    }
}

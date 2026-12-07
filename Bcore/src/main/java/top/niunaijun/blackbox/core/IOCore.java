package top.niunaijun.blackbox.core;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.os.Process;
import android.text.TextUtils;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import top.niunaijun.blackbox.BlackBoxCore;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.TrieTree;


@SuppressLint("SdCardPath")
public class IOCore {
    public static final String TAG = "IOCore";

    private static final IOCore sIOCore = new IOCore();
    private static final TrieTree mTrieTree = new TrieTree();
    private static final TrieTree sBlackTree = new TrieTree();
    private final Map<String, String> mRedirectMap = new LinkedHashMap<>();

    private static final Map<String, Map<String, String>> sCachePackageRedirect = new HashMap<>();

    public static IOCore get() {
        return sIOCore;
    }

    
    public void addRedirect(String origPath, String redirectPath) {
        if (TextUtils.isEmpty(origPath) || TextUtils.isEmpty(redirectPath) || mRedirectMap.get(origPath) != null)
            return;
        
        mTrieTree.add(origPath);
        mRedirectMap.put(origPath, redirectPath);
        File redirectFile = new File(redirectPath);
        if (!redirectFile.exists()) {
            FileUtils.mkdirs(redirectPath);
        }
        NativeCore.addIORule(origPath, redirectPath);
    }

    public void addBlackRedirect(String path) {
        if (TextUtils.isEmpty(path))
            return;
        sBlackTree.add(path);
    }

    public String redirectPath(String path) {
        if (TextUtils.isEmpty(path))
            return path;
        if (path.contains("/blackbox/")) {
            return path;
        }
        String search = sBlackTree.search(path);
        if (!TextUtils.isEmpty(search))
            // Blacklisted (shared real-media) folder: pass the path through
            // unchanged. NOTE: returning `search` here would truncate the path
            // to the matched folder itself (e.g. /sdcard/Movies/x.mp4 would
            // become /sdcard/Movies), which is why the old Pictures entry
            // never worked.
            return path;

        // v7c: shared-storage pass-through (PLAYit music). The music player
        // aborts while resolving the song, before any audio output (0
        // AudioTrack lines in the music log vs 123 in the video session),
        // so Java File checks (exists()/listFiles() -- hooked via
        // UnixFileSystemHook -> IOCore.redirectPath) see the empty virtual
        // dir for any song outside the 6 v6 folders and the player bails
        // silently. Pass through everything under /sdcard/ and
        // /storage/emulated/<n>/ EXCEPT Android/data and Android/obb, which
        // stay virtual so per-clone app-data isolation is kept. The v6
        // 6-folder blacklist above is now subsumed by this rule and is
        // kept as-is for clarity.
        if (isSharedStoragePassThrough(path))
            return path;

        String key = mTrieTree.search(path);
        if (!TextUtils.isEmpty(key))
            path = path.replace(key, Objects.requireNonNull(mRedirectMap.get(key)));

        return path;
    }

    // v7c: true if the path is on shared storage and is NOT per-clone app
    // data. The bare "/sdcard" / "/storage/emulated/<n>" roots themselves
    // return false (their listing stays virtual); only contents pass
    // through. Android/data and Android/obb (and the Android dir itself)
    // return false so per-clone app data stays virtual.
    private static boolean isSharedStoragePassThrough(String path) {
        String rest;
        if (path.startsWith("/sdcard/")) {
            rest = path.substring("/sdcard/".length());
        } else if (path.startsWith("/storage/emulated/")) {
            int slash = path.indexOf('/', "/storage/emulated/".length());
            if (slash < 0)
                return false;
            String userId = path.substring("/storage/emulated/".length(), slash);
            if (userId.isEmpty())
                return false;
            for (int i = 0; i < userId.length(); i++) {
                if (!Character.isDigit(userId.charAt(i)))
                    return false;
            }
            rest = path.substring(slash + 1);
        } else {
            return false;
        }
        if (rest.equals("Android") || rest.equals("Android/data") || rest.startsWith("Android/data/")
                || rest.equals("Android/obb") || rest.startsWith("Android/obb/"))
            return false;
        return true;
    }

    public File redirectPath(File path) {
        if (path == null)
            return null;
        String pathStr = path.getAbsolutePath();
        return new File(redirectPath(pathStr));
    }

    public String redirectPath(String path, Map<String, String> rule) {
        if (TextUtils.isEmpty(path))
            return path;

        
        String key = mTrieTree.search(path);
        if (!TextUtils.isEmpty(key))
            path = path.replace(key, Objects.requireNonNull(rule.get(key)));

        return path;
    }

    public File redirectPath(File path, Map<String, String> rule) {
        if (path == null)
            return null;
        String pathStr = path.getAbsolutePath();
        return new File(redirectPath(pathStr, rule));
    }

    

    public void enableRedirect(Context context) {
        Map<String, String> rule = new LinkedHashMap<>();
        Set<String> blackRule = new HashSet<>();
        String packageName = context.getPackageName();

        try {
            ApplicationInfo packageInfo = BlackBoxCore.getBPackageManager().getApplicationInfo(packageName, PackageManager.GET_META_DATA, BlackBoxCore.getUserId());
            int systemUserId = BlackBoxCore.getHostUserId();
            rule.put(String.format("/data/data/%s/lib", packageName), packageInfo.nativeLibraryDir);
            rule.put(String.format("/data/user/%d/%s/lib", systemUserId, packageName), packageInfo.nativeLibraryDir);

            rule.put(String.format("/data/data/%s", packageName), packageInfo.dataDir);
            rule.put(String.format("/data/user/%d/%s", systemUserId, packageName), packageInfo.dataDir);

            
            File profilesRoot = new File(BEnvironment.getVirtualRoot(), "profiles");
            FileUtils.mkdirs(profilesRoot.getAbsolutePath());
            
            rule.put("/data/misc/profiles", profilesRoot.getAbsolutePath());

            File profilesCurDir = new File(profilesRoot, String.format("cur/%d/%s", BlackBoxCore.getUserId(), packageName));
            File profilesRefDir = new File(profilesRoot, String.format("ref/%d/%s", BlackBoxCore.getUserId(), packageName));
            FileUtils.mkdirs(profilesCurDir.getAbsolutePath());
            FileUtils.mkdirs(profilesRefDir.getAbsolutePath());
            rule.put(String.format("/data/misc/profiles/cur/%d/%s", BlackBoxCore.getUserId(), packageName), profilesCurDir.getAbsolutePath());
            rule.put(String.format("/data/misc/profiles/ref/%d/%s", BlackBoxCore.getUserId(), packageName), profilesRefDir.getAbsolutePath());

            if (BlackBoxCore.getContext().getExternalCacheDir() != null && context.getExternalCacheDir() != null) {
                File external = BEnvironment.getExternalUserDir(BlackBoxCore.getUserId());

                
                rule.put("/sdcard", external.getAbsolutePath());
                rule.put(String.format("/storage/emulated/%d", systemUserId), external.getAbsolutePath());

                // Shared real-media folders: clones read the phone's real
                // photos/videos here (like the Multiple App reference app),
                // so media players such as PLAYit find the same videos as the
                // original app. Android/data and Android/obb stay virtual
                // (per-clone app data isolation is kept).
                // These entries only work together with the black-tree fix in
                // redirectPath() above; without it every path under these
                // folders would be truncated to the folder itself.
                // NOTE: TrieTree matches by prefix, so a folder literally
                // named e.g. "Movies2" would also pass through — same
                // behaviour as the engine's existing prefix matching.
                String[] sharedMediaDirs = {"Pictures", "Movies", "DCIM", "Music", "Download", "Podcasts"};
                for (String dir : sharedMediaDirs) {
                    blackRule.add("/sdcard/" + dir);
                    blackRule.add(String.format("/storage/emulated/%d/%s", systemUserId, dir));
                }
            }
            if (BlackBoxCore.get().isHideRoot()) {
                hideRoot(rule);
            }
            proc(rule);
        } catch (Exception e) {
            e.printStackTrace();
        }
        for (String key : rule.keySet()) {
            get().addRedirect(key, rule.get(key));
        }
        for (String s : blackRule) {
            get().addBlackRedirect(s);
        }
        NativeCore.enableIO();
    }

    private void hideRoot(Map<String, String> rule) {
        rule.put("/system/app/Superuser.apk", "/system/app/Superuser.apk-fake");
        rule.put("/sbin/su", "/sbin/su-fake");
        rule.put("/system/bin/su", "/system/bin/su-fake");
        rule.put("/system/xbin/su", "/system/xbin/su-fake");
        rule.put("/data/local/xbin/su", "/data/local/xbin/su-fake");
        rule.put("/data/local/bin/su", "/data/local/bin/su-fake");
        rule.put("/system/sd/xbin/su", "/system/sd/xbin/su-fake");
        rule.put("/system/bin/failsafe/su", "/system/bin/failsafe/su-fake");
        rule.put("/data/local/su", "/data/local/su-fake");
        rule.put("/su/bin/su", "/su/bin/su-fake");
    }

    private void proc(Map<String, String> rule) {
        int appPid = BlackBoxCore.getAppPid();
        int pid = Process.myPid();
        String selfProc = "/proc/self/";
        String proc = "/proc/" + pid + "/";

        String cmdline = new File(BEnvironment.getProcDir(appPid), "cmdline").getAbsolutePath();
        rule.put(proc + "cmdline", cmdline);
        rule.put(selfProc + "cmdline", cmdline);
    }
}

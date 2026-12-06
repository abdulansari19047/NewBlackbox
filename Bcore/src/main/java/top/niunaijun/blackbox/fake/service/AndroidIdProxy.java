package top.niunaijun.blackbox.fake.service;

import android.content.Context;
import android.content.SharedPreferences;
import java.lang.reflect.Method;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.fake.hook.ClassInvocationStub;
import top.niunaijun.blackbox.fake.hook.MethodHook;
import top.niunaijun.blackbox.fake.hook.ProxyMethod;
import top.niunaijun.blackbox.utils.Slog;


public class AndroidIdProxy extends ClassInvocationStub {
    public static final String TAG = "AndroidIdProxy";

    public AndroidIdProxy() {
        super();
    }

    @Override
    protected Object getWho() {
        return null;
    }

    @Override
    protected void inject(Object baseInvocation, Object proxyInvocation) {
    }

    @Override
    public boolean isBadEnv() {
        return false;
    }

    @ProxyMethod("getAndroidId")
    public static class GetAndroidId extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                Slog.d(TAG, "AndroidId: Handling getAndroidId call");
                Object result = method.invoke(who, args);
                if (result == null || "0".equals(result.toString()) || "".equals(result.toString())) {
                    Slog.w(TAG, "AndroidId: Invalid Android ID detected, returning mock ID");
                    return generateMockAndroidId();
                }
                return result;
            } catch (Exception e) {
                Slog.w(TAG, "AndroidId: GetAndroidId error, returning mock ID", e);
                return generateMockAndroidId();
            }
        }
    }

    @ProxyMethod("getString")
    public static class GetString extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                Slog.d(TAG, "AndroidId: Handling getString call");
                Object result = method.invoke(who, args);
                
                
                if (args != null && args.length > 0 && args[0] instanceof String) {
                    String key = (String) args[0];
                    if (key.contains("android_id") || key.contains("ANDROID_ID") || 
                        key.contains("secure_id") || key.contains("device_id")) {
                        if (result == null || "0".equals(result.toString()) || "".equals(result.toString())) {
                            Slog.w(TAG, "AndroidId: Invalid Android ID string detected, returning mock ID");
                            return generateMockAndroidId();
                        }
                    }
                }
                return result;
            } catch (Exception e) {
                Slog.w(TAG, "AndroidId: GetString error, returning original result", e);
                return method.invoke(who, args);
            }
        }
    }

    @ProxyMethod("getLong")
    public static class GetLong extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                Slog.d(TAG, "AndroidId: Handling getLong call");
                Object result = method.invoke(who, args);
                
                
                if (args != null && args.length > 0 && args[0] instanceof String) {
                    String key = (String) args[0];
                    if (key.contains("android_id") || key.contains("ANDROID_ID") || 
                        key.contains("secure_id") || key.contains("device_id")) {
                        if (result == null || ((Number) result).longValue() == 0) {
                            Slog.w(TAG, "AndroidId: Invalid Android ID long detected, returning mock ID");
                            return generateMockAndroidIdLong();
                        }
                    }
                }
                return result;
            } catch (Exception e) {
                Slog.w(TAG, "AndroidId: GetLong error, returning original result", e);
                return method.invoke(who, args);
            }
        }
    }

    @ProxyMethod("get")
    public static class Get extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                Slog.d(TAG, "AndroidId: Handling get call");
                Object result = method.invoke(who, args);
                
                
                if (args != null && args.length > 0 && args[0] instanceof String) {
                    String key = (String) args[0];
                    if (key.contains("android_id") || key.contains("ANDROID_ID") || 
                        key.contains("secure_id") || key.contains("device_id")) {
                        if (result == null || "0".equals(result.toString()) || "".equals(result.toString())) {
                            Slog.w(TAG, "AndroidId: Invalid Android ID get detected, returning mock ID");
                            return generateMockAndroidId();
                        }
                    }
                }
                return result;
            } catch (Exception e) {
                Slog.w(TAG, "AndroidId: Get error, returning original result", e);
                return method.invoke(who, args);
            }
        }
    }

    @ProxyMethod("read")
    public static class Read extends MethodHook {
        @Override
        protected Object hook(Object who, Method method, Object[] args) throws Throwable {
            try {
                Slog.d(TAG, "AndroidId: Handling read call");
                Object result = method.invoke(who, args);
                
                
                if (args != null && args.length > 0 && args[0] instanceof String) {
                    String key = (String) args[0];
                    if (key.contains("android_id") || key.contains("ANDROID_ID") || 
                        key.contains("secure_id") || key.contains("device_id")) {
                        if (result == null || "0".equals(result.toString()) || "".equals(result.toString())) {
                            Slog.w(TAG, "AndroidId: Invalid Android ID read detected, returning mock ID");
                            return generateMockAndroidId();
                        }
                    }
                }
                return result;
            } catch (Exception e) {
                Slog.w(TAG, "AndroidId: Read error, returning original result", e);
                return method.invoke(who, args);
            }
        }
    }

    
    private static String generateMockAndroidId() {
        if (sMockAndroidId != null) {
            return sMockAndroidId;
        }
        synchronized (AndroidIdProxy.class) {
            if (sMockAndroidId != null) {
                return sMockAndroidId;
            }
            String saved = readSavedMockAndroidId();
            if (saved != null) {
                sMockAndroidId = saved;
                Slog.d(TAG, "AndroidId: Using saved mock Android ID: " + saved);
                return sMockAndroidId;
            }
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                sb.append(Integer.toHexString((int) (Math.random() * 16)));
            }
            String mockId = sb.toString().toUpperCase();
            sMockAndroidId = mockId;
            saveMockAndroidId(mockId);
            Slog.d(TAG, "AndroidId: Generated mock Android ID: " + mockId);
            return mockId;
        }
    }

    private static Long generateMockAndroidIdLong() {
        // Derive from the same stable mock ID so getLong() agrees with getString().
        String mockId = generateMockAndroidId();
        try {
            // First 15 hex digits always fit in a positive long (60 bits).
            return Long.parseLong(mockId.substring(0, 15), 16);
        } catch (Throwable ignored) {
            return (long) mockId.hashCode();
        }
    }

    // Stable mock Android ID: generated once, saved in the host's
    // SharedPreferences and reused on every call. The old code returned
    // a fresh random ID on every call, so apps like Instagram saw a
    // different "device" on every launch and dropped the login session.
    private static final String PREFS_NAME = "blackbox_mock_android_id";
    private static volatile String sMockAndroidId = null;

    private static String mockIdKey() {
        try {
            int userId = BlackBoxCore.getUserId();
            if (userId >= 0) {
                return "mock_android_id_user_" + userId;
            }
        } catch (Throwable ignored) {
        }
        return "mock_android_id";
    }

    private static String readSavedMockAndroidId() {
        try {
            Context context = BlackBoxCore.getContext();
            if (context == null) {
                return null;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String saved = prefs.getString(mockIdKey(), null);
            if (saved != null && !saved.isEmpty() && !"0".equals(saved)) {
                return saved;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void saveMockAndroidId(String mockId) {
        try {
            Context context = BlackBoxCore.getContext();
            if (context == null) {
                return;
            }
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(mockIdKey(), mockId).apply();
        } catch (Throwable ignored) {
        }
    }
}

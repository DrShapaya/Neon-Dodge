package android.content;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** A new, isolated prefs store per fixture, no external storage or Android services. */
public class Context {
    private final Map<String, Object> store = new HashMap<>();

    public SharedPreferences getSharedPreferences(String name, int mode) {
        return (SharedPreferences) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{SharedPreferences.class, SharedPreferences.Editor.class},
                (proxy, method, args) -> {
                    String operation = method.getName();
                    if (operation.equals("edit")) return proxy;
                    if (operation.equals("apply")) return null;
                    if (operation.equals("commit")) return true;
                    if (operation.equals("contains")) return store.containsKey(args[0]);
                    if (operation.equals("remove")) {
                        store.remove(args[0]);
                        return proxy;
                    }
                    if (operation.startsWith("put")) {
                        store.put((String) args[0], args[1]);
                        return proxy;
                    }
                    return store.getOrDefault(args[0], args[1]);
                });
    }

    public String getString(int id) { return "fixture"; }
    public String getString(int id, Object... values) { return "fixture"; }
    public String getPackageName() { return "balance.fixture"; }
    public android.content.pm.PackageManager getPackageManager() { return null; }
}

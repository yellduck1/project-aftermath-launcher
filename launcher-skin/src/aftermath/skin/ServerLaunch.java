package aftermath.skin;

import java.net.URI;

/** Hands the server to Legacy's ordinary launch flow, including its account and version checks. */
final class ServerLaunch {
    static void start(Object loginForm, String address) throws Exception {
        URI target = new URI("minecraft://" + address.trim());
        int port = target.getPort() == -1 ? 25565 : target.getPort();
        if(target.getHost() == null || target.getUserInfo() != null ||
                target.getQuery() != null || target.getFragment() != null ||
                (target.getRawPath() != null && !target.getRawPath().isEmpty()) ||
                port < 1 || port > 65535) {
            throw new IllegalArgumentException("Некорректный адрес сервера: " + address);
        }
        Class<?> serverType = Class.forName("net.legacylauncher.minecraft.Server", true,
                loginForm.getClass().getClassLoader());
        Object server = serverType.getConstructor(String.class, String.class, int.class)
                .newInstance("Project Aftermath", target.getHost(), port);
        loginForm.getClass().getMethod("startLauncher", serverType, int.class)
                .invoke(loginForm, server, 0);
    }
}

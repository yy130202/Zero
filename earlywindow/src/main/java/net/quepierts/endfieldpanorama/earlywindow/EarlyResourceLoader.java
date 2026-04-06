package net.quepierts.endfieldpanorama.earlywindow;

import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@UtilityClass
@SuppressWarnings("unused")
public class EarlyResourceLoader {

    private static final Logger LOGGER = LoggerFactory.getLogger(EarlyResourceLoader.class);

    // in file
    private static final String ASSETS_PATH = "assets/endfield_panorama/";

    public static boolean hasResource(final String path) {
        var is = loadResource(path);
        if (is != null) {
            try {
                is.close();
                return true;
            } catch (IOException ignored) {
            }
        }
        return false;
    }

    public static boolean hasFile(final String path) {
        return toFile(path).exists();
    }

    public static @Nullable InputStream loadFile(final String path) {
        try {
            return new FileInputStream(toFile(path));
        } catch (FileNotFoundException e) {
            return null;
        }
    }

    public static @NotNull InputStream loadFileOrCreate(final String path) {
        var file    = toFile(path);

        if (!file.exists()) {
            file.getParentFile().mkdirs();

            try (
                    var in = loadResourceOrThrow(path);
                    var out = new FileOutputStream(file)
            ) {
                var buffer = new byte[1024];
                int length;
                while ((length = in.read(buffer)) != -1) {
                    out.write(buffer, 0, length);
                }
            } catch (IOException ignored) { }
        }

        try {
            return new FileInputStream(file);
        } catch (FileNotFoundException e) {
            throw new RuntimeException(e);
        }
    }

    public static @Nullable InputStream loadResource(final String path) {
        var p = path.startsWith("/") ? path : "/" + path;

        // Try using Class.getResourceAsStream first (works better in module system)
        // This uses the class loader that loaded EarlyResourceLoader
        InputStream is = EarlyResourceLoader.class.getResourceAsStream(p);
        if (is != null) {
            LOGGER.debug("Found resource via Class.getResourceAsStream: {}", p);
            return is;
        }
        
        // Try without leading slash (ClassLoader style)
        var p2 = path.startsWith("/") ? path.substring(1) : path;
        is = EarlyResourceLoader.class.getResourceAsStream(p2);
        if (is != null) {
            LOGGER.debug("Found resource via Class.getResourceAsStream (no slash): {}", p2);
            return is;
        }

        // Try Thread Context ClassLoader
        ClassLoader tccl = Thread.currentThread().getContextClassLoader();
        if (tccl != null) {
            is = tccl.getResourceAsStream(p2);
            if (is != null) {
                LOGGER.debug("Found resource via Thread Context ClassLoader: {}", p2);
                return is;
            }
        }
        
        // Try the class's own ClassLoader directly
        ClassLoader classLoader = EarlyResourceLoader.class.getClassLoader();
        if (classLoader != null) {
            is = classLoader.getResourceAsStream(p2);
            if (is != null) {
                LOGGER.debug("Found resource via Class ClassLoader: {}", p2);
                return is;
            }
        }
        
        // Try the system ClassLoader
        is = ClassLoader.getSystemResourceAsStream(p2);
        if (is != null) {
            LOGGER.debug("Found resource via System ClassLoader: {}", p2);
            return is;
        }
        
        // Try Module system if available
        try {
            Module module = EarlyResourceLoader.class.getModule();
            if (module != null) {
                is = module.getResourceAsStream(p2);
                if (is != null) {
                    LOGGER.debug("Found resource via Module system: {}", p2);
                    return is;
                }
            }
        } catch (Exception e) {
            LOGGER.debug("Module system resource lookup failed: {}", e.getMessage());
        }
        
        LOGGER.warn("Resource not found in any ClassLoader: {}", p2);
        return null;
    }

    public static @NotNull InputStream loadResourceOrThrow(final String path) {
        var is = loadResource(path);

        if (is == null) {
            throw new RuntimeException("Failed to load resource: " + path);
        }

        return is;
    }

    public static @NotNull String loadText(final String path) {
        try (var is     = loadResource(path);
             var reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))
        ) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            return "";
        }
    }

    public static byte @NotNull [] loadByteArray(final String path) {
        return loadByteArray(path, false);
    }

    public static byte @NotNull [] loadByteArray(final String path, final boolean file) {
        // First, try to load from JAR resources (works in production)
        try (var is = loadResource(path)) {
            if (is != null) {
                try (var out = new ByteArrayOutputStream()) {
                    byte[] buffer = new byte[1024];
                    int length;
                    while ((length = is.read(buffer)) != -1) {
                        out.write(buffer, 0, length);
                    }
                    LOGGER.debug("Successfully loaded resource from JAR: {}", path);
                    return out.toByteArray();
                }
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to load resource from JAR: {} - {}", path, e.getMessage());
        }

        // Fallback: try to load from file system (only if file=true, works in development)
        if (file) {
            try (var is = loadFile(path);
                 var out = new ByteArrayOutputStream()) {
                if (is != null) {
                    byte[] buffer = new byte[1024];
                    int length;
                    while ((length = is.read(buffer)) != -1) {
                        out.write(buffer, 0, length);
                    }
                    LOGGER.debug("Successfully loaded resource from file: {}", path);
                    return out.toByteArray();
                }
            } catch (IOException e) {
                LOGGER.error("Failed to load resource from file: {} - {}", path, e.getMessage());
            }
        }

        LOGGER.error("Failed to load resource: {} (resource not found in JAR or file system)", path);
        return new byte[0];
    }

    public static File toFile(final String path) {
        return new File(ASSETS_PATH + path);
    }


}

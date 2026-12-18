package lv.reflective.suit.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Optional Iris integration. Reflection keeps Iris an optional runtime
 * dependency while registering a loader for the skin's exact SimpleTexture.
 */
public final class IrisPbrBridge {
    private static final String TARGET_NAMESPACE = "reflective_suit";
    private static final String TARGET_PATH = "textures/skin_00.png";

    private IrisPbrBridge() {
    }

    public static void register() {
        try {
            Class<?> registryType = Class.forName(
                    "net.irisshaders.iris.pbr.loader.PBRTextureLoaderRegistry");
            Class<?> loaderType = Class.forName(
                    "net.irisshaders.iris.pbr.loader.PBRTextureLoader");
            Class<?> consumerType = Class.forName(
                    "net.irisshaders.iris.pbr.loader.PBRTextureLoader$PBRTextureConsumer");

            Object registry = registryType.getField("INSTANCE").get(null);
            Method getLoader = registryType.getMethod("getLoader", Class.class);
            Object fallbackLoader = getLoader.invoke(registry, SimpleTexture.class);

            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getDeclaringClass() == Object.class) {
                    return switch (method.getName()) {
                        case "toString" -> "ReflectiveSuitIrisPbrLoader";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> null;
                    };
                }
                if (!method.getName().equals("load") || args == null || args.length != 3) {
                    return null;
                }

                SimpleTexture base = (SimpleTexture) args[0];
                ResourceManager resources = (ResourceManager) args[1];
                Object consumer = args[2];
                Identifier location = ((ReloadableTexture) base).resourceId();

                if (!isTarget(location)) {
                    invokeFallback(fallbackLoader, base, resources, consumer);
                    return null;
                }

                try {
                    loadTargetMaps(location, resources, consumer, consumerType);
                } catch (Exception exception) {
                    // A missing/malformed endpoint should not break Iris' normal
                    // PBR loading path; fall back to the static _n/_s resources.
                    invokeFallback(fallbackLoader, base, resources, consumer);
                }
                return null;
            };

            Object loader = Proxy.newProxyInstance(
                    loaderType.getClassLoader(), new Class<?>[]{loaderType}, handler);
            registryType.getMethod("register", Class.class, loaderType)
                    .invoke(registry, SimpleTexture.class, loader);
        } catch (ClassNotFoundException ignored) {
            // Iris is not installed; the mod remains safe to run without it.
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not register the Iris PBR loader", exception);
        }
    }

    private static boolean isTarget(Identifier location) {
        return TARGET_NAMESPACE.equals(location.getNamespace())
                && TARGET_PATH.equals(location.getPath());
    }

    private static void invokeFallback(
            Object fallback, SimpleTexture base, ResourceManager resources, Object consumer)
            throws ReflectiveOperationException {
        if (fallback == null) {
            return;
        }
        Method load = fallback.getClass().getMethod(
                "load", AbstractTexture.class, ResourceManager.class,
                Class.forName("net.irisshaders.iris.pbr.loader.PBRTextureLoader$PBRTextureConsumer"));
        try {
            load.invoke(fallback, base, resources, consumer);
        } catch (InvocationTargetException exception) {
            throw unwrap(exception);
        }
    }

    private static void loadTargetMaps(
            Identifier base, ResourceManager resources, Object consumer, Class<?> consumerType)
            throws Exception {
        Identifier normalId = withSuffix(base, "_n");
        Identifier darkId = withSuffix(base, "_s");
        Identifier brightId = Identifier.fromNamespaceAndPath(
                TARGET_NAMESPACE, "textures/skin_31_s.png");

        NativeImage normalImage = read(resources, normalId);
        NativeImage darkImage = read(resources, darkId);
        NativeImage brightImage = read(resources, brightId);
        DynamicTexture normalTexture = null;
        DynamicTexture specularTexture = null;
        boolean handedOff = false;
        try {
            normalTexture = new DynamicTexture(
                    () -> "Reflective Suit normal map", normalImage);
            specularTexture = DynamicSpecularMap.create(
                    darkImage, brightImage, ClientEmissionState.get());

            consumerType.getMethod("acceptNormalTexture", AbstractTexture.class)
                    .invoke(consumer, normalTexture);
            consumerType.getMethod("acceptSpecularTexture", AbstractTexture.class)
                    .invoke(consumer, specularTexture);
            handedOff = true;
        } catch (InvocationTargetException exception) {
            throw unwrap(exception);
        } finally {
            if (!handedOff) {
                if (normalTexture != null) {
                    normalTexture.close();
                } else if (!normalImage.isClosed()) {
                    normalImage.close();
                }
                if (specularTexture != null) {
                    specularTexture.close();
                }
            }
            if (!darkImage.isClosed()) {
                darkImage.close();
            }
            if (!brightImage.isClosed()) {
                brightImage.close();
            }
        }
    }

    private static NativeImage read(ResourceManager resources, Identifier id) throws Exception {
        try (InputStream input = resources.open(id)) {
            return NativeImage.read(input);
        }
    }

    private static Identifier withSuffix(Identifier base, String suffix) {
        String path = base.getPath();
        if (!path.endsWith(".png")) {
            throw new IllegalArgumentException("Unexpected skin texture path: " + path);
        }
        return Identifier.fromNamespaceAndPath(
                base.getNamespace(), path.substring(0, path.length() - 4) + suffix + ".png");
    }

    private static ReflectiveOperationException unwrap(InvocationTargetException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof ReflectiveOperationException reflective) {
            return reflective;
        }
        return new ReflectiveOperationException("Iris PBR loader invocation failed", cause);
    }
}

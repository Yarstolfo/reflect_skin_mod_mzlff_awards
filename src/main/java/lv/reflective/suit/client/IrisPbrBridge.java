package lv.reflective.suit.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.InputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

public final class IrisPbrBridge {
    private static final Logger LOGGER=LoggerFactory.getLogger("reflective_suit");
    private static final String TARGET_NAMESPACE="reflective_suit";
    private static final String TARGET_PATH="textures/skin_00.png";
    private static volatile Object registry;
    private static volatile Class<?> loaderType,consumerType;
    private static volatile Object fallbackLoader;
    private static final Set<Class<?>> REGISTERED_CLASSES=ConcurrentHashMap.newKeySet();
    private static final Set<AbstractTexture> TARGET_TEXTURES=Collections.synchronizedSet(
            Collections.newSetFromMap(new WeakHashMap<AbstractTexture,Boolean>()));
    private IrisPbrBridge(){}

    public static void register(){
        try{
            Class<?> registryType=Class.forName("net.irisshaders.iris.pbr.loader.PBRTextureLoaderRegistry");
            loaderType=Class.forName("net.irisshaders.iris.pbr.loader.PBRTextureLoader");
            consumerType=Class.forName("net.irisshaders.iris.pbr.loader.PBRTextureLoader$PBRTextureConsumer");
            registry=registryType.getField("INSTANCE").get(null);
            Method getLoader=registryType.getMethod("getLoader",Class.class);
            fallbackLoader=getLoader.invoke(registry,SimpleTexture.class);
            registerTextureClass(SimpleTexture.class);
            LOGGER.info("Iris PBR bridge initialized (fallback loader: {})",
                    fallbackLoader==null?"none":fallbackLoader.getClass().getName());
        }catch(ClassNotFoundException missing){
            LOGGER.warn("Iris PBR classes not found ({}): the suit will have no glow",missing.getMessage());
        }catch(ReflectiveOperationException|RuntimeException exception){
            LOGGER.warn("Could not initialize the Iris PBR bridge; glow disabled",exception);
        }
    }

    public static void onTexture(ResourceLocation id,AbstractTexture texture){
        if(!isTarget(id))return;
        if(TARGET_TEXTURES.add(texture))LOGGER.info("[debug] suit skin texture object tracked: {} ({})",id,texture.getClass().getName());
        registerTextureClass(texture.getClass());
    }

    private static void registerTextureClass(Class<?> textureClass){
        Object currentRegistry=registry; Class<?> currentLoaderType=loaderType;
        if(currentRegistry==null||currentLoaderType==null||textureClass==null
                ||!AbstractTexture.class.isAssignableFrom(textureClass))return;
        if(!REGISTERED_CLASSES.add(textureClass))return;
        try{
            InvocationHandler handler=(proxy,method,args)->{
                if(method.getDeclaringClass()==Object.class)return switch(method.getName()){
                    case "toString"->"ReflectiveSuitIrisPbrLoader["+textureClass.getName()+"]";
                    case "hashCode"->System.identityHashCode(proxy);
                    case "equals"->proxy==args[0]; default->null;};
                if(!method.getName().equals("load")||args==null||args.length!=3)return null;
                AbstractTexture base=(AbstractTexture)args[0];
                ResourceManager resources=(ResourceManager)args[1]; Object consumer=args[2];
                if(!TARGET_TEXTURES.contains(base)){invokeFallback(base,resources,consumer);return null;}
                ResourceLocation location=ResourceLocation.fromNamespaceAndPath(TARGET_NAMESPACE,TARGET_PATH);
                LOGGER.info("Iris requested PBR maps for {} (texture class {})",location,base.getClass().getName());
                try{loadTargetMaps(location,resources,consumer);}
                catch(Exception exception){LOGGER.warn("Dynamic PBR maps failed, using static maps",exception);invokeFallback(base,resources,consumer);}
                return null;
            };
            Object loader=Proxy.newProxyInstance(currentLoaderType.getClassLoader(),new Class<?>[]{currentLoaderType},handler);
            currentRegistry.getClass().getMethod("register",Class.class,currentLoaderType).invoke(currentRegistry,textureClass,loader);
            LOGGER.info("Registered Iris PBR loader for texture class {}",textureClass.getName());
        }catch(ReflectiveOperationException|RuntimeException exception){
            REGISTERED_CLASSES.remove(textureClass);
            LOGGER.warn("Could not register Iris PBR loader for {}",textureClass.getName(),exception);
        }
    }

    private static boolean isTarget(ResourceLocation id){
        return id!=null&&TARGET_NAMESPACE.equals(id.getNamespace())&&TARGET_PATH.equals(id.getPath());
    }
    private static void invokeFallback(AbstractTexture base,ResourceManager resources,Object consumer)throws ReflectiveOperationException{
        Object fallback=fallbackLoader;
        if(fallback==null||!(base instanceof SimpleTexture))return;
        Method load=loaderType.getMethod("load",AbstractTexture.class,ResourceManager.class,consumerType);
        try{load.invoke(fallback,base,resources,consumer);}
        catch(InvocationTargetException exception){throw unwrap(exception);}
    }
    private static void loadTargetMaps(ResourceLocation base,ResourceManager resources,Object consumer)throws Exception{
        NativeImage normalImage=read(resources,withSuffix(base,"_n"));
        NativeImage darkImage=read(resources,withSuffix(base,"_s"));
        NativeImage brightImage=read(resources,ResourceLocation.fromNamespaceAndPath(TARGET_NAMESPACE,"textures/skin_31_s.png"));
        boolean handedOffNormal=false;
        try{
            DynamicTexture normalTexture=new DynamicTexture(normalImage);
            consumerType.getMethod("acceptNormalTexture",AbstractTexture.class).invoke(consumer,normalTexture);
            handedOffNormal=true;
            DynamicTexture specularTexture=DynamicSpecularMap.create(darkImage,brightImage,ClientEmissionState.get());
            consumerType.getMethod("acceptSpecularTexture",AbstractTexture.class).invoke(consumer,specularTexture);
        }catch(InvocationTargetException exception){throw unwrap(exception);}
        finally{
            if(!handedOffNormal)normalImage.close();
            darkImage.close(); brightImage.close();
        }
    }
    private static NativeImage read(ResourceManager resources,ResourceLocation id)throws Exception{
        try(InputStream input=resources.open(id)){return NativeImage.read(input);}
    }
    private static ResourceLocation withSuffix(ResourceLocation base,String suffix){
        String path=base.getPath();
        if(!path.endsWith(".png"))throw new IllegalArgumentException("Unexpected skin texture path: "+path);
        return ResourceLocation.fromNamespaceAndPath(base.getNamespace(),path.substring(0,path.length()-4)+suffix+".png");
    }
    private static ReflectiveOperationException unwrap(InvocationTargetException exception){
        Throwable cause=exception.getCause();
        if(cause instanceof ReflectiveOperationException reflective)return reflective;
        return new ReflectiveOperationException("Iris PBR loader invocation failed",cause);
    }
}

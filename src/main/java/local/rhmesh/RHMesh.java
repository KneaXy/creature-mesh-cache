package local.rhmesh;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
@Mod("rhmesh")
public final class RHMesh {
    private int ticks;
    public RHMesh(){
        ModLoadingContext context=ModLoadingContext.get();
        context.registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
            ()->Pair.of(()->FMLNetworkConstants.IGNORESERVERONLY,(v,server)->true));
        if(FMLEnvironment.dist!=Dist.CLIENT)return;
        context.registerConfig(ModConfig.Type.CLIENT,Settings.SPEC,"creature-mesh-cache.toml");
        FMLJavaModLoadingContext.get().getModEventBus().addListener((ModConfig.Loading e)->Settings.opened(e.getConfig()));
        MinecraftForge.EVENT_BUS.addListener(this::tick);
        MinecraftForge.EVENT_BUS.addListener(this::frame);
    }
    private void frame(TickEvent.RenderTickEvent e){
        if(e.phase==TickEvent.Phase.START)Creatures.reset();
    }
    private void tick(TickEvent.ClientTickEvent e){
        if(e.phase==TickEvent.Phase.END && ticks++%20==0)Settings.refresh();
    }
}

package local.rhmesh;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
@Mod("rhmesh")
public final class RHMesh {
    public RHMesh(){
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
            ()->Pair.of(()->FMLNetworkConstants.IGNORESERVERONLY,(v,server)->true));
    }
}


package prism.hooks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import prism.*;

@Mixin(HandledScreens.class)
abstract class MenuHook {
    @Inject(method="method_17541",at=@At("HEAD"),cancellable=true)
    private static void prismOpen(ScreenHandlerType<?> type,MinecraftClient client,int id,Text title,CallbackInfo ci){
        if(type!=ScreenHandlerType.GENERIC_9X1||client.player==null||
            !(title.getContent() instanceof TranslatableTextContent content))return;
        for(int mode=0;mode<Pins.TITLES.length;mode++)if(Pins.TITLES[mode].equals(content.getKey())){
            var menu=new Pins(id,mode,null,null,null,null);
            client.player.currentScreenHandler=menu;
            client.setScreen(new LockScreen(menu,client.player.getInventory(),title));
            ci.cancel();
            return;
        }
    }
}

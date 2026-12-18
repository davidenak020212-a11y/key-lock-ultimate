package prism.hooks;

import prism.Locks;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.entity.decoration.DisplayEntity.ItemDisplayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.*;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.block.WireOrientation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

// Injection names use Fabric intermediary mappings for 1.21.11.
@Mixin(ServerPlayerInteractionManager.class)
abstract class UseHook {
    @Inject(method="method_14262",at=@At("HEAD"),cancellable=true)
    private void prismUse(ServerPlayerEntity user,World w,ItemStack stack,Hand hand,BlockHitResult hit,CallbackInfoReturnable<ActionResult> ci){
        if(w instanceof ServerWorld world && Locks.use(user,world,hit.getBlockPos(),hand))ci.setReturnValue(ActionResult.SUCCESS);
    }
}
@Mixin(DoorBlock.class)
abstract class DoorHook {
    @Inject(method="method_9612",at=@At("HEAD"),cancellable=true)
    private void prismPower(BlockState s,World w,BlockPos p,Block source,WireOrientation wire,boolean notify,CallbackInfo ci){
        if(Locks.find(w,Locks.bottom(s,p))!=null)ci.cancel();
    }
    @Inject(method="method_10033",at=@At("HEAD"),cancellable=true)
    private void prismMob(Entity entity,World w,BlockState s,BlockPos p,boolean open,CallbackInfo ci){
        if(open&&s.getBlock() instanceof DoorBlock&&Locks.find(w,Locks.bottom(s,p))!=null)ci.cancel();
    }
    @Inject(method="method_55766",at=@At("HEAD"),cancellable=true)
    private void prismPredict(BlockState s,World w,BlockPos p,PlayerEntity user,BlockHitResult hit,CallbackInfoReturnable<ActionResult> ci){
        if(Locks.find(w,Locks.bottom(s,p))!=null||Locks.locks.contains(user.getMainHandStack().getItem()))ci.setReturnValue(ActionResult.SUCCESS);
    }
}
@Mixin(DisplayEntity.class)
abstract class DisplayHook {
    @Inject(method="method_5773",at=@At("TAIL"))
    private void prismClean(CallbackInfo ci){
        if((Object)this instanceof ItemDisplayEntity d && !d.isRemoved() && d.getEntityWorld() instanceof ServerWorld w &&
            d.getCommandTags().contains("prism_lock")){
            var p=d.getBlockPos();
            if(!(w.getBlockState(p).getBlock() instanceof DoorBlock)||!w.getBlockState(p.up()).isOf(w.getBlockState(p).getBlock())){
                if(Locks.color(d)>=0)Block.dropStack(w,p,new ItemStack(Locks.locks.get(Locks.color(d))));
                d.discard();
            }
        }
    }
}
@Mixin(ItemGroup.class)
abstract class GroupHook {
    @Inject(method="method_47306",at=@At("RETURN"))
    private void prismTools(CallbackInfo ci){
        var g=(ItemGroup)(Object)this;
        if(!Identifier.ofVanilla("tools_and_utilities").equals(Registries.ITEM_GROUP.getId(g)))return;
        var items=new java.util.ArrayList<Item>();
        for(int i=0;i<Locks.keys.size();i++){items.add(Locks.locks.get(i));items.add(Locks.keys.get(i));}
        items.add(Locks.keypad);items.add(Locks.reader);items.add(Locks.card);
        items.add(Locks.master);
        items.add(Locks.pick);
        for(Item item:items)if(item!=null){
            g.getDisplayStacks().add(new ItemStack(item));
            g.getSearchTabStacks().add(new ItemStack(item));
        }
    }
}
@Mixin(Items.class)
abstract class RegisterHook {
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void prismRegister(CallbackInfo ci){Locks.registerAll();}
}

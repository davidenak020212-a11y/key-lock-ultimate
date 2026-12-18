package prism;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.enums.*;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.DisplayEntity.ItemDisplayEntity;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

public class Locks {
    public static final List<Item> locks=new ArrayList<>(), keys=new ArrayList<>();
    public static Item master,pick;
    private static Item register(String path,int count) {
        var key=RegistryKey.of(RegistryKeys.ITEM,Identifier.of("prism",path));
        return Registry.register(Registries.ITEM,key,new Item(new Item.Settings().registryKey(key).maxCount(count)));
    }
    public static void registerAll(){
        for(String c:"red orange yellow lime green cyan blue purple pink black".split(" ")){
            locks.add(register(c+"_lock",16));
            keys.add(register(c+"_key",1));
        }
        master=register("master_key",1);
        pick=register("lockpick",16);
    }
    public static BlockPos bottom(BlockState s,BlockPos p){
        return s.get(DoorBlock.HALF)==DoubleBlockHalf.UPPER?p.down():p;
    }
    public static int color(ItemDisplayEntity e){
        return locks.indexOf(e.getStackReference(0).get().getItem());
    }
    public static ItemDisplayEntity find(World w,BlockPos p){
        for(var e:w.getEntitiesByClass(ItemDisplayEntity.class,new Box(p).expand(.01),
            d->!d.isRemoved() && d.getBlockPos().equals(p) &&
            (w.isClient()?color(d)>=0:d.getCommandTags().contains("prism_lock"))))
            if(color(e)>=0)return e;
        return null;
    }
    public static void sound(World w,BlockPos p,SoundEvent e,float pitch){
        w.playSound(null,p,e,SoundCategory.BLOCKS,.65f,pitch);
    }
    public static void release(ServerPlayerEntity user,ItemDisplayEntity display){
        if(display.isRemoved())return;
        var pos=display.getBlockPos();
        var w=user.getEntityWorld();
        var s=w.getBlockState(pos);
        if(!(s.getBlock() instanceof DoorBlock door)||find(w,pos)!=display)return;
        var stack=new ItemStack(locks.get(color(display)));
        display.discard();
        door.setOpen(user,w,s,pos,true);
        if(!user.isCreative()&&!user.giveItemStack(stack))user.dropItem(stack,false);
        sound(w,pos,SoundEvents.BLOCK_CHAIN_BREAK,1.3f);
    }
    public static boolean use(ServerPlayerEntity user,ServerWorld w,BlockPos hit,Hand hand){
        BlockState s=w.getBlockState(hit);
        if(!(s.getBlock() instanceof DoorBlock door)||user.isSpectator())return false;
        BlockPos p=bottom(s,hit);
        ItemStack held=user.getStackInHand(hand);
        ItemDisplayEntity e=find(w,p);
        if(e!=null){
            if(!user.canModifyBlocks())return true;
            if(held.isOf(master)||held.isOf(keys.get(color(e))))release(user,e);
            else if(held.isOf(pick)){
                user.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                    (id,inv,pl)->new Pins(id,inv,e,hand),Text.translatable("prism.pins")));
            }else{
                user.sendMessage(Text.translatable("prism.closed",locks.get(color(e)).getName()),true);
                sound(w,p,SoundEvents.BLOCK_IRON_DOOR_CLOSE,.65f);
            }
            return true;
        }
        if(!locks.contains(held.getItem()))return false;
        if(!user.canModifyBlocks()||!w.getBlockState(p.up()).isOf(door)||!w.getBlockState(p).isOf(door))return true;
        if(s.get(DoorBlock.POWERED)||w.isReceivingRedstonePower(p)||w.isReceivingRedstonePower(p.up())){
            user.sendMessage(Text.translatable("prism.power"),true);
            return true;
        }
        Direction f=s.get(DoorBlock.FACING);
        Direction side=s.get(DoorBlock.HINGE)==DoorHinge.LEFT?f.rotateYClockwise():f.rotateYCounterclockwise();
        var d=new ItemDisplayEntity(EntityType.ITEM_DISPLAY,w);
        d.setPosition(p.getX()+.5-.40625*f.getOffsetX()+.245*side.getOffsetX(),p.getY()+.94,
                      p.getZ()+.5-.40625*f.getOffsetZ()+.245*side.getOffsetZ());
        d.setYaw(f.getAxis()==Direction.Axis.X?90:0);
        d.addCommandTag("prism_lock");
        d.getStackReference(0).set(new ItemStack(held.getItem()));
        if(w.spawnEntity(d)){
            door.setOpen(user,w,w.getBlockState(p),p,false);
            held.decrementUnlessCreative(1,user);
            sound(w,p,SoundEvents.BLOCK_CHAIN_PLACE,.9f);
        }
        return true;
    }
}

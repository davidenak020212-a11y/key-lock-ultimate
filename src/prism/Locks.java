package prism;

import java.util.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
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
    public static Item master,pick,card,reader,keypad;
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
        keypad=register("code_lock",16);
        reader=register("card_lock",16);
        card=register("keycard",1);
        locks.add(keypad);
        locks.add(reader);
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
    private static String serial(ItemStack card,boolean issue){
        var data=card.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT);
        String existing=data.copyNbt().getString("prism_card","");
        if(!existing.isEmpty()||!issue)return existing;
        String id=UUID.randomUUID().toString();
        card.set(DataComponentTypes.CUSTOM_DATA,data.apply(n->n.putString("prism_card",id)));
        card.set(DataComponentTypes.ITEM_NAME,Text.translatable("item.prism.keycard").append(" #"+id.substring(0,6)));
        return id;
    }
    private static void menu(ServerPlayerEntity u,BlockPos p,ItemDisplayEntity d,Hand hand,int mode){
        u.openHandledScreen(new SimpleNamedScreenHandlerFactory(
            (id,inv,pl)->new Pins(id,mode,u,p,d,hand),Text.translatable(Pins.TITLES[mode])));
    }
    public static boolean use(ServerPlayerEntity user,ServerWorld w,BlockPos hit,Hand hand){
        BlockState s=w.getBlockState(hit);
        if(!(s.getBlock() instanceof DoorBlock)||user.isSpectator())return false;
        BlockPos p=bottom(s,hit);
        ItemStack held=user.getStackInHand(hand);
        ItemDisplayEntity e=find(w,p);
        if(e!=null){
            if(!user.canModifyBlocks())return true;
            int index=color(e);
            Item kind=locks.get(index);
            if(held.isOf(master)||(index<keys.size()&&held.isOf(keys.get(index))))release(user,e);
            else if(held.isOf(pick))menu(user,p,e,hand,Pins.PICK);
            else if(kind==keypad)menu(user,p,e,hand,Pins.ENTER);
            else if(kind==reader&&held.isOf(card)&&e.getCommandTags().contains("card_"+serial(held,false)))release(user,e);
            else{
                user.sendMessage(kind==reader?Text.translatable("prism.denied"):Text.translatable("prism.closed",kind.getName()),true);
                sound(w,p,SoundEvents.BLOCK_IRON_DOOR_CLOSE,.65f);
            }
            return true;
        }
        if(!locks.contains(held.getItem()))return false;
        if(!user.canModifyBlocks())return true;
        if(held.isOf(keypad))menu(user,p,null,hand,Pins.SET);
        else install(user,p,hand,"");
        return true;
    }
    static void install(ServerPlayerEntity user,BlockPos p,Hand hand,String pin){
        ServerWorld w=user.getEntityWorld();
        BlockState s=w.getBlockState(p);
        ItemStack held=user.getStackInHand(hand);
        if(!(s.getBlock() instanceof DoorBlock door)||s.get(DoorBlock.HALF)!=DoubleBlockHalf.LOWER||
            find(w,p)!=null||!locks.contains(held.getItem())||!user.canModifyBlocks()||
            !w.getBlockState(p.up()).isOf(door))return;
        if(held.isOf(keypad)&&!pin.matches("[0-9]{4}"))return;
        
        if(held.isOf(reader)){
            var other=user.getStackInHand(hand==Hand.MAIN_HAND?Hand.OFF_HAND:Hand.MAIN_HAND);
            if(!other.isOf(card)){
                user.sendMessage(Text.translatable("prism.need_card"),true);
                return;
            }
        }
        if(s.get(DoorBlock.POWERED)||w.isReceivingRedstonePower(p)||w.isReceivingRedstonePower(p.up())){
            user.sendMessage(Text.translatable("prism.power"),true);
            return;
        }
        Direction f=s.get(DoorBlock.FACING);
        Direction side=s.get(DoorBlock.HINGE)==DoorHinge.LEFT?f.rotateYClockwise():f.rotateYCounterclockwise();
        var d=new ItemDisplayEntity(EntityType.ITEM_DISPLAY,w);
        d.setPosition(p.getX()+.5-.40625*f.getOffsetX()+.245*side.getOffsetX(),p.getY()+.94,
                      p.getZ()+.5-.40625*f.getOffsetZ()+.245*side.getOffsetZ());
        d.setYaw(f.getAxis()==Direction.Axis.X?90:0);
        d.addCommandTag("prism_lock");
        if(held.isOf(keypad))d.addCommandTag("pin_"+pin);
        if(held.isOf(reader))d.addCommandTag("card_"+serial(user.getStackInHand(hand==Hand.MAIN_HAND?Hand.OFF_HAND:Hand.MAIN_HAND),true));
        d.getStackReference(0).set(new ItemStack(held.getItem()));
        if(w.spawnEntity(d)){
            door.setOpen(user,w,w.getBlockState(p),p,false);
            held.decrementUnlessCreative(1,user);
            sound(w,p,SoundEvents.BLOCK_CHAIN_PLACE,.9f);
        }
    }
}

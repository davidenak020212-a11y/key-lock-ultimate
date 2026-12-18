package prism;

import net.minecraft.block.DoorBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.decoration.DisplayEntity.ItemDisplayEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.*;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;

final class Pins extends GenericContainerScreenHandler {
    private final ItemDisplayEntity lock;
    private final Hand hand;
    private final int[] goal=new int[5],low=new int[5],high={3,3,3,3,3};
    private final boolean[] done=new boolean[5];
    private int lives=7,solved=0;
    Pins(int id,PlayerInventory inv,ItemDisplayEntity lock,Hand hand){
        super(ScreenHandlerType.GENERIC_9X5,id,inv,new SimpleInventory(45),5);
        this.lock=lock;
        this.hand=hand;
        for(int i=0;i<5;i++)goal[i]=inv.player.getRandom().nextInt(4);
        paint();
    }
    private void icon(int slot,Item item,int count,String key){
        ItemStack stack=new ItemStack(item,count);
        stack.set(DataComponentTypes.CUSTOM_NAME,Text.translatable("prism."+key));
        getSlot(slot).setStack(stack);
    }
    private void paint(){
        for(int n=0;n<45;n++)icon(n,Items.GRAY_STAINED_GLASS_PANE,1,"hint");
        for(int col=0;col<5;col++){
            for(int row=0;row<4;row++){
                int n=row*9+col+2;
                if(done[col])icon(n,row==goal[col]?Items.EMERALD:Items.LIME_STAINED_GLASS_PANE,1,"ok");
                else if(row<low[col])icon(n,Items.RED_STAINED_GLASS_PANE,1,"down");
                else if(row>high[col])icon(n,Items.ORANGE_STAINED_GLASS_PANE,1,"up");
                else icon(n,Items.GOLD_NUGGET,4-row,"try");
            }
            icon(38+col,done[col]?Items.LIME_DYE:Items.IRON_NUGGET,1,done[col]?"ok":"hint");
        }
        icon(36,Items.REDSTONE,lives,"lives");
        icon(44,Locks.pick,1,"hint");
    }
    public boolean canUse(PlayerEntity u){
        return lives>0 && solved<5 && !lock.isRemoved() && lock.getEntityWorld()==u.getEntityWorld()
            && u.squaredDistanceTo(lock)<36 && u.canModifyBlocks() && !u.isSpectator()
            && u.getStackInHand(hand).isOf(Locks.pick)
            && u.getEntityWorld().getBlockState(lock.getBlockPos()).getBlock() instanceof DoorBlock;
    }
    public ItemStack quickMove(PlayerEntity u,int index){return ItemStack.EMPTY;}
    public void onSlotClick(int slot,int button,SlotActionType type,PlayerEntity player){
        if(!(player instanceof ServerPlayerEntity u)||!canUse(u)||type!=SlotActionType.PICKUP||slot<0||slot>=36)return;
        int col=slot%9-2,row=slot/9;
        if(col<0||col>=5||done[col]||row<low[col]||row>high[col])return;
        var w=u.getEntityWorld();
        if(row==goal[col]){
            done[col]=true;
            solved++;
            Locks.sound(w,lock.getBlockPos(),SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),.8f+.17f*solved);
        }else{
            if(row<goal[col])low[col]=row+1;
            else high[col]=row-1;
            lives--;
            Locks.sound(w,lock.getBlockPos(),SoundEvents.BLOCK_CHAIN_HIT,.7f);
        }
        if(lives==0||solved==5){
            u.closeHandledScreen();
            if(solved==5)Locks.release(u,lock);
            else{
                u.getStackInHand(hand).decrementUnlessCreative(1,u);
                u.sendMessage(Text.translatable("prism.broken"),true);
                Locks.sound(w,lock.getBlockPos(),SoundEvents.ENTITY_ITEM_BREAK.value(),1);
            }
        }else{paint();syncState();}
    }
}

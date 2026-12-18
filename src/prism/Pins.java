package prism;

import net.minecraft.block.DoorBlock;
import net.minecraft.entity.decoration.DisplayEntity.ItemDisplayEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

/** Both ends use the same zero-slot handler. Only the server advances the game. */
public final class Pins extends ScreenHandler {
    public static final int PICK=0,SET=1,ENTER=2;
    public static final String[] TITLES={"prism.tension","prism.set","prism.enter"};
    public final int mode;
    private final ServerPlayerEntity owner;
    private final ServerWorld world;
    private final BlockPos pos;
    private final ItemDisplayEntity lock;
    private final Hand hand;
    private String digits="";
    private long last=Long.MIN_VALUE;
    private boolean pressed,started,finished;
    private int velocity,goal=135;
    public static final int LIMIT=320,NEEDED=90,RADIUS=22;
    public final Property cursor=prop(35),target=prop(72),score=prop(0),time=prop(LIMIT),
        count=prop(0),number=prop(0),error=prop(0);
    private Property prop(int value){
        Property p=addProperty(Property.create());
        p.set(value);
        return p;
    }
    public Pins(int id,int mode,ServerPlayerEntity owner,BlockPos pos,ItemDisplayEntity lock,Hand hand){
        super(ScreenHandlerType.GENERIC_9X1,id);
        this.mode=mode;
        this.owner=owner;
        this.pos=pos;
        this.lock=lock;
        this.hand=hand;
        this.world=owner==null?null:owner.getEntityWorld();
    }
    public boolean canUse(PlayerEntity u){
        if(owner==null)return true;
        if(finished||owner!=u||!u.isAlive()||u.isSpectator()||!u.canModifyBlocks()||
            u.getEntityWorld()!=world||!pos.isWithinDistance(u.getEntityPos(),6)||
            !(world.getBlockState(pos).getBlock() instanceof DoorBlock))return false;
        if(mode==SET)return u.getStackInHand(hand).isOf(Locks.keypad)&&Locks.find(world,pos)==null;
        return !lock.isRemoved()&&Locks.find(world,pos)==lock&&
            (mode==PICK?u.getStackInHand(hand).isOf(Locks.pick):Locks.color(lock)==Locks.locks.indexOf(Locks.keypad));
    }
    public ItemStack quickMove(PlayerEntity u,int index){return ItemStack.EMPTY;}
    public void onSlotClick(int slot,int button,SlotActionType t,PlayerEntity u){}
    private void finish(boolean won){
        finished=true;
        owner.closeHandledScreen();
        if(won){
            if(mode==SET)Locks.install(owner,pos,hand,digits);
            else Locks.release(owner,lock);
        }else{
            owner.getStackInHand(hand).decrementUnlessCreative(1,owner);
            owner.sendMessage(Text.translatable("prism.broken"),true);
            Locks.sound(world,pos,SoundEvents.ENTITY_ITEM_BREAK.value(),1);
        }
    }
    public boolean onButtonClick(PlayerEntity u,int button){
        if(owner==null||!canUse(u)||u.currentScreenHandler!=this)return false;
        if(mode==PICK){
            if(button!=20&&button!=21)return false;
            pressed=button==20;
            started|=pressed;
            return true;
        }
        if(error.get()>0)return false;
        if(button>=0&&button<10&&digits.length()<4)digits+=button;
        else if(button==10&&!digits.isEmpty())digits=digits.substring(0,digits.length()-1);
        else if(button==11&&digits.length()==4){
            if(mode==SET||lock.getCommandTags().contains("pin_"+digits)){
                finish(true);
                return true;
            }
            digits="";
            error.set(20);
            Locks.sound(world,pos,SoundEvents.BLOCK_IRON_DOOR_CLOSE,.65f);
        }else return false;
        count.set(digits.length());
        if(mode==SET)number.set(digits.isEmpty()?0:Integer.parseInt(digits));
        return true;
    }
    public void sendContentUpdates(){
        if(owner!=null&&owner.currentScreenHandler==this&&world.getTime()!=last&&canUse(owner)){
            last=world.getTime();
            if(error.get()>0)error.set(error.get()-1);
            if(started&&mode==PICK){
                velocity=Math.clamp(velocity+(pressed?1:-1),-5,5);
                cursor.set(Math.clamp(cursor.get()+velocity,0,180));
                if(cursor.get()==0||cursor.get()==180)velocity=0;
                int t=target.get();
                if(Math.abs(goal-t)<3)goal=22+owner.getRandom().nextInt(137);
                target.set(t+Math.clamp(goal-t,-2,2));
                boolean aligned=Math.abs(cursor.get()-target.get())<=RADIUS;
                if(aligned){
                    score.set(score.get()+1);
                    if(score.get()%30==0)Locks.sound(world,pos,SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(),.8f+score.get()/100f);
                }
                time.set(time.get()-1);
                if(score.get()>=NEEDED||time.get()==0){finish(score.get()>=NEEDED);return;}
            }
        }
        super.sendContentUpdates();
    }
}

package prism;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class LockScreen extends HandledScreen<Pins> {
    private static final int DARK=0xff171419,STEEL=0xff515358,LIGHT=0xffd5d6d3,
        GOLD=0xffffd66b,MINT=0xff85edaf,WHITE=0xfff9f7ee,RED=0xffff8172;
    private static final int[] BUTTONS={1,2,3,4,5,6,7,8,9,10,0,11};
    private boolean mouse,space,down;
    public LockScreen(Pins menu,PlayerInventory inv,Text title){
        super(menu,inv,title);
        backgroundWidth=menu.mode==Pins.PICK?224:154;
        backgroundHeight=menu.mode==Pins.PICK?132:174;
    }
    private void panel(DrawContext g,int a,int b,int w,int h,int fill,int top,int bottom){
        g.fill(a,b,a+w,b+h,DARK);
        g.fill(a+1,b+1,a+w-1,b+h-1,bottom);
        g.fill(a+1,b+1,a+w-3,b+h-3,top);
        g.fill(a+3,b+3,a+w-3,b+h-3,fill);
    }
    private void label(DrawContext g,Text t,int yy,int color){
        g.drawCenteredTextWithShadow(textRenderer,t,x+backgroundWidth/2,y+yy,color);
    }
    protected void drawForeground(DrawContext g,int mx,int my){}
    protected void drawBackground(DrawContext g,float delta,int mx,int my){
        int w=backgroundWidth,h=backgroundHeight;
        panel(g,x,y,w,h,0xff484144,0xffb7afa2,0xff292429);
        panel(g,x+5,y+5,w-10,h-10,0xff29272e,0xff19181c,0xff72686a);
        g.drawItem(new ItemStack(handler.mode==Pins.PICK?Locks.pick:Locks.keypad),x+12,y+10);
        label(g,title,14,GOLD);
        if(handler.mode==Pins.PICK)track(g);
        else keypad(g,mx,my);
    }
    private void track(DrawContext g){
        int cx=x+22+handler.cursor.get(),tx=x+22+handler.target.get();
        boolean hit=Math.abs(cx-tx)<=Pins.RADIUS;
        int color=hit?MINT:GOLD;
        int time=handler.time.get();
        g.drawTextWithShadow(textRenderer,""+((time+19)/20),x+191,y+14,time<80?RED:WHITE);
        panel(g,x+12,y+34,200,40,0xff16181f,0xff0d0e11,STEEL);
        for(int i=0;i<=18;i++)g.fill(x+22+i*10,y+42,x+23+i*10,y+(i%3==0?49:46),STEEL);
        g.fill(x+20,y+54,x+204,y+56,STEEL);
        g.fill(tx-22,y+40,tx+23,y+68,hit?0xff255842:0xff55412b);
        for(int i:new int[]{-22,21})g.fill(tx+i,y+40,tx+i+2,y+68,color);
        g.fill(tx-3,y+51,tx+4,y+58,color);
        g.fill(cx-2,y+39,cx+3,y+69,DARK);
        g.fill(cx-1,y+39,cx+2,y+69,WHITE);
        g.fill(cx-4,y+36,cx+5,y+41,GOLD);
        for(int i=0;i<3;i++){
            int a=x+14+i*66,n=Math.clamp(handler.score.get()-30*i,0,30);
            panel(g,a,y+80,64,13,DARK,STEEL,STEEL);
            g.fill(a+3,y+83,a+3+n*58/30,y+90,n==30?MINT:GOLD);
        }
        label(g,Text.translatable(time==Pins.LIMIT?"prism.begin":"prism.follow"),103,WHITE);
    }
    private int button(double mx,double my){
        for(int i=0;i<12;i++){
            int a=x+18+40*(i%3),b=y+64+24*(i/3);
            if(mx>=a&&mx<a+38&&my>=b&&my<b+22)return BUTTONS[i];
        }
        return -1;
    }
    private void keypad(DrawContext g,int mx,int my){
        panel(g,x+17,y+32,120,26,0xff101b20,DARK,STEEL);
        if(handler.error.get()>0)label(g,Text.translatable("prism.wrong"),41,RED);
        else{
            int n=handler.count.get();
            String digits=handler.mode==Pins.ENTER?"*".repeat(n):("0000"+handler.number.get()).substring(("0000"+handler.number.get()).length()-n);
            for(int i=0;i<4;i++)g.drawCenteredTextWithShadow(textRenderer,i<n?digits.substring(i,i+1):"_",x+44+22*i,y+41,MINT);
        }
        for(int i=0;i<12;i++){
            int a=x+18+40*(i%3),b=y+64+24*(i/3),v=BUTTONS[i];
            boolean active=v==button(mx,my);
            panel(g,a,b,38,22,active?0xff797681:STEEL,active?GOLD:LIGHT,0xff303336);
            g.drawCenteredTextWithShadow(textRenderer,v==10?"<":v==11?"OK":""+v,a+19,b+7,v==11?MINT:v==10?RED:WHITE);
        }
    }
    private void send(int n){
        if(client!=null&&client.interactionManager!=null)client.interactionManager.clickButton(handler.syncId,n);
    }
    private void pressure(){
        if((mouse||space)!=down){down=!down;send(down?20:21);}
    }
    public boolean mouseClicked(Click event,boolean twice){
        if(event.button()!=0)return true;
        if(handler.mode==Pins.PICK){mouse=true;pressure();}
        else{int v=button(event.x(),event.y());if(v>=0)send(v);}
        return true;
    }
    public boolean mouseReleased(Click event){
        if(event.button()==0){mouse=false;pressure();}
        return true;
    }
    public boolean keyPressed(KeyInput e){
        int k=e.key();
        if(k==256){close();return true;}
        if(handler.mode==Pins.PICK){if(k==32){space=true;pressure();}}
        else if(k>=48&&k<=57)send(k-48);
        else if(k>=320&&k<=329)send(k-320);
        else if(k==259)send(10);
        else if(k==257||k==335)send(11);
        return true;
    }
    public boolean keyReleased(KeyInput e){
        if(e.key()==32){space=false;pressure();}
        return true;
    }
}

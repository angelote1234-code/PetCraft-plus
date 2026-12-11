package com.minepets.mixin.client;

import com.minepets.InterfaceRules;
import com.minepets.client.SlotLayoutAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractMountInventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.HorseInventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the real vanilla horse screen, with a five-column scrolling viewport of existing cargo slots. */
@Mixin(AbstractMountInventoryScreen.class)
public abstract class ExpandedMountScreenMixin extends AbstractContainerScreen<AbstractMountInventoryMenu> {
    @Shadow @Final @Mutable protected int inventoryColumns;
    @Unique private static final Identifier mc$SCROLLER=Identifier.withDefaultNamespace("container/creative_inventory/scroller");
    @Unique private int mc$cargo,mc$row;
    @Unique private boolean mc$dragging;
    @Unique private int mc$trackButton=-1;
    protected ExpandedMountScreenMixin(AbstractMountInventoryMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    @Inject(method="<init>",at=@At("RETURN"))
    private void mc$initCargo(CallbackInfo ci){
        if(!(menu instanceof HorseInventoryMenu)||inventoryColumns<=5)return;
        int actual=inventoryColumns*3;
        if(menu.slots.size()!=2+actual+36)return; // don't alter foreign menu layouts
        mc$cargo=actual;
        inventoryColumns=5; // only the screen's sprite width; the actual menu still holds all slots
        mc$scrollTo(0);
    }
    @Unique private void mc$scrollTo(int row){
        mc$row=Math.max(0,Math.min(InterfaceRules.maxScroll(mc$cargo),row));
        for(int i=0;i<mc$cargo;i++){
            int n=InterfaceRules.visibleIndex(i,mc$row);
            SlotLayoutAccess slot=(SlotLayoutAccess)(Object)menu.getSlot(i+2);
            slot.minepets$layout(n<0?-10000:80+(n%5)*18,n<0?-10000:18+(n/5)*18,n>=0);
        }
        hoveredSlot=null;
    }
    @Unique private boolean mc$track(double x,double y){return mc$cargo>0&&x>=leftPos+176&&x<leftPos+192&&y>=topPos+17&&y<topPos+71;}
    @Unique private boolean mc$canScroll(){return !isQuickCrafting&&menu.getCarried().isEmpty();}
    @Unique private void mc$dragTo(double y){double fraction=(y-topPos-17-7.5)/39.0;mc$scrollTo((int)Math.round(Math.max(0,Math.min(1,fraction))*InterfaceRules.maxScroll(mc$cargo)));}
    @Inject(method="extractBackground",at=@At("RETURN"))
    private void mc$scrollbar(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float a,CallbackInfo ci){
        if(mc$cargo==0)return;
        int x=leftPos+177,y=topPos+17;
        graphics.fill(x,y,x+14,y+54,0xff373737);
        graphics.fill(x+1,y+1,x+13,y+53,0xff8b8b8b);
        int offset=Math.round(39f*mc$row/InterfaceRules.maxScroll(mc$cargo));
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,mc$SCROLLER,x+1,y+offset,12,15);
    }
    @Override public boolean mouseScrolled(double x,double y,double sx,double sy){
        if(mc$cargo>0&&sy!=0&&(mc$track(x,y)||isHovering(79,17,90,54,x,y))){
            if(mc$canScroll())mc$scrollTo(mc$row+(sy<0?1:-1));return true;
        }return super.mouseScrolled(x,y,sx,sy);
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean doubleClick){
        if(mc$track(event.x(),event.y())){mc$trackButton=event.button();mc$dragging=event.button()==0&&mc$canScroll();if(mc$dragging)mc$dragTo(event.y());return true;}
        return super.mouseClicked(event,doubleClick);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){
        if(mc$dragging){if(mc$canScroll())mc$dragTo(event.y());return true;}return super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event){
        if(mc$trackButton==event.button()){mc$dragging=false;mc$trackButton=-1;return true;}return super.mouseReleased(event);
    }
}

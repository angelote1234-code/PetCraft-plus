package com.minepets.client;
import com.minepets.ReleaseParrotPayload;
import com.minepets.Messages;
import com.minepets.Roads;
import com.minepets.RoadDriver;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import java.util.UUID;

public final class CompanionsClient implements ClientModInitializer {
    private static UUID roadMount, stoppedMount;
    private static float roadYaw,roadForward;
    private static RoadDriver driver;
    private static boolean lastLeft,lastRight;
    @Override public void onInitializeClient(){
        var category=KeyMapping.Category.register(Identifier.fromNamespaceAndPath("minepets","controls"));
        KeyMapping key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.minepets.release_parrot",InputConstants.Type.KEYBOARD,InputConstants.UNKNOWN.getValue(),category,0));
        KeyMapping road=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.minepets.road_autorun",InputConstants.Type.KEYBOARD,InputConstants.UNKNOWN.getValue(),category,1));
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(client.player==null||client.gui.screen()!=null){driver=null;roadMount=null;stoppedMount=null;return;}
            while(key.consumeClick())if(ClientPlayNetworking.canSend(ReleaseParrotPayload.TYPE))ClientPlayNetworking.send(ReleaseParrotPayload.INSTANCE);
            while(road.consumeClick())toggle(client.player);
        });
    }

    static void toggle(Player rider){
        if(roadMount!=null){
            stop(rider,"Conducción automática desactivada");
            return;
        }
        Entity mount=rider.getVehicle();
        if(!Roads.ridingType(mount)||mount.getControllingPassenger()!=rider){
            stop(rider,"Monta un animal compatible");
            return;
        }
        var lane=Roads.start(rider.level(),mount,rider.getYRot());
        if(lane==null){
            stop(rider,"No se detecta un camino delante");
            return;
        }
        stoppedMount=null;
        roadMount=mount.getUUID();
        driver=new RoadDriver(mount,lane);
        roadYaw=driver.yaw();
        roadForward=0;
        lastLeft=false;
        lastRight=false;
        rider.sendOverlayMessage(Messages.text("Conducción automática activada"));
    }
    public static boolean autoFor(Entity e){return roadMount!=null&&e.getUUID().equals(roadMount);}
    public static boolean stoppedFor(Entity e){return stoppedMount!=null&&e.getUUID().equals(stoppedMount);}
    public static boolean keepHeadingFor(Entity e){return autoFor(e)||stoppedFor(e);}
    private static void stop(Player rider,String text){
        driver=null;
        roadMount=null;
        stoppedMount=null;
        roadForward=0;
        rider.sendOverlayMessage(Messages.text(text));
    }
    private static void finish(Player rider){
        UUID mount=roadMount;
        stop(rider,"Fin del camino o camino no seguro");
        stoppedMount=mount;
    }
    public static boolean autoStep(Input input){
        Minecraft client=Minecraft.getInstance();
        if(client.player==null||client.gui.screen()!=null){
            driver=null;roadMount=null;stoppedMount=null;roadForward=0;
            return false;
        }
        return drive(client.player,input);
    }
    static boolean drive(Player rider,Input input){
        if(roadMount==null&&stoppedMount==null)return false;
        Entity mount=rider.getVehicle();
        boolean manual=input.forward()||input.backward()||input.jump()||input.shift();
        boolean lost=mount==null||mount.getControllingPassenger()!=rider||mount.isInLava();
        if(roadMount==null){
            if(lost||!stoppedFor(mount)||manual||input.left()||input.right())stoppedMount=null;
            return false;
        }
        if(lost||!autoFor(mount)||manual){
            stop(rider,"Conducción automática desactivada");
            return false;
        }
        int request=input.left()==input.right()?0:input.left()&&!lastLeft?-1:input.right()&&!lastRight?1:0;
        lastLeft=input.left();lastRight=input.right();
        boolean pending=request!=0||driver.queued()!=0;
        if(!driver.step(mount,request)){finish(rider);return true;}
        roadYaw=driver.yaw();
        roadForward=driver.forward();
        if(pending&&driver.queued()==0)rider.sendOverlayMessage(Messages.text("Desvío seleccionado"));
        else if(request!=0)rider.sendOverlayMessage(Messages.text(request<0?"Siguiente desvío: izquierda":"Siguiente desvío: derecha"));
        return true;
    }
    public static float roadYaw(){return roadYaw;}
    public static float roadForward(){return roadForward;}
}

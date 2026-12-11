package com.minepets;
import com.evandev.redomesticate.registry.ModItems;
import com.evandev.redomesticate.content.item.DeedOfOwnershipItem;
import com.evandev.redomesticate.util.NbtCompat;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import java.util.UUID;

/** Server-authoritative, one-use title. Reissuing invalidates older copies. */
public final class Deeds {
    private Deeds() {}
    public static boolean isDeed(ItemStack s){return s.is(ModItems.DEED_OF_OWNERSHIP.get());}
    public static void interact(ServerLevel l,Player p,Mob a,ItemStack s){
        if(!Main.pet(a)||!a.isAlive()||Main.num(a,"critical")>0||a.isVehicle()||a.isPassenger()){Main.message(p,"Mascota no disponible");return;}
        UUID owner=BaseIntegration.ownerId(a);if(owner==null)return;
        if(!DeedOfOwnershipItem.isBound(s)){
            if(!owner.equals(p.getUUID())){Main.message(p,"No es tu mascota");return;}
            String nonce=UUID.randomUUID().toString();Main.put(a,"deedNonce",nonce);
            CompoundTag tag=new CompoundTag();tag.putBoolean("HasBoundEntity",true);tag.putString("BoundEntityName",a.getName().getString());
            NbtCompat.putUUID(tag,"BoundEntityUUID",a.getUUID());tag.putString("Issuer",owner.toString());tag.putString("Nonce",nonce);
            s.set(DataComponents.CUSTOM_DATA,CustomData.of(tag));Main.message(p,"Certificado vinculado: entrégaselo al nuevo dueño");return;
        }
        CompoundTag tag=s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        String nonce=NbtCompat.getString(tag,"Nonce");
        if(!CompanionState.validDeed(a.getUUID().toString(),String.valueOf(NbtCompat.getUUID(tag,"BoundEntityUUID")),owner.toString(),NbtCompat.getString(tag,"Issuer"),nonce,Main.read(a,"deedNonce",""))){Main.message(p,"Certificado inválido o caducado");return;}
        if(owner.equals(p.getUUID())){Main.message(p,"Entrega el certificado a otro jugador");return;}
        Recovery.cancel(l,a.getUUID());PetRegistry.cancelSummon(a.getUUID());Main.setOwner(a,p);Main.put(a,"home","");Main.put(a,"dimension","");Main.num(a,"lostSince",0);Main.num(a,"homeNotice",0);Main.mode(a,"WAIT");a.setTarget(null);
        PetRegistry.observe(l,a);s.shrink(1);Main.message(p,"Ahora es tu mascota");
    }
}

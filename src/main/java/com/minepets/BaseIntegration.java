package com.minepets;

import com.evandev.redomesticate.api.ICommandableMob;
import com.evandev.redomesticate.api.ITameableEntity;
import com.evandev.redomesticate.api.PetCommand;
import com.evandev.redomesticate.content.entity.ai.goal.FollowOwner2Goal;
import com.evandev.redomesticate.content.entity.ai.goal.Sit2Goal;
import com.evandev.redomesticate.mixin.accessor.MobAccessor;
import com.evandev.redomesticate.util.TameableUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import java.util.*;

/** Bridge between legacy MineCompanions tags and Redomesticate's persistent pet state. */
public final class BaseIntegration {
    private static final Set<String> LAND = Set.of("wolf", "cat", "fox", "pig", "chicken", "cow", "sheep", "rabbit", "ocelot");
    private static final Set<Mob> installed = Collections.newSetFromMap(new WeakHashMap<>());
    private BaseIntegration() {}
    static void clearRuntime(){installed.clear();}
    public static UUID ownerId(Entity e) {
        if(e instanceof OwnableEntity own && own.getOwnerReference()!=null) return own.getOwnerReference().getUUID();
        try { return UUID.fromString(Main.read(e,"owner","")); } catch(IllegalArgumentException ignored) {}
        return e instanceof ITameableEntity t ? t.redomesticate$getTameOwnerUUID() : null;
    }
    public static boolean isBasePet(Entity e) {
        return e instanceof ITameableEntity t && t.redomesticate$isTame() && ownerId(e)!=null;
    }
    public static LivingEntity owner(Entity e) {
        if(e instanceof OwnableEntity own && own.getOwner()!=null) return own.getOwner();
        UUID id=ownerId(e);
        return id!=null && e.level() instanceof ServerLevel l ? l.getPlayerByUUID(id) : null;
    }
    static void ownerChanged(Entity e, Player p) {
        if(e instanceof ITameableEntity t) {
            t.redomesticate$setTame(true);
            t.redomesticate$setTameOwnerUUID(p.getUUID());
        }
        if(e instanceof Mob mob) sync(mob);
    }
    static void command(Mob a,String mode) {
        if(a instanceof ICommandableMob c) {
            PetCommand cmd = switch(mode) { case "FOLLOW","CAVE","CLOSE" -> PetCommand.FOLLOW; case "WAIT" -> PetCommand.SIT; default -> PetCommand.WANDER; };
            if(c.redomesticate$getPetCommand()!=cmd) c.redomesticate$setPetCommand(cmd);
        }
    }
    public static boolean usesBaseFollow(Entity e) {return LAND.contains(Main.kind(e)) && Main.pet(e);}
    public static boolean allowBaseFollow(Mob a) {return usesBaseFollow(a) && Main.baseFollowAllowed(a);}
    public static void sync(Mob a) {
        if(!(a.level() instanceof ServerLevel) || !Main.pet(a)) return;
        UUID id=ownerId(a); if(id==null)return;
        if(a instanceof ITameableEntity t) {
            if(!t.redomesticate$isTame())t.redomesticate$setTame(true);
            if(!id.equals(t.redomesticate$getTameOwnerUUID()))t.redomesticate$setTameOwnerUUID(id);
        }
        command(a,Main.num(a,"critical")>0?"WAIT":Main.mode(a));
        if(installed.add(a) && !SpecialPets.passive(a)) {
            var goals=((MobAccessor)a).redomesticate$getGoalSelector();
            // Preserve vanilla combat, breeding and movement controllers. Replace only owner-follow navigation.
            if(Main.type(a,"fox")) a.removeAllGoals(g -> Set.of("AvoidEntityGoal","SleepGoal","SitAndLookDownGoal").contains(g.getClass().getSimpleName()));
            boolean pig=Main.type(a,"pig");
            if(usesBaseFollow(a))goals.addGoal(3,new FollowOwner2Goal(a,pig?1.0:1.2,pig?5.0f:2.0f,pig?4.0f:1.4f,false));
            if(!(a instanceof TamableAnimal)) goals.addGoal(1,new Sit2Goal(a));
        }
    }
    public static boolean canQueueLantern(Entity e) {
        if(!Main.supported(e)) return true;
        return Main.pet(e) && ownerId(e)!=null && !e.isVehicle() && !e.isPassenger() && Main.num(e,"critical")==0
                && !Main.type(e,"llama") && !Main.type(e,"trader_llama") && Main.mode(e).equals("FOLLOW");
    }
    /** Move the existing UUID only. Never serialize/discard/recreate a living pet. */
    public static boolean recallAtLantern(ServerLevel level, Entity e, UUID owner, BlockPos lantern) {
        if(!(e instanceof Mob mob) || !e.isAlive() || e.isRemoved() || e.isVehicle() || e.isPassenger() || owner==null) return false;
        if(!owner.equals(ownerId(e)) || !TameableUtils.isTamed(e) || !TameableUtils.shouldUnloadToLantern(mob)) return false;
        Player p=level.getPlayerByUUID(owner); if(p==null || !p.isAlive() || p.isSpectator() || p.distanceToSqr(lantern.getX()+.5,lantern.getY()+.5,lantern.getZ()+.5)>4096) return false;
        if(Main.num(e,"critical")>0 || PetRegistry.hasSummonJob(e.getUUID())) return false;
        if(e.blockPosition().distSqr(lantern)<=576) return false;
        BlockPos at=Recovery.landing(level,mob,lantern.above()); if(at==null)return false;
        mob.getNavigation().stop();
        if(!mob.teleportTo(level,at.getX()+.5,at.getY(),at.getZ()+.5,Set.of(),mob.getYRot(),mob.getXRot(),false))return false;
        if(Main.supported(mob)) { Recovery.cancel(level,mob.getUUID());Main.mode(mob,"WAIT");Main.num(mob,"lostSince",0);PetRegistry.observe(level,mob); }
        else if(mob instanceof ICommandableMob c)c.redomesticate$setPetCommand(PetCommand.SIT);
        return true;
    }
}

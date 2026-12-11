package com.minepets;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import java.util.*;

/** Special companions use their original vanilla entity and persistent tags. */
public final class SpecialPets {
    private SpecialPets() {}
    public static boolean passive(Entity e){return !Main.read(e,"owner","").isEmpty()&&(Main.type(e,"wither")||Main.type(e,"slime")||Main.type(e,"enderman"));}
    public static boolean miniature(Entity e){return Main.num(e,"mini")==1&&Set.of("pig","chicken","cow","sheep").contains(Main.kind(e));}
    public static boolean farmBaby(Entity e){return e instanceof AgeableMob a&&a.isBaby()&&Set.of("pig","cow","sheep","chicken").contains(Main.kind(e));}
    public static boolean specialFood(Entity e,ItemStack s){
        return Main.type(e,"enderman")&&s.is(Items.BLAZE_POWDER)||Main.type(e,"pig")&&s.is(Items.GOLDEN_CARROT)||farmBaby(e)&&(Main.type(e,"chicken")?s.is(Items.TORCHFLOWER_SEEDS):s.is(Items.GOLDEN_APPLE));
    }
    static boolean interact(ServerLevel l,Player p,Mob a,ItemStack stack){
        String kind=Main.kind(a);
        // Trap skeleton horses may be tamed without an assigned player. Claim only an unowned one.
        if(kind.equals("skeleton_horse")&&stack.is(Main.MARKER)&&a instanceof net.minecraft.world.entity.animal.equine.AbstractHorse h&&h.isTamed()&&Main.read(a,"owner","").isEmpty()&&(!(a instanceof OwnableEntity own)||own.getOwnerReference()==null)){
            Main.setOwner(a,p);Main.mode(a,"FOLLOW");PetRegistry.observe(l,a);Main.message(p,"Ahora es tu mascota; vuelve a usar el marcador para fijar su hogar");return true;
        }
        if(farmBaby(a)&&!Main.pet(a)&&stack.is(Items.GOLDEN_DANDELION)){
            // Apply the original synced age-lock state; record it persistently too.
            AgeableMob baby=(AgeableMob)a;
            if(l.getGameTime()<Main.num(a,"flowerNext"))return true;
            boolean locked=!baby.isAgeLocked();
            ((AgeLockAccess)baby).minepets$setAgeLocked(locked);
            Main.num(a,"flower",locked?1:0);Main.num(a,"flowerNext",l.getGameTime()+20);
            if(!locked){Main.num(a,"specialProgress",0);Main.num(a,"specialNeeded",0);Main.put(a,"candidate","");}
            Main.consume(p,stack);return true;
        }
        if(Main.pet(a)){
            if(kind.equals("pig")&&miniature(a)&&Main.owned(a,p)&&stack.is(Items.SADDLE)&&a.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()){a.setItemSlot(EquipmentSlot.SADDLE,stack.copyWithCount(1));Main.consume(p,stack);return true;}
            if(kind.equals("pig")&&miniature(a)&&Main.owned(a,p)&&stack.isEmpty()&&!p.isShiftKeyDown()&&!a.isVehicle()&&!a.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()){if(!p.startRiding(a,true,true))Main.message(p,"No puedes montar al cerdo ahora");return true;}
            if(Main.owned(a,p)&&kind.equals("wither")&&stack.is(Items.SOUL_SAND)&&a.getHealth()<a.getMaxHealth()){
                Main.consume(p,stack);a.heal(4);Main.hearts(l,a);return true;
            }
            if(miniature(a)&&stack.is(Items.GOLDEN_DANDELION))return true;
            if(Main.owned(a,p)&&a.getHealth()<a.getMaxHealth()&&((kind.equals("enderman")&&stack.is(Items.BLAZE_POWDER))||(kind.equals("slime")&&stack.is(Items.SLIME_BALL))||(kind.equals("bee")&&a instanceof net.minecraft.world.entity.animal.Animal foodAnimal&&foodAnimal.isFood(stack)))){
                Main.consume(p,stack);a.heal(2);Main.hearts(l,a);return true;
            }
            // Miniature pigs retain vanilla saddle and carrot-stick controls; feeding cannot age them up.
            if(miniature(a)&&a instanceof net.minecraft.world.entity.animal.Animal animal&&animal.isFood(stack)){
                if(Main.owned(a,p)&&a.getHealth()<a.getMaxHealth()){Main.consume(p,stack);a.heal(2);Main.hearts(l,a);}return true;
            }
            return false;
        }
        boolean wither=kind.equals("wither")&&stack.is(Items.NETHER_STAR),pig=kind.equals("pig")&&stack.is(Items.GOLDEN_CARROT),slime=kind.equals("slime")&&stack.is(Items.SLIME_BALL)&&a instanceof Slime small&&small.getSize()==1;
        boolean enderman=kind.equals("enderman")&&stack.is(Items.BLAZE_POWDER);
        boolean bee=kind.equals("bee")&&stack.is(Items.HONEYCOMB);
        boolean babyLocked=farmBaby(a)&&((AgeableMob)a).isAgeLocked();
        if(babyLocked)Main.num(a,"flower",1);
        boolean miniFarm=babyLocked&&((kind.equals("chicken")&&stack.is(Items.TORCHFLOWER_SEEDS))||((kind.equals("cow")||kind.equals("sheep"))&&stack.is(Items.GOLDEN_APPLE)));
        if(pig&&a instanceof AgeableMob baby&&baby.isBaby()&&!babyLocked)return false;
        if(!wither&&!pig&&!slime&&!enderman&&!bee&&!miniFarm)return false;
        if(!a.isAlive()||a.isPassenger()||a.isVehicle())return true;
        if(wither&&a instanceof WitherBoss w&&w.getInvulnerableTicks()>0){Main.message(p,"Espera a que termine de aparecer");return true;}
        if(wither&&!PetRegistry.witherAvailable(l)){Main.message(p,"El límite de mini Withers del mundo está completo");return true;}
        if(l.getGameTime()<Main.num(a,"specialNext"))return true;
        Main.num(a,"specialNext",l.getGameTime()+10);
        // Clear legacy fixed-count/candidate state: each valid feed is an independent roll.
        Main.put(a,"candidate","");Main.put(a,"specialProgress","");Main.put(a,"specialNeeded","");
        Main.consume(p,stack);
        if(!CompanionState.tameRoll(kind,l.getRandom().nextDouble())){
            if(enderman){
                // No player projectile: relocate only this same entity to a loaded safe nearby landing.
                a.setTarget(null);
                for(int i=0;i<12;i++){double angle=l.getRandom().nextDouble()*Math.PI*2;double radius=4+l.getRandom().nextDouble()*4;
                    BlockPos spot=BlockPos.containing(a.getX()+Math.cos(angle)*radius,a.getY(),a.getZ()+Math.sin(angle)*radius);
                    BlockPos safe=Recovery.landing(l,a,spot);
                    if(safe!=null&&l.getFluidState(safe).isEmpty()){a.teleportTo(l,safe.getX()+.5,safe.getY(),safe.getZ()+.5,Set.of(),a.getYRot(),a.getXRot(),false);break;}
                }
            }else if(!miniFarm&&!(pig&&babyLocked))l.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE,a.getX(),a.getEyeY(),a.getZ(),4,.3,.2,.3,.01);
            return true;
        }
        Main.hearts(l,a);
        Main.setOwner(a,p);Main.mode(a,"FOLLOW");a.setPersistenceRequired();a.setTarget(null);
        if(wither){a.setSilent(true);a.setNoAi(true);a.setNoGravity(true);a.getAttribute(Attributes.SCALE).setBaseValue(.30);a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40);a.getAttribute(Attributes.ARMOR).setBaseValue(0);a.setHealth(40);if(a instanceof WitherBoss w){w.setInvulnerableTicks(0);for(int i=0;i<3;i++)w.setAlternativeTarget(i,0);}}
        if(slime){prepareSlime(a);a.setNoGravity(false);a.setSilent(true);a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(8);a.setHealth(8);}
        if(enderman){a.setSilent(true);a.setNoAi(true);a.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);a.setHealth(20);}
        if(miniFarm||pig&&babyLocked){Main.num(a,"mini",1);((AgeableMob)a).setAge(-24000);Main.message(p,"¡Has descubierto una mascota miniatura!");}
        Main.put(a,"candidate","");PetRegistry.observe(l,a);Main.message(p,"Ahora es tu mascota");return true;
    }
    static void maintain(Mob a){
        if(miniature(a)&&a instanceof AgeableMob baby&&baby.getAge()>-23000)baby.setAge(-24000);
        if(passive(a)){
            a.setTarget(null);if(!(a instanceof Slime))a.setNoAi(true);
            if(a instanceof Slime){prepareSlime(a);a.setNoGravity(false);a.setSilent(true);}
            if(a instanceof WitherBoss w){w.setSilent(true);w.setNoGravity(true);for(int i=0;i<3;i++)w.setAlternativeTarget(i,0);}
            if(a.level() instanceof ServerLevel l&&(Main.type(a,"wither")||Main.type(a,"slime"))&&l.getGameTime()>=Main.num(a,"petSoundNext")){
                Main.num(a,"petSoundNext",l.getGameTime()+400+l.getRandom().nextInt(401));
                l.playSound(null,a.blockPosition(),Main.type(a,"wither")?SoundEvents.WITHER_AMBIENT:SoundEvents.SLIME_SQUISH_SMALL,SoundSource.NEUTRAL,.18f,1.05f);
            }
        }
    }
    private static final Set<Mob> preparedSlimes=Collections.newSetFromMap(new WeakHashMap<>());
    private static void prepareSlime(Mob a){
        if(preparedSlimes.add(a))a.removeAllGoals(g->true);
        a.setNoAi(false);
    }
    // Explicit movement for peaceful hostile pets; noAI stops vanilla hostile goals.
    private record Motion(Mob mob, Vec3 target){}
    private static final Map<ServerLevel,Map<UUID,Motion>> motions=new WeakHashMap<>();
    static void rest(Mob a){if(a.level() instanceof ServerLevel l){var map=motions.get(l);if(map!=null)map.remove(a.getUUID());
            // Keep a waiting Wither off the floor without climbing indefinitely.
            if(Main.type(a,"wither")&&l.getBlockCollisions(a,a.getBoundingBox().move(0,-.65,0)).iterator().hasNext()&&l.noCollision(a,a.getBoundingBox().move(0,.15,0)))a.move(MoverType.SELF,new Vec3(0,.15,0));
        }if(a instanceof Slime){a.getMoveControl().setWait();a.setSpeed(0);}
        Vec3 v=a.getDeltaMovement();a.setDeltaMovement(0,Main.type(a,"wither")?0:v.y,0);}
    public static void lure(Mob a,Vec3 target){move(a,target);}
    static void move(Mob a,Vec3 target){if(a.level() instanceof ServerLevel l){motions.computeIfAbsent(l,k->new HashMap<>()).put(a.getUUID(),new Motion(a,target));}}
    static void clearRuntime(){motions.clear();preparedSlimes.clear();}
    static void tickMotion(ServerLevel l){
        var map=motions.get(l);if(map==null)return;
        for(var it=map.values().iterator();it.hasNext();){Motion m=it.next();Mob a=m.mob;
            if(!a.isAlive()||a.isRemoved()||a.level()!=l||!passive(a)||Main.num(a,"critical")>0||a.isPassenger()||a.isVehicle()||!l.hasChunkAt(a.blockPosition())||!Main.mode(a).equals("FOLLOW")&&!Main.mode(a).equals("HOME")&&!Main.mode(a).equals("FREE")){it.remove();continue;}
            step(l,a,m.target);
        }
    }
    private static float turn(float from,float to,float max){float d=InterfaceRules.angleDelta(to,from);return from+Math.max(-max,Math.min(max,d));}
    private static void face(Mob a,Vec3 at){
        double dx=at.x-a.getX(),dz=at.z-a.getZ(),dy=at.y-a.getEyeY();
        double distance=Math.sqrt(dx*dx+dz*dz);
        if(distance<.05)return;
        float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz)),pitch=(float)-Math.toDegrees(Math.atan2(dy,distance));
        float body=turn(a.getYRot(),yaw,12),head=turn(a.getYHeadRot(),yaw,18);
        a.setYRot(body);a.setYBodyRot(body);a.setYHeadRot(head);a.setXRot(turn(a.getXRot(),Math.max(-45,Math.min(45,pitch)),10));
    }
    private static void step(ServerLevel l,Mob a,Vec3 target){
        boolean flying=Main.type(a,"wither"),enderman=Main.type(a,"enderman");
        Vec3 diff=target.subtract(a.position());
        if(a instanceof Slime slime){
            // Use the original cube move controller, which jumps, squishes and lands with vanilla physics.
            Vec3 horizontal=new Vec3(diff.x,0,diff.z);double distance=horizontal.length();
            if(distance>1.6){
                Vec3 direction=horizontal.normalize();BlockPos next=BlockPos.containing(a.position().add(direction.scale(.7)));
                if(Main.safe(l,next)&&l.noCollision(a,a.getBoundingBox().move(direction.x*.35,.35,direction.z*.35))){
                    if(a.getMoveControl() instanceof SlimeControl ctrl){ctrl.minepets$direction((float)Math.toDegrees(Math.atan2(-direction.x,direction.z)),false);ctrl.minepets$movement(1.0);return;}
                }
            }
            a.getMoveControl().setWait();a.setSpeed(0);return;
        }
        if(enderman){
            LivingEntity owner=Main.owner(a);
            boolean following=Main.mode(a).equals("FOLLOW")&&owner!=null&&owner.isAlive()&&owner.level()==l&&!owner.isSpectator()&&!owner.isFallFlying();
            boolean lured=Main.num(a,"lureUntil")>l.getGameTime();
            if(following&&!lured&&Main.allowFollowTeleport(a)&&CompanionState.endermanBlinkDue(a.distanceToSqr(owner),l.getGameTime(),Main.num(a,"blinkNext"))){
                Main.num(a,"blinkNext",l.getGameTime()+20);
                // Keep a little distance from the owner, and never force-load a chunk or land in water.
                double angle=l.getRandom().nextDouble()*Math.PI*2;
                for(int i=0;i<4;i++){
                    double theta=angle+i*Math.PI/2;
                    BlockPos spot=BlockPos.containing(owner.getX()+Math.cos(theta)*2.5,owner.getY(),owner.getZ()+Math.sin(theta)*2.5);
                    BlockPos safe=Recovery.landing(l,a,spot);
                    if(safe==null||!l.getFluidState(safe).isEmpty())continue;
                    Vec3 at=Vec3.atBottomCenterOf(safe);double d=at.distanceToSqr(owner.position());
                    if(d<2.25||d>12.25)continue;
                    if(a.teleportTo(l,at.x,at.y,at.z,Set.of(),a.getYRot(),a.getXRot(),false)){
                        a.setDeltaMovement(Vec3.ZERO);face(a,new Vec3(owner.getX(),owner.getEyeY(),owner.getZ()));return;
                    }
                }
            }
            // Preserve previous long-range relocation for explicit HOME and FREE targets.
            if(!following&&!Main.mode(a).equals("FOLLOW")&&diff.lengthSqr()>64&&l.getGameTime()>=Main.num(a,"blinkNext")){
                Main.num(a,"blinkNext",l.getGameTime()+20);
                BlockPos safe=Recovery.landing(l,a,BlockPos.containing(target));
                if(safe!=null&&a.teleportTo(l,safe.getX()+.5,safe.getY(),safe.getZ()+.5,Set.of(),a.getYRot(),a.getXRot(),false))return;
            }
            if(following&&!lured)face(a,new Vec3(owner.getX(),owner.getEyeY(),owner.getZ()));
            else if(diff.horizontalDistanceSqr()>.04)face(a,target.add(0,1.5,0));
        }
        double horizontalDistance=Math.sqrt(diff.horizontalDistanceSqr());
        Vec3 horizontal=new Vec3(diff.x,0,diff.z);
        double stop=flying?1.4:1.6;
        if(horizontalDistance>stop)horizontal=horizontal.normalize().scale(Math.min(flying?.15:enderman?.14:.095,(horizontalDistance-stop)*.20));else horizontal=Vec3.ZERO;
        double y=flying?Math.max(-.12,Math.min(.12,diff.y*.18)):0;
        Vec3 delta=new Vec3(horizontal.x,y,horizontal.z);
        BlockPos ahead=BlockPos.containing(a.position().add(delta));
        if(!Main.safe(l,ahead)){a.setDeltaMovement(Vec3.ZERO);return;}
        if(!l.noCollision(a,a.getBoundingBox().move(delta))){
            if(flying&&l.noCollision(a,a.getBoundingBox().move(0,.15,0)))delta=new Vec3(0,.15,0);
            else if(!flying&&a.onGround()&&l.noCollision(a,a.getBoundingBox().move(horizontal.x,.5,horizontal.z))){a.setDeltaMovement(0,.35,0);return;}
            else return;
        }
        if(flying){a.setDeltaMovement(Vec3.ZERO);a.move(MoverType.SELF,delta);}
        else{a.move(MoverType.SELF,delta);}
        if(!enderman&&horizontal.lengthSqr()>0.0001)a.setYRot((float)Math.toDegrees(Math.atan2(-horizontal.x,horizontal.z)));
    }
}

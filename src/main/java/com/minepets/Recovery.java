package com.minepets;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.io.*;
import java.util.*;

/** Stores only the UUID and location of the original animal, never a copy of its NBT. */
public final class Recovery {
    public static final long LOST_TICKS=CompanionState.LOST_TICKS;
    private static final Map<UUID,List<String>> notices=new HashMap<>();
    private record Pending(String dimension,long position,long due){}
    private static final Map<UUID,Pending> pending=new LinkedHashMap<>();
    private static UUID active;
    private static long started;
    private static boolean stopping,dirty;
    private static Path file;
    private static final System.Logger LOG=System.getLogger("PetCraft/Recovery");
    private static long clock(MinecraftServer s){return s.overworld().getGameTime();}
    public static void register(){
        ServerLifecycleEvents.SERVER_STARTED.register(s->{pending.clear();notices.clear();active=null;stopping=false;dirty=false;file=s.getWorldPath(LevelResource.ROOT).resolve("minecompanions-recovery.properties");load();});
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{stopping=true;save();});
        ServerEntityEvents.ENTITY_UNLOAD.register((e,l)->{
            if(stopping||!(e instanceof Mob)||!Main.pet(e)||!e.isAlive()||e.isVehicle()||e.isPassenger()||Main.num(e,"critical")!=0||Main.read(e,"home","").isEmpty())return;
            if(e.getRemovalReason()!=null&&e.getRemovalReason()!=Entity.RemovalReason.UNLOADED_TO_CHUNK)return;
            String mode=Main.mode(e);if(!CompanionState.followsOwner(mode)&&!mode.equals("HOME"))return;
            long due=clock(l.getServer())+(mode.equals("HOME")?0:LOST_TICKS);
            long lost=Main.num(e,"lostSince");if(lost>0)due=clock(l.getServer())+Math.max(0,LOST_TICKS-(l.getGameTime()-lost));
            due=Math.max(due,clock(l.getServer())+Math.max(0,Main.num(e,"recoveryRetry")-l.getGameTime()));
            if(!pending.containsKey(e.getUUID())){pending.put(e.getUUID(),new Pending(Main.dimension(l),e.blockPosition().asLong(),due));dirty=true;}
        });
        ServerTickEvents.END_SERVER_TICK.register(Recovery::tick);
    }
    public static void cancel(ServerLevel l,UUID id){if(pending.remove(id)!=null)dirty=true;if(id.equals(active))active=null;}
    public static void request(ServerLevel l,Entity e){if(Main.read(e,"home","").isEmpty()||Main.num(e,"recoveryRetry")>l.getGameTime())return;if(!pending.containsKey(e.getUUID())){pending.put(e.getUUID(),new Pending(Main.dimension(l),e.blockPosition().asLong(),clock(l.getServer())));dirty=true;}}
    private static ServerLevel level(MinecraftServer s,String dimension){for(ServerLevel l:s.getAllLevels())if(Main.dimension(l).equals(dimension))return l;return null;}
    private static void tick(MinecraftServer s){
        long now=clock(s);if(stopping||now%20!=0)return;
        for(var it=notices.entrySet().iterator();it.hasNext();){var entry=it.next();var p=s.getPlayerList().getPlayer(entry.getKey());if(p!=null){for(String msg:entry.getValue())p.sendSystemMessage(net.minecraft.network.chat.Component.literal(msg));it.remove();dirty=true;}}
        for(var entry:new ArrayList<>(pending.entrySet())){Pending job=entry.getValue();if(job.due>now+LOST_TICKS){pending.put(entry.getKey(),new Pending(job.dimension,job.position,now+LOST_TICKS));dirty=true;}}
        if(active==null){for(var en:pending.entrySet())if(en.getValue().due<=now){active=en.getKey();started=now;break;}}
        if(active!=null){UUID id=active;Pending job=pending.get(id);if(job==null){active=null;}else{
            ServerLevel source=level(s,job.dimension);Entity e=null;
            for(ServerLevel l:s.getAllLevels()){e=l.getEntity(id);if(e!=null){source=l;break;}}
            if(source==null){finish(id);}else if(e==null){
                // Vanilla portal ticket expires automatically. No permanent force-loads or entity cloning.
                if(now==started)source.getChunkSource().addTicketWithRadius(TicketType.PORTAL,ChunkPos.containing(BlockPos.of(job.position)),2);
                if(now-started>=280){finish(id);LOG.log(System.Logger.Level.WARNING,"Could not reload pet "+id);}
            }else if(PetRegistry.hasSummonJob(id)){finish(id);}
            else if(!(e instanceof Mob mob)||!Main.pet(e)||!e.isAlive()||e.isVehicle()||e.isPassenger()||Main.num(e,"critical")!=0){finish(id);}
            else {
                String mode=Main.mode(e);LivingEntity owner=Main.owner(e);
                if(mode.equals("CAVE")&&owner!=null&&owner.level()==source&&Main.inCave(source,owner)){finish(id);}
                else if(!mode.equals("HOME")&&(!CompanionState.followsOwner(mode)||owner!=null&&owner.level()==source&&owner.isAlive()&&e.distanceToSqr(owner)<=144)){finish(id);}
                else {
                    ServerLevel dest=level(s,Main.read(e,"dimension",""));BlockPos b=dest==null?null:Main.home(e,dest);
                    if(b==null){finish(id);}else {
                        if(!dest.hasChunkAt(b)){if(now-started<280)dest.getChunkSource().addTicketWithRadius(TicketType.PORTAL,ChunkPos.containing(b),2);}
                        else {BlockPos safe=landing(dest,mob,b);if(safe!=null){
                            mob.getNavigation().stop();
                            if(mob.teleportTo(dest,safe.getX()+.5,safe.getY(),safe.getZ()+.5,Set.of(),mob.getYRot(),mob.getXRot(),false)){
                                Entity arrived=dest.getEntity(id);if(arrived instanceof Mob a){arrived(dest,a);}finish(id);
                            }
                        }}
                        if(id.equals(active)&&now-started>=280){Main.num(e,"recoveryRetry",source.getGameTime()+6000);finish(id);LOG.log(System.Logger.Level.WARNING,"No safe loaded home for pet "+id);}
                    }
                }
            }
        }}
        if(dirty)save();
    }
    static void arrived(ServerLevel l,Mob a){
        Main.mode(a,"WAIT");Main.num(a,"lostSince",0);PetRegistry.observe(l,a);
        UUID owner=BaseIntegration.ownerId(a);if(owner!=null){String msg="Tu mascota "+a.getName().getString()+" te espera en casa.";var p=l.getServer().getPlayerList().getPlayer(owner);if(p!=null)p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.minepets.home.arrived",a.getName()));else{notices.computeIfAbsent(owner,k->new ArrayList<>()).add(msg);dirty=true;}}
    }
    static BlockPos landing(ServerLevel l,Mob a,BlockPos b){
        for(int r=0;r<=3;r++)for(int dy:new int[]{0,1,-1,2,-2})for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
            if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;BlockPos p=b.offset(dx,dy,dz);
            if(!Main.safe(l,p)||!l.hasChunkAt(p.below())||!l.hasChunkAt(p.above()))continue;
            if(Main.aquatic(a)){if(l.getFluidState(p).isEmpty()||l.getBlockState(p).is(net.minecraft.world.level.block.Blocks.LAVA))continue;}
            else if(!l.getFluidState(p).isEmpty()||l.getBlockState(p.below()).getCollisionShape(l,p.below()).isEmpty())continue;
            var box=a.getBoundingBox().move(p.getX()+.5-a.getX(),p.getY()-a.getY(),p.getZ()+.5-a.getZ());
            boolean loaded=true;for(double x:new double[]{box.minX,box.maxX})for(double z:new double[]{box.minZ,box.maxZ})if(!l.hasChunkAt(BlockPos.containing(x,p.getY(),z)))loaded=false;
            if(loaded&&l.noCollision(a,box))return p;
        }return null;
    }
    private static void finish(UUID id){pending.remove(id);dirty=true;active=null;}
    private static void load(){if(file==null||!Files.isRegularFile(file))return;Properties p=new Properties();try(InputStream in=Files.newInputStream(file)){p.load(in);for(String k:p.stringPropertyNames())try{if(k.startsWith("notice.")){UUID owner=UUID.fromString(k.substring(7));notices.put(owner,new ArrayList<>(Arrays.asList(p.getProperty(k).split("\\n"))));continue;}String[] a=p.getProperty(k).split(";",3);pending.put(UUID.fromString(k),new Pending(a[0],Long.parseLong(a[1]),Long.parseLong(a[2])));}catch(RuntimeException ignored){}}catch(IOException ex){LOG.log(System.Logger.Level.WARNING,"Could not read recovery index",ex);}}
    private static void save(){if(!dirty||file==null)return;Properties p=new Properties();notices.forEach((id,ns)->p.setProperty("notice."+id,String.join("\n",ns)));pending.forEach((id,j)->p.setProperty(id.toString(),j.dimension+";"+j.position+";"+j.due));Path tmp=file.resolveSibling(file.getFileName()+".tmp");try{try(OutputStream out=Files.newOutputStream(tmp)){p.store(out,"PetCraft lost pets");}try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}dirty=false;}catch(IOException ex){LOG.log(System.Logger.Level.WARNING,"Could not save recovery index",ex);}}
}

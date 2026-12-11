package com.minepets;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.storage.LevelResource;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** A world-local index of original entities. Never stores or recreates entity NBT. */
public final class PetRegistry {
    private record Pet(UUID id,UUID owner,String kind,int number,String name,String details,String dimension,long pos,String mode,int health,int maxHealth,int rescues,boolean critical,long ready){}
    private record Job(UUID owner,UUID id,long start){}
    private static final Map<UUID,Pet> pets=new HashMap<>();
    private static final Map<String,Integer> counters=new HashMap<>();
    private static final Set<UUID> knownPlayers=new HashSet<>();
    private static final Map<UUID,Job> jobs=new LinkedHashMap<>();
    private static Path file;
    private static boolean dirty,stopping;
    private static final System.Logger LOG=System.getLogger("PetCraft/Pets");
    private static long clock(MinecraftServer s){return s.overworld().getGameTime();}
    private static UUID ownerId(Entity e){return BaseIntegration.ownerId(e);}
    static boolean hasSummonJob(UUID id){return jobs.containsKey(id);}
    static void cancelSummon(UUID id){jobs.remove(id);}
    public static void register(){
        ServerLifecycleEvents.SERVER_STARTED.register(s->{pets.clear();counters.clear();jobs.clear();knownPlayers.clear();dirty=false;stopping=false;file=s.getWorldPath(LevelResource.ROOT).resolve("minecompanions-pets.properties");load();});
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{stopping=true;save();});
        ServerEntityEvents.ENTITY_LOAD.register((e,l)->observe(l,e));
        ServerEntityEvents.ENTITY_UNLOAD.register((e,l)->{if(!stopping){if(e.getRemovalReason()==Entity.RemovalReason.DISCARDED){if(pets.remove(e.getUUID())!=null)dirty=true;}else observe(l,e);}});
        ServerLivingEntityEvents.AFTER_DEATH.register((e,source)->{if(pets.remove(e.getUUID())!=null)dirty=true;jobs.remove(e.getUUID());});
        ServerTickEvents.END_SERVER_TICK.register(PetRegistry::tick);
    }
    public static void observe(ServerLevel l,Entity e){
        if(!(e instanceof Mob a)||!Main.pet(a)||!a.isAlive())return;
        UUID owner=ownerId(a);if(owner==null)return;
        String kind=Main.kind(a),key=owner+":"+kind;Pet previous=pets.get(a.getUUID());
        int number=previous!=null&&previous.owner.equals(owner)&&previous.kind.equals(kind)?previous.number: counters.merge(key,1,Integer::sum);
        String name=a.getCustomName()==null?"":a.getCustomName().getString(),details="";
        if(a instanceof Wolf w)details="Collar: "+w.getCollarColor().getSerializedName()+" · "+w.getTexture().getPath().replace("textures/entity/wolf/","").replace(".png","");
        if(a instanceof Cat c)details="Collar: "+c.getCollarColor().getSerializedName()+" · "+c.getVariant().unwrapKey().map(k->k.identifier().getPath()).orElse("");
        if(SpecialPets.miniature(a))details="Miniatura";
        if(a instanceof Horse h)details="Pelaje: "+h.getVariant().name();
        long ready=Main.num(a,"summonReady");
        Pet p=new Pet(a.getUUID(),owner,kind,number,name,details,Main.dimension(l),a.blockPosition().asLong(),Main.mode(a),(int)Math.ceil(a.getHealth()),(int)Math.ceil(a.getMaxHealth()),Main.type(a,"wither")?0:Math.max(0,3-(int)Main.num(a,"uses")),Main.num(a,"critical")>0,ready);
        if(!p.equals(previous)){pets.put(p.id,p);dirty=true;}
    }
    private static void message(ServerPlayer p,String s){p.sendOverlayMessage(Messages.text(s));}
    private static String species(String kind){return switch(kind){case "rabbit"->"Conejo";case "frog"->"Rana";case "ocelot"->"Ocelote";case "wolf"->"Perro";case "cat"->"Gato";case "horse"->"Caballo";case "donkey"->"Burro";case "mule"->"Mula";case "llama","trader_llama"->"Llama";case "parrot"->"Loro";case "fox"->"Zorro";case "axolotl"->"Ajolote";case "camel"->"Camello";case "pig"->"Cerdo";case "skeleton_horse"->"Caballo esqueleto";case "slime"->"Mini Slime";case "wither"->"Mini Wither";case "chicken"->"Pollo";case "cow"->"Vaca";case "sheep"->"Oveja";case "bee"->"Abeja";case "enderman"->"Enderman";case "nautilus"->"Nautilus";case "zombie_nautilus"->"Nautilus zombi";default->kind;};}
    private static String title(Pet p){return p.name.isBlank()?species(p.kind)+" #"+p.number:p.name;}
    private static String status(Pet p){return p.critical?"Estado crítico":switch(p.mode){case "FOLLOW"->"Siguiendo";case "CLOSE"->"Seguir de cerca";case "WAIT"->"Esperando";case "HOME"->"Regresando a casa";case "CAVE"->"Modo cueva";default->"Libre";};}
    private static Item icon(String kind){return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("minecraft",kind+"_spawn_egg"));}
    private static ItemStack label(Item item,String name,String... lines){ItemStack s=new ItemStack(item);s.set(DataComponents.CUSTOM_NAME,Messages.text(name));s.set(DataComponents.LORE,new ItemLore(Arrays.stream(lines).map(x->Messages.text(x)).toList()));return s;}
    private static List<Pet> list(ServerPlayer p){return pets.values().stream().filter(a->a.owner.equals(p.getUUID())&&!a.kind.equals("llama")&&!a.kind.equals("trader_llama")).sorted(Comparator.comparing(Pet::kind).thenComparingInt(Pet::number)).toList();}
    public static void open(ServerPlayer p){
        for(ServerLevel l:((ServerLevel)p.level()).getServer().getAllLevels())for(Mob e:Main.loaded(l))if(Main.pet(e)&&p.getUUID().equals(ownerId(e)))observe(l,e);
        p.openMenu(new SimpleMenuProvider((id,inv,player)->new Selector(id,inv,p,new SimpleContainer(27)),Messages.text("Mis mascotas")));
    }
    // Compact vanilla three-row selector; virtual slots remain non-extractable.
    private static final class Selector extends ChestMenu {
        static final int PAGE_SIZE=18;
        final ServerPlayer owner;final SimpleContainer display;final List<UUID> visible=new ArrayList<>();int page=0;
        Selector(int id,Inventory inv,ServerPlayer p,SimpleContainer c){super(MenuType.GENERIC_9x3,id,inv,c,3);owner=p;display=c;refresh();}
        void refresh(){
            List<Pet> list=list(owner);int pages=Math.max(1,(list.size()+PAGE_SIZE-1)/PAGE_SIZE);
            page=Math.max(0,Math.min(page,pages-1));visible.clear();display.clearContent();
            long now=clock(((ServerLevel)owner.level()).getServer());
            for(int i=page*PAGE_SIZE;i<Math.min(list.size(),(page+1)*PAGE_SIZE);i++){
                Pet p=list.get(i);visible.add(p.id);List<String> info=new ArrayList<>();
                // Name/number plus a visual distinguishing detail only; show exceptional states if needed.
                if(!p.details.isBlank())info.add(p.details);
                if(p.critical)info.add("Estado crítico");
                else if(!p.dimension.equals(Main.dimension((ServerLevel)owner.level())))info.add("Otra dimensión");
                else if(p.ready>now)info.add("En recarga");
                display.setItem(i%PAGE_SIZE,label(icon(p.kind),title(p),info.toArray(String[]::new)));
            }
            if(page>0)display.setItem(18,label(Items.ARROW,"Página anterior"));
            display.setItem(22,label(Items.COMPASS,pages>1?"Página "+(page+1)+" / "+pages:"Actualizar"));
            if(page+1<pages)display.setItem(26,label(Items.ARROW,"Página siguiente"));
        }
        @Override public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
        @Override public void clicked(int slot,int button,ContainerInput input,Player player){
            if(player==owner&&input==ContainerInput.PICKUP&&(button==0||button==1)&&slot>=0&&slot<27){
                if(slot<visible.size()){UUID id=visible.get(slot);if(request(owner,id)){owner.closeContainer();return;}}
                else if(slot==18){page--;refresh();}else if(slot==22){refresh();}else if(slot==26){page++;refresh();}
            }broadcastFullState();
        }
    }
    private static boolean request(ServerPlayer p,UUID id){
        Pet pet=pets.get(id);ServerLevel l=(ServerLevel)p.level();MinecraftServer s=l.getServer();long now=clock(s);
        if(pet==null||pet.kind.equals("llama")||pet.kind.equals("trader_llama")||!pet.owner.equals(p.getUUID())||!p.isAlive()||p.isSpectator()){message(p,"Mascota no disponible");return false;}
        if(!pet.dimension.equals(Main.dimension(l))){message(p,"La mascota está en otra dimensión");return false;}
        if(pet.critical||pet.ready>now){message(p,pet.critical?"La mascota está en estado crítico":"Espera a que termine la recarga (60 s)");return false;}
        if(jobs.containsKey(id)||jobs.values().stream().anyMatch(j->j.owner.equals(p.getUUID()))){message(p,"Ya hay una llamada pendiente");return false;}
        if(jobs.size()>=2){message(p,"Demasiadas llamadas simultáneas; inténtalo de nuevo");return false;}
        Recovery.cancel(l,id);jobs.put(id,new Job(p.getUUID(),id,now));p.sendOverlayMessage(Component.translatable("message.minepets.summon.calling",title(pet)));return true;
    }
    public static boolean witherAvailable(ServerLevel l){
        rememberPlayers(l.getServer());
        for(ServerLevel level:l.getServer().getAllLevels())for(Mob e:Main.loaded(level))if(Main.type(e,"wither")&&Main.pet(e))observe(level,e);
        return pets.values().stream().filter(p->p.kind.equals("wither")).count()<CompanionState.witherLimit(knownPlayers.size(),Integer.getInteger("minepets.witherLimit",0));
    }
    private static void rememberPlayers(MinecraftServer s){for(ServerPlayer p:s.getPlayerList().getPlayers())if(knownPlayers.add(p.getUUID()))dirty=true;}
    private static void tick(MinecraftServer s){long now=clock(s);if(stopping||now%20!=0)return;rememberPlayers(s);
        for(var it=jobs.entrySet().iterator();it.hasNext();){Job job=it.next().getValue();Pet pet=pets.get(job.id);ServerPlayer p=s.getPlayerList().getPlayer(job.owner);
            if(p==null||!p.isAlive()||p.isSpectator()||pet==null||!pet.owner.equals(job.owner)){it.remove();continue;}
            ServerLevel l=(ServerLevel)p.level();if(!Main.dimension(l).equals(pet.dimension)){message(p,"La llamada se canceló: otra dimensión");it.remove();continue;}
            Entity found=l.getEntity(job.id);
            if(found==null){if(now-job.start>=300){message(p,"No se pudo localizar la mascota original (puede estar en el hombro o en un cubo)");it.remove();}else if((now-job.start)<=20||(now-job.start)%100<20){l.getChunkSource().addTicketWithRadius(TicketType.PORTAL,ChunkPos.containing(BlockPos.of(pet.pos)),2);}continue;}
            if(!(found instanceof Mob mob)||!Main.pet(mob)||!job.owner.equals(ownerId(mob))||!mob.isAlive()||mob.isVehicle()||mob.isPassenger()||mob.isLeashed()||Main.num(mob,"critical")>0||Main.num(mob,"summonReady")>now){message(p,"No se puede llamar a esta mascota ahora");it.remove();continue;}
            // If already nearby and reachable, simply call the original animal without relocating it.
            if(mob.distanceToSqr(p)<=100&&approachClear(l,mob,mob.position(),p)){
                beginApproach(l,mob,p,now);it.remove();continue;
            }
            BlockPos safe=summonLanding(l,mob,p);
            if(safe==null){message(p,"No hay un lugar seguro cerca de ti");it.remove();continue;}
            mob.getNavigation().stop();
            if(mob.teleportTo(l,safe.getX()+.5,safe.getY(),safe.getZ()+.5,Set.of(),mob.getYRot(),mob.getXRot(),false)){
                Entity arrived=l.getEntity(job.id);
                if(arrived instanceof Mob a)beginApproach(l,a,p,now);
                else message(p,"No se pudo trasladar la mascota");
            }else message(p,"No se pudo trasladar la mascota");it.remove();
        }
        if(dirty&&now%200==0)save();
    }
    /** Prefer a safe landing behind or beside the caller, outside immediate reach.
     * Shorter distances are only a fallback in enclosed spaces. No new chunks are requested. */
    private static BlockPos summonLanding(ServerLevel l,Mob mob,ServerPlayer p){
        double behind=Math.toRadians(p.getYRot()+180);
        Set<Long> tried=new HashSet<>();
        for(int radius:new int[]{8,9,5})for(int angle:new int[]{0,-45,45,-90,90,-135,135,180}){
            double theta=behind+Math.toRadians(angle);
            BlockPos start=BlockPos.containing(p.getX()-Math.sin(theta)*radius,p.getY(),p.getZ()+Math.cos(theta)*radius);
            BlockPos candidate=Recovery.landing(l,mob,start);
            if(candidate==null)continue;
            Vec3 at=Vec3.atBottomCenterOf(candidate);double d=at.distanceToSqr(p.position());
            if(radius>=8?(d<49||d>100):(d<16||d>49))continue;
            if(!tried.add(candidate.asLong()))continue;
            if(Math.abs(at.y-p.getY())>2||!approachClear(l,mob,at,p))continue;
            return candidate;
        }return null;
    }
    private static boolean approachClear(ServerLevel l,Mob mob,Vec3 at,ServerPlayer p){
        Vec3 end=p.position(),delta=end.subtract(at);
        if(Main.aquatic(mob)&&l.getFluidState(BlockPos.containing(at)).isEmpty())return false;
        boolean waterRoute=Main.aquatic(mob)&&p.isInWater();
        int steps=Math.max(1,(int)Math.ceil(delta.length()));
        for(int i=0;i<=steps;i++){
            BlockPos pos=BlockPos.containing(at.add(delta.scale((double)i/steps)));
            if(!l.hasChunkAt(pos))return false;
            if(waterRoute&&l.getFluidState(pos).isEmpty())return false;
        }
        // A conservative ray avoids materializing on the far side of a wall. It is not a full pathfinder.
        double height=Math.max(.25,Math.min(.8,mob.getBbHeight()*.5));
        return l.clip(new ClipContext(at.add(0,height,0),end.add(0,height,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mob)).getType()==HitResult.Type.MISS;
    }
    private static void beginApproach(ServerLevel l,Mob a,ServerPlayer p,long now){
        a.setDeltaMovement(Vec3.ZERO);a.setTarget(null);Main.mode(a,Main.closeFollow(a)?"CLOSE":"FOLLOW");
        Main.num(a,"summonWalkUntil",l.getGameTime()+160);
        Main.num(a,"summonReady",now+1200);Main.num(a,"lostSince",0);
        boolean waitingInWater=Main.aquatic(a)&&!p.isInWater();
        if(!SpecialPets.passive(a)&&!waitingInWater)a.getNavigation().moveTo(p,1.2);
        Recovery.cancel(l,a.getUUID());observe(l,a);
        p.sendOverlayMessage(Component.translatable(waitingInWater?"message.minepets.summon.water_wait":"message.minepets.summon.approaching",a.getName()));
    }
    private static String encode(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));}
    private static String decode(String s){return new String(Base64.getUrlDecoder().decode(s),java.nio.charset.StandardCharsets.UTF_8);}
    private static void load(){if(file==null||!Files.isRegularFile(file))return;Properties props=new Properties();try(InputStream in=Files.newInputStream(file)){props.load(in);for(String k:props.stringPropertyNames())try{if(k.startsWith("player.")){knownPlayers.add(UUID.fromString(k.substring(7)));continue;}if(k.startsWith("counter.")){counters.put(k.substring(8),Integer.parseInt(props.getProperty(k)));continue;}String[] a=props.getProperty(k).split(";",-1);Pet p=new Pet(UUID.fromString(k),UUID.fromString(a[0]),a[1],Integer.parseInt(a[2]),decode(a[3]),decode(a[4]),a[5],Long.parseLong(a[6]),a[7],Integer.parseInt(a[8]),Integer.parseInt(a[9]),Integer.parseInt(a[10]),Boolean.parseBoolean(a[11]),Long.parseLong(a[12]));pets.put(p.id,p);counters.merge(p.owner+":"+p.kind,p.number,Math::max);}catch(RuntimeException ex){LOG.log(System.Logger.Level.WARNING,"Invalid pet index entry "+k);}}catch(IOException ex){LOG.log(System.Logger.Level.WARNING,"Could not load pet index",ex);}}
    private static void save(){if(!dirty||file==null)return;Properties props=new Properties();knownPlayers.forEach(id->props.setProperty("player."+id,"1"));counters.forEach((k,v)->props.setProperty("counter."+k,v.toString()));pets.forEach((id,p)->props.setProperty(id.toString(),String.join(";",p.owner.toString(),p.kind,Integer.toString(p.number),encode(p.name),encode(p.details),p.dimension,Long.toString(p.pos),p.mode,Integer.toString(p.health),Integer.toString(p.maxHealth),Integer.toString(p.rescues),Boolean.toString(p.critical),Long.toString(p.ready))));Path tmp=file.resolveSibling(file.getFileName()+".tmp");try{try(OutputStream out=Files.newOutputStream(tmp)){props.store(out,"PetCraft pet index");}try{Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);}dirty=false;}catch(IOException ex){LOG.log(System.Logger.Level.WARNING,"Could not save pet index",ex);}}
}

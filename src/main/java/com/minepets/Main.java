package com.minepets;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

public final class Main implements ModInitializer {
    public static final String ID="minepets";
    private static final String PREFIX="mc_";
    public static Item MARKER, WHISTLE, BALL;
    private static final Identifier SPEED=Identifier.fromNamespaceAndPath(ID,"travel_speed");
    private static final Map<UUID, UUID> selected=new HashMap<>();
    private static final Map<UUID, Confirmation> confirmations=new HashMap<>();
    record Confirmation(UUID animal,long until) {}
    private static final Map<UUID, Search> searches=new HashMap<>();
    private static final Map<UUID, Mark> marks=new HashMap<>();
    private static final Map<UUID, Vec3> lastPosition=new HashMap<>();
    private static final Map<UUID, Double> lastSpeedBonus=new HashMap<>();
    private static final Map<ServerLevel, Set<Mob>> loadedAnimals=new IdentityHashMap<>();
    private static final Map<UUID, Long> nextPath=new HashMap<>();
    private static final Set<ServerLevel> seeded=Collections.newSetFromMap(new IdentityHashMap<>());
    static Collection<Mob> loaded(ServerLevel l){
        Set<Mob> animals=loadedAnimals.computeIfAbsent(l,k->new HashSet<>());
        if(seeded.add(l))for(Entity e:l.getAllEntities())if(e instanceof Mob a&&supported(a))animals.add(a);
        return animals;
    }
    private static void clearRuntime(){loadedAnimals.clear();seeded.clear();lastPosition.clear();lastSpeedBonus.clear();nextPath.clear();searches.clear();marks.clear();selected.clear();confirmations.clear();SpecialPets.clearRuntime();BaseIntegration.clearRuntime();}
    private static void forgetMovement(UUID id){lastPosition.remove(id);lastSpeedBonus.remove(id);nextPath.remove(id);searches.remove(id);}
    private static boolean pathDue(Mob a,long time){long next=nextPath.getOrDefault(a.getUUID(),0L);if(time<next)return false;nextPath.put(a.getUUID(),time+20);return true;}
    private static final Set<String> TYPES=Set.of("wolf","cat","parrot","horse","donkey","mule","llama","trader_llama","fox","axolotl","camel","pig","skeleton_horse","slime","wither","chicken","cow","sheep","bee","enderman","nautilus","zombie_nautilus","rabbit","frog","ocelot");
    record Search(BlockPos pos, BlockPos approach, long until, UUID owner) {}
    record Mark(BlockPos pos, long until, String dimension) {}
    public static String kind(Entity e){return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();}
    public static boolean type(Entity e,String k){return kind(e).equals(k);}
    public static boolean aquatic(Entity e){return type(e,"axolotl")||type(e,"nautilus")||type(e,"zombie_nautilus");}
    public static boolean waterMount(Entity e){return type(e,"nautilus")||type(e,"zombie_nautilus");}
    public static boolean mount(Entity e){return e instanceof AbstractHorse || type(e,"camel") || type(e,"pig");}
    public static boolean supported(Entity e){return e instanceof Mob && TYPES.contains(kind(e));}
    public static String read(Entity e,String k,String def){String prefix=PREFIX+k+":";for(String t:e.entityTags())if(t.startsWith(prefix))return t.substring(prefix.length());return def;}
    public static void put(Entity e,String k,String v){if(read(e,k,"").equals(v))return;String prefix=PREFIX+k+":";for(String t:new ArrayList<>(e.entityTags()))if(t.startsWith(prefix))e.removeTag(t);if(!v.isEmpty())e.addTag(prefix+v);}
    public static long num(Entity e,String k){try{return Long.parseLong(read(e,k,"0"));}catch(NumberFormatException ex){return 0;}}
    public static void num(Entity e,String k,long v){put(e,k,Long.toString(v));}
    static String dimension(ServerLevel l){return l.dimension().identifier().toString();}
    private static long now(Entity e){return e.level().getGameTime();}
    public static boolean pet(Entity e){return supported(e) && (e instanceof TamableAnimal a && a.isTame() || e instanceof AbstractHorse h && h.isTamed() || !read(e,"owner","").isEmpty() || BaseIntegration.isBasePet(e));}
    static LivingEntity owner(Entity e){return BaseIntegration.owner(e);}
    public static boolean owned(Entity e,Player p){return pet(e)&&p.getUUID().equals(BaseIntegration.ownerId(e));}
    static void setOwner(Entity e,Player p){put(e,"deedNonce","");if(e instanceof TamableAnimal a)a.setOwner(p);if(e instanceof AbstractHorse h)h.setOwner(p);put(e,"owner",p.getUUID().toString());BaseIntegration.ownerChanged(e,p);}
    public static boolean closeFollow(Entity e){return type(e,"cat")&&mode(e).equals("CLOSE");}
    static String mode(Entity e){return read(e,"mode",e instanceof TamableAnimal a&&a.isOrderedToSit()?"WAIT":mount(e)?"FREE":"FOLLOW");}
    static void mode(Mob m,String mode){if(!mode.equals("FREE")&&num(m,"wanderBound")==1){m.clearHome();num(m,"wanderBound",0);}put(m,"mode",mode);BaseIntegration.command(m,mode);num(m,"wanderReturning",0);if(mode.equals("FREE")){num(m,"wanderAnchor",m.blockPosition().asLong());num(m,"wanderAnchorSet",1);}if(m instanceof TamableAnimal a)a.setOrderedToSit(mode.equals("WAIT"));m.getNavigation().stop();nextPath.remove(m.getUUID());searches.remove(m.getUUID());if(m.level() instanceof ServerLevel l&&!mode.equals("HOME"))Recovery.cancel(l,m.getUUID());if(!CompanionState.followsOwner(mode))num(m,"lostSince",0);if(!mode.equals("FOLLOW")&&!mode.equals("CLOSE"))num(m,"summonWalkUntil",0);}
    static void message(Player p,String s){if(p instanceof ServerPlayer sp)sp.sendOverlayMessage(Messages.text(s));}
    static void consume(Player p, ItemStack s) {
        if (p.getAbilities().instabuild) return;
        boolean bucket = s.is(Items.TROPICAL_FISH_BUCKET)||s.is(Items.PUFFERFISH_BUCKET);
        s.shrink(1);
        if (bucket) {
            ItemStack remainder = new ItemStack(Items.WATER_BUCKET);
            if (!p.getInventory().add(remainder) && !remainder.isEmpty() && p.level() instanceof ServerLevel level) {
                level.addFreshEntity(new ItemEntity(level, p.getX(), p.getY(), p.getZ(), remainder));
            }
        }
    }
    private static Item item(String name){var key=ResourceKey.create(Registries.ITEM,Identifier.fromNamespaceAndPath(ID,name));return Registry.register(BuiltInRegistries.ITEM,key,new Item(new Item.Properties().setId(key).stacksTo(1)));}
    private static boolean food(Mob a,ItemStack s){return (type(a,"enderman")&&s.is(Items.BLAZE_POWDER))||(type(a,"bee")&&s.is(Items.HONEYCOMB))||(waterMount(a)&&(s.is(Items.PUFFERFISH)||s.is(Items.PUFFERFISH_BUCKET)))||(a instanceof Animal animal && animal.isFood(s))||type(a,"slime")&&s.is(Items.SLIME_BALL)||type(a,"skeleton_horse")&&s.is(Items.BONE)||type(a,"pig")&&s.is(Items.GOLDEN_CARROT)||type(a,"parrot")&&(s.is(Items.WHEAT_SEEDS)||s.is(Items.BEETROOT_SEEDS)||s.is(Items.MELON_SEEDS)||s.is(Items.PUMPKIN_SEEDS))||type(a,"axolotl")&&s.is(Items.TROPICAL_FISH_BUCKET);}
    @Override public void onInitialize(){
        MARKER=item("home_marker");WHISTLE=item("whistle");BALL=item("training_ball");
        Recovery.register();
        PetRegistry.register();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->clearRuntime());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e,l)->{if(e instanceof Mob a&&supported(a))loadedAnimals.computeIfAbsent(l,k->new HashSet<>()).add(a);});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_UNLOAD.register((e,l)->{Set<Mob> animals=loadedAnimals.get(l);if(animals!=null&&e instanceof Mob a)animals.remove(a);forgetMovement(e.getUUID());});
        ServerLivingEntityEvents.AFTER_DEATH.register((e,source)->forgetMovement(e.getUUID()));
        PayloadTypeRegistry.serverboundPlay().register(ReleaseParrotPayload.TYPE,ReleaseParrotPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ReleaseParrotPayload.TYPE,(payload,context)->{ServerPlayer p=context.player();if(p.isAlive()&&!p.isSpectator()&&now(p)>=num(p,"parrotKeyNext")){num(p,"parrotKeyNext",now(p)+10);((ShoulderAccess)p).minepets$release();}});
        UseEntityCallback.EVENT.register((p,w,h,e,hit)->{
            if(p.isSpectator())return InteractionResult.PASS;
            ItemStack s=p.getItemInHand(h);
            if(!(w instanceof ServerLevel l)){
                if(s.is(WHISTLE)||Deeds.isDeed(s))return InteractionResult.SUCCESS;
                if(SpecialPets.farmBaby(e)&&s.is(Items.GOLDEN_DANDELION))return InteractionResult.SUCCESS;
                if(SpecialPets.specialFood(e,s)&&(!(e instanceof AgeableMob baby)||!baby.isBaby()||baby.isAgeLocked()||type(e,"enderman")))return InteractionResult.SUCCESS;
                // The saddle is synced to the client; ownership remains server-authoritative.
                if(type(e,"pig")&&e instanceof AgeableMob baby&&baby.isBaby()&&(s.is(Items.SADDLE)&&baby.isAgeLocked()||s.isEmpty()&&!p.isShiftKeyDown()&&!baby.getItemBySlot(EquipmentSlot.SADDLE).isEmpty()))return InteractionResult.SUCCESS;
                return InteractionResult.PASS;
            }
            if(s.is(WHISTLE)&&(!(e instanceof Mob)||!supported(e)||!owned(e,p)))return InteractionResult.SUCCESS;
            if(!(e instanceof Mob a)||!supported(a))return InteractionResult.PASS;
            if(Deeds.isDeed(s)){Deeds.interact(l,p,a,s);return InteractionResult.SUCCESS;}
            if(num(a,"critical")==0&&SpecialPets.interact(l,p,a,s))return InteractionResult.SUCCESS;
            if(!pet(a)&&type(a,"camel")&&s.is(MARKER)&&a.hasPassenger(p)){setOwner(a,p);mode(a,"FREE");}
            if(!pet(a)&&(type(a,"fox")||type(a,"axolotl")||type(a,"camel"))&&food(a,s)){
                // Independent chance per valid feed; old fixed progress no longer controls taming.
                if(now(a)<num(a,"bondNext"))return InteractionResult.SUCCESS;
                put(a,"candidate","");put(a,"bond","");num(a,"bondNext",now(a)+100);consume(p,s);
                if(CompanionState.tameRoll(kind(a),l.getRandom().nextDouble())){setOwner(a,p);mode(a,"FOLLOW");a.setPersistenceRequired();a.setTarget(null);PetRegistry.observe(l,a);message(p,"Ahora confía en ti");hearts(l,a);}
                else l.sendParticles(ParticleTypes.SMOKE,a.getX(),a.getEyeY(),a.getZ(),4,.3,.2,.3,.01);
                return InteractionResult.SUCCESS;
            }
            if(!pet(a))return InteractionResult.PASS;
            if(num(a,"critical")>0){if(food(a,s)&&now(a)<num(a,"critical")){consume(p,s);num(a,"critical",0);a.setNoAi(false);a.setHealth(a.getMaxHealth()*.25f);mode(a,"WAIT");hearts(l,a);return InteractionResult.SUCCESS;}return InteractionResult.FAIL;}
            if(!owned(a,p))return InteractionResult.PASS;
            if(s.is(MARKER)){selected.put(p.getUUID(),a.getUUID());message(p,"Seleccionado: pulsa sobre un bloque para fijar su hogar");return InteractionResult.SUCCESS;}
            if(s.is(WHISTLE)){
                if(p.isShiftKeyDown()){
                    if(read(a,"home","").isEmpty()){message(p,"Primero asigna un hogar");return InteractionResult.SUCCESS;}
                    Confirmation c=confirmations.get(p.getUUID());
                    if(c!=null&&c.animal.equals(a.getUUID())&&c.until>=now(p)){
                        confirmations.remove(p.getUUID());mode(a,"HOME");Recovery.request(l,a);message(p,"Volviendo a casa");
                    }else{confirmations.put(p.getUUID(),new Confirmation(a.getUUID(),now(p)+100));message(p,"Repite Shift + clic derecho en 5 s para confirmar");}
                }else{confirmations.remove(p.getUUID());cycle(a,p,mount(a)&&!waterMount(a));}
                return InteractionResult.SUCCESS;
            }
            if(type(a,"donkey")&&s.is(Items.GOLDEN_CARROT)){
                long count=now(a)<num(a,"motivationUntil")?num(a,"carrots"):0;if(count>=4){message(p,"Motivación máxima");return InteractionResult.SUCCESS;}
                num(a,"carrots",count+1);num(a,"motivationUntil",now(a)+6000);consume(p,s);hearts(l,a);message(p,"Motivación: +"+((count+1)*10)+"% velocidad");return InteractionResult.SUCCESS;
            }
            if(type(a,"wolf")&&s.is(BALL)){
                if(p.isShiftKeyDown()){if(num(a,"tricks")>=3){mode(a,"WAIT");if(a instanceof TamableAnimal trainedPet)trainedPet.setInSittingPose(true);message(p,"¡Buen perro!");}else message(p,"Juega y recompensa al perro para enseñarle trucos");}
                else {num(a,"practiceUntil",now(a)+200);a.getLookControl().setLookAt(p);hearts(l,a);message(p,"Recompensa al perro con comida");}return InteractionResult.SUCCESS;
            }
            if(type(a,"wolf")&&food(a,s)&&num(a,"practiceUntil")>=now(a)&&num(a,"practiceUntil")>0){num(a,"practiceUntil",0);num(a,"tricks",Math.min(3,num(a,"tricks")+1));consume(p,s);hearts(l,a);message(p,"Entrenamiento: "+num(a,"tricks")+"/3");return InteractionResult.SUCCESS;}
            if(type(a,"wolf")&&p.isShiftKeyDown()&&!s.isEmpty()&&!food(a,s)){search(l,a,p,s);return InteractionResult.SUCCESS;}
            if(type(a,"parrot")&&s.is(Items.WRITTEN_BOOK)){
                var book=s.get(DataComponents.WRITTEN_BOOK_CONTENT);
                if(book==null)return InteractionResult.PASS;
                ServerPlayer recipient=l.getServer().getPlayerList().getPlayerByName(book.title().raw());
                if(recipient==null||recipient.equals(p)||recipient.level()!=l||recipient.distanceToSqr(a)>4096){message(p,"El título debe ser el nombre de un jugador conectado y cercano");return InteractionResult.SUCCESS;}
                if(!a.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()){message(p,"Ya está transportando un libro");return InteractionResult.SUCCESS;}
                a.setItemSlot(EquipmentSlot.MAINHAND,s.copyWithCount(1));consume(p,s);put(a,"mailTo",recipient.getUUID().toString());num(a,"mailUntil",now(a)+2400);mode(a,"FREE");message(p,"El loro lleva el mensaje a "+recipient.getName().getString());return InteractionResult.SUCCESS;
            }
            if(type(a,"axolotl")&&p.isShiftKeyDown()&&s.is(Items.COMPASS)){underwaterSearch(l,a,p);return InteractionResult.SUCCESS;}
            // Preserve riding and vanilla crouch-inventory interactions. Use whistle for mounts.
            if(s.isEmpty()&&!mount(a)){
                cycle(a,p,false);return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
        UseBlockCallback.EVENT.register((p,w,h,hit)->{
            if(p.getItemInHand(h).is(WHISTLE))return InteractionResult.SUCCESS;
            if(!(w instanceof ServerLevel l)||!p.getItemInHand(h).is(MARKER)||p.isSpectator())return InteractionResult.PASS;
            UUID id=selected.remove(p.getUUID());Entity e=id==null?null:l.getEntity(id);if(!(e instanceof Mob m)||!owned(m,p))return InteractionResult.PASS;
            BlockPos b=hit.getBlockPos().relative(hit.getDirection());if(aquatic(m)&&(!l.hasChunkAt(b)||l.getFluidState(b).isEmpty()||l.getBlockState(b).is(Blocks.LAVA))){message(p,"El hogar de esta mascota debe estar en el agua");return InteractionResult.SUCCESS;}put(m,"home",Long.toString(b.asLong()));put(m,"dimension",dimension(l));
            l.sendParticles(ParticleTypes.HAPPY_VILLAGER,b.getX()+.5,b.getY()+.5,b.getZ()+.5,12,.4,.4,.4,.02);message(p,"Hogar asignado");return InteractionResult.SUCCESS;
        });
        UseItemCallback.EVENT.register((p,w,h)->{
            if(!(w instanceof ServerLevel l)||!p.getItemInHand(h).is(WHISTLE)||p.isSpectator())return InteractionResult.PASS;
            if(p.isShiftKeyDown()&&p instanceof ServerPlayer sp){((ShoulderAccess)sp).minepets$release();}
            else if(p instanceof ServerPlayer sp)PetRegistry.open(sp);
            return InteractionResult.SUCCESS;
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e,source,amount)->{
            if(source.getEntity() instanceof Mob attacker&&SpecialPets.passive(attacker))return false;
            if(pet(e)&&num(e,"critical")>0)return false;
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e,source,amount)->{
            if(!pet(e)||BaseIntegration.ownerId(e)==null||type(e,"wither")||num(e,"critical")>0||num(e,"uses")>=3)return true;
            num(e,"uses",num(e,"uses")+1);num(e,"critical",now(e)+1200);e.setHealth(1);
            if(e instanceof Mob m){m.setTarget(null);m.getNavigation().stop();m.setNoAi(true);m.ejectPassengers();}
            if(owner(e) instanceof Player p)message(p,"¡Mascota en estado crítico! Tienes 60 s para rescatarla");return false;
        });
        ServerTickEvents.END_LEVEL_TICK.register(Main::tick);
    }
    public static boolean drumCommand(Mob a,UUID issuer,int command){
        if(!pet(a)||!issuer.equals(BaseIntegration.ownerId(a))||num(a,"critical")>0||a.isPassenger()||a.isVehicle())return false;
        mode(a,switch(command){case 1->"WAIT";case 2->"FOLLOW";default->"FREE";});a.setTarget(null);
        if(a.level() instanceof ServerLevel l){Recovery.cancel(l,a.getUUID());PetRegistry.observe(l,a);}
        return true;
    }
    private static void cycle(Mob a,Player p,boolean cave){
        String[] modes=type(a,"cat")?new String[]{"FOLLOW","CLOSE","WAIT","FREE"}:cave?new String[]{"FOLLOW","WAIT","FREE","CAVE"}:new String[]{"FOLLOW","WAIT","FREE"};
        String[] labels=type(a,"cat")?new String[]{"Seguir","Seguir de cerca","Esperar","Deambular"}:cave?new String[]{"Seguir","Esperar","Deambular","Modo cueva"}:new String[]{"Seguir","Esperar","Deambular"};
        int i=(Arrays.asList(modes).indexOf(mode(a))+1)%modes.length;
        mode(a,modes[i]);message(p,labels[i]);
    }
    static void hearts(ServerLevel l,Entity e){l.sendParticles(ParticleTypes.HEART,e.getX(),e.getY()+1,e.getZ(),4,.3,.3,.3,.02);}
    static BlockPos home(Entity e,ServerLevel l){if(!dimension(l).equals(read(e,"dimension","")))return null;try{return BlockPos.of(Long.parseLong(read(e,"home","")));}catch(NumberFormatException ex){try{String[] xyz=read(e,"home","").split(",");if(xyz.length==3)return new BlockPos(Integer.parseInt(xyz[0]),Integer.parseInt(xyz[1]),Integer.parseInt(xyz[2]));}catch(NumberFormatException ignored){}return null;}}
    static boolean safe(ServerLevel l,BlockPos b){return l.hasChunkAt(b)&&l.hasChunkAt(b.below())&&!hazard(l,b)&&!hazard(l,b.below());}
    private static boolean hazard(ServerLevel l,BlockPos b){var s=l.getBlockState(b);return s.is(Blocks.FIRE)||s.is(Blocks.SOUL_FIRE)||s.is(Blocks.LAVA)||s.is(Blocks.MAGMA_BLOCK)||s.is(Blocks.CACTUS)||s.is(Blocks.CAMPFIRE)||s.is(Blocks.SOUL_CAMPFIRE)||s.is(Blocks.SWEET_BERRY_BUSH);}
    static boolean inCave(ServerLevel l,Entity e){BlockPos b=e.blockPosition();return l.hasChunkAt(b)&&b.getY()<l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,b.getX(),b.getZ())-5;}
    private static void move(Mob m,BlockPos b,double speed){m.getNavigation().moveTo(b.getX()+.5,b.getY(),b.getZ()+.5,speed);}
    private static void tick(ServerLevel l){
        long time=l.getGameTime();SpecialPets.tickMotion(l);if(time%10!=0)return;
        List<Mob> animals=new ArrayList<>();for(Mob a:loaded(l))if(!a.isRemoved()&&a.level()==l&&a.isAlive()&&pet(a)&&BaseIntegration.ownerId(a)!=null)animals.add(a);
        for(Mob a:animals){
            BaseIntegration.sync(a);
            if(CompanionState.indexDue(time,a.getUUID().hashCode()))PetRegistry.observe(l,a);
            long critical=num(a,"critical");if(critical>0){if(time>=critical){num(a,"uses",3);num(a,"critical",0);a.setNoAi(false);a.kill(l);}else{a.getNavigation().stop();a.setNoAi(true);}continue;}
            LivingEntity owner=owner(a);String mode=mode(a);
            if(num(a,"summonWalkUntil")>0&&(num(a,"summonWalkUntil")<=time||owner!=null&&owner.level()==l&&a.distanceToSqr(owner)<=4))num(a,"summonWalkUntil",0);
            SpecialPets.maintain(a);
            if(!mode.equals("FREE")&&num(a,"wanderBound")==1){a.clearHome();num(a,"wanderBound",0);}
            if(type(a,"parrot")&&!read(a,"mailTo","").isEmpty()&&mail(l,a,owner))continue;
            if(mount(a)){if(!waterMount(a))mobility(l,a);if(a.isVehicle()){a.getNavigation().stop();continue;}}
            if(!SpecialPets.passive(a)&&a.getHealth()<a.getMaxHealth()*.2f){a.setTarget(null);if(CompanionState.followsOwner(mode)&&owner!=null&&owner.level()==l&&a.distanceToSqr(owner)>4){if(pathDue(a,time))a.getNavigation().moveTo(owner,1.35);continue;}}
            Search task=searches.get(a.getUUID());
            if(task!=null){
                if(!privateWorld(l)||owner==null||!owner.getUUID().equals(task.owner)||!l.hasChunkAt(task.pos)){searches.remove(a.getUUID());mode(a,"FOLLOW");continue;}
                BlockPos goal=task.approach;
                if(time>=task.until||goal==null||a.distanceToSqr(goal.getX()+.5,goal.getY(),goal.getZ()+.5)<2.25){
                    a.getNavigation().stop();a.getLookControl().setLookAt(task.pos.getX()+.5,task.pos.getY()+.5,task.pos.getZ()+.5);
                    if(a instanceof TamableAnimal t)t.setOrderedToSit(true);
                    if(owner instanceof ServerPlayer p){marks.put(p.getUUID(),new Mark(task.pos,time+300,dimension(l)));message(p,"Encontrado: "+task.pos.toShortString());}
                    searches.remove(a.getUUID());mode(a,"WAIT");
                }else move(a,goal,1.25);
                continue;
            }
            // Lost animals keep FOLLOW until the recovery manager's one-minute deadline.
            if(CompanionState.followsOwner(mode)){
                if(mode.equals("CAVE")&&owner!=null&&owner.level()==l&&inCave(l,owner)){num(a,"lostSince",0);Recovery.cancel(l,a.getUUID());a.getNavigation().stop();continue;}
                if(owner!=null&&owner.isAlive()&&owner.level()==l&&a.distanceToSqr(owner)<=144){num(a,"lostSince",0);Recovery.cancel(l,a.getUUID());}
                else if(!read(a,"home","").isEmpty()){
                    if(num(a,"lostSince")==0)num(a,"lostSince",time);
                    if(time-num(a,"lostSince")>=Recovery.LOST_TICKS){Recovery.request(l,a);continue;}
                }
            }
            if(mode.equals("HOME")){if(read(a,"home","").isEmpty()){mode(a,"FOLLOW");continue;}BlockPos b=home(a,l);if(b==null||!l.hasChunkAt(b)||a.distanceToSqr(b.getX()+.5,b.getY(),b.getZ()+.5)>1024){Recovery.request(l,a);continue;}if(a.distanceToSqr(b.getX()+.5,b.getY(),b.getZ()+.5)<4)Recovery.arrived(l,a);else if(safe(l,b)&&(!aquatic(a)||!l.getFluidState(b).isEmpty())){if(SpecialPets.passive(a))SpecialPets.move(a,Vec3.atBottomCenterOf(b));else move(a,b,1.2);}continue;}
            if(mode.equals("WAIT")){a.getNavigation().stop();if(SpecialPets.passive(a))SpecialPets.rest(a);continue;}
            if(num(a,"lureUntil")>time)continue;
            if(mode.equals("FREE")){if(wander(l,a,time))continue;}
            if(SpecialPets.passive(a)){if(mode.equals("FOLLOW")&&owner!=null&&owner.level()==l)SpecialPets.move(a,owner.position().add(0,type(a,"wither")?Math.max(.4,owner.getEyeY()-owner.getY()-.5):0,0));else SpecialPets.rest(a);continue;}
            if(CompanionState.followsOwner(mode)&&owner!=null&&owner.level()==l&&!((mode.equals("FOLLOW")||closeFollow(a))&&BaseIntegration.usesBaseFollow(a))){
                BlockPos goal=owner.blockPosition();
                if(aquatic(a)&&!owner.isInWater()){a.getNavigation().stop();continue;}
                if(a instanceof Llama llama && llama.inCaravan())continue;
                if(!l.hasChunkAt(goal))continue;
                if(mode.equals("CAVE")&&mount(a)){
                    int top=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,goal.getX(),goal.getZ());
                    if(goal.getY()<top-5){a.getNavigation().stop();continue;}
                }
                double d=a.distanceToSqr(owner);
                if(d>(type(a,"pig")?25:4)&&safe(l,goal)&&pathDue(a,time)){
                    BlockPos road=mount(a)&&!waterMount(a)?Roads.nearToward(l,a,goal):null;
                    if(road!=null&&!type(a,"pig"))move(a,road,1.3);else a.getNavigation().moveTo(owner,type(a,"pig")?(d>100?1.2:1.0):(d>36?1.5:1.2));
                }else if(d<(type(a,"pig")?16:2.25))a.getNavigation().stop();
            }
            if(type(a,"axolotl")&&owner instanceof ServerPlayer p&&p.level()==l&&a.isInWater()&&p.isInWater()&&p.getHealth()<=6&&a.distanceToSqr(p)<=64&&time>=num(p,"axolotlReady")){
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,200,3));num(p,"axolotlReady",time+18000);hearts(l,a);message(p,"Tu ajolote te ha ayudado");
            }
            if(type(a,"fox")&&mode.equals("FREE")&&time%40==0)foxGather(l,a);
            if(type(a,"parrot")&&owner instanceof ServerPlayer p&&p.level()==l&&p.getHealth()<=6&&a.distanceToSqr(p)<64&&time>=num(a,"lowHealthAlert")){num(a,"lowHealthAlert",time+300);message(p,"Tu loro te avisa: poca vida");a.playSound(SoundEvents.PARROT_AMBIENT,.35f,1.0f);}
        }
        for(ServerPlayer p:l.players()){Mark mark=marks.get(p.getUUID());if(mark!=null){if(mark.until<time||!mark.dimension.equals(dimension(l)))marks.remove(p.getUUID());else if(!privateWorld(l))marks.remove(p.getUUID());else if(time%10==0)markContainer(l,p,mark.pos);}}
        if(time%200==0&&l==l.getServer().overworld()){confirmations.entrySet().removeIf(x->x.getValue().until<time);selected.keySet().removeIf(id->l.getServer().getPlayerList().getPlayer(id)==null);marks.keySet().removeIf(id->l.getServer().getPlayerList().getPlayer(id)==null);}
    }
    private static boolean wander(ServerLevel l,Mob a,long time){
        BlockPos b=home(a,l);if(b==null){if(!read(a,"home","").isEmpty()){mode(a,"HOME");Recovery.request(l,a);return true;} if(num(a,"wanderAnchorSet")==0){num(a,"wanderAnchor",a.blockPosition().asLong());num(a,"wanderAnchorSet",1);}b=BlockPos.of(num(a,"wanderAnchor"));}
        int radius=type(a,"bee")?24:mount(a)||aquatic(a)?16:type(a,"wolf")||type(a,"cat")?12:8;
        if(!a.hasHome()||!a.getHomePosition().equals(b)||a.getHomeRadius()!=radius){a.setHomeTo(b,radius);num(a,"wanderBound",1);}
        double dx=a.getX()-b.getX()-.5,dz=a.getZ()-b.getZ()-.5;double distance=dx*dx+dz*dz;
        if(distance>radius*radius){num(a,"wanderReturning",1);}
        if(num(a,"wanderReturning")==1){if(distance<=radius*radius*.36)num(a,"wanderReturning",0);else{if(l.hasChunkAt(b)&&safe(l,b)){if(SpecialPets.passive(a))SpecialPets.move(a,Vec3.atBottomCenterOf(b).add(0,type(a,"wither")?1:0,0));else move(a,b,1.1);}return true;}}
        if(SpecialPets.passive(a)){if(time>=num(a,"wanderNext")){num(a,"wanderNext",time+100+l.getRandom().nextInt(100));for(int i=0;i<8;i++){BlockPos candidate=b.offset(l.getRandom().nextInt(radius*2+1)-radius,0,l.getRandom().nextInt(radius*2+1)-radius);if(candidate.distSqr(b)>radius*radius)continue;BlockPos at=Recovery.landing(l,a,candidate);if(at!=null){SpecialPets.move(a,Vec3.atBottomCenterOf(at).add(0,type(a,"wither")?1:0,0));break;}}}return true;}
        return false;
    }
    /** Suppress a second instant teleport immediately after a whistle landing. */
    public static boolean allowFollowTeleport(Entity e){return num(e,"summonWalkUntil")<=now(e);}
    public static boolean vanillaFollow(TamableAnimal a){return !BaseIntegration.usesBaseFollow(a)&&mode(a).equals("FOLLOW")&&!searches.containsKey(a.getUUID())&&num(a,"critical")==0;}
    static boolean baseFollowAllowed(Mob a){LivingEntity p=owner(a);return (mode(a).equals("FOLLOW")||closeFollow(a))&&num(a,"lureUntil")<=now(a)&&num(a,"critical")==0&&!searches.containsKey(a.getUUID())&&!a.isVehicle()&&!a.isPassenger()&&!a.isLeashed()&&a.getHealth()>=a.getMaxHealth()*.2f&&p!=null&&p.isAlive()&&!p.isSpectator()&&!p.isFallFlying()&&p.level()==a.level();}
    private static Llama caravanRoot(Llama a){Set<Llama> seen=new HashSet<>();while(a.getCaravanHead()!=null&&seen.add(a))a=a.getCaravanHead();return a;}
    public static double caravanReduction(Llama a){if(!(a.level() instanceof ServerLevel l)||!a.inCaravan()&&!a.hasCaravanTail())return 0;Llama root=caravanRoot(a);int count=0;for(Llama b:l.getEntitiesOfClass(Llama.class,a.getBoundingBox().inflate(32)))if(b.isAlive()&&b.distanceToSqr(a)<1024&&caravanRoot(b)==root)count++;return CompanionState.llamaResistance(count);}
    private static void attribute(LivingEntity a,net.minecraft.core.Holder<Attribute> key,Identifier id,double value,AttributeModifier.Operation op){AttributeInstance attr=a.getAttribute(key);if(attr==null)return;attr.removeModifier(id);if(value!=0)attr.addTransientModifier(new AttributeModifier(id,value,op));}
    private static void mobility(ServerLevel l,Mob a){Vec3 previous=lastPosition.put(a.getUUID(),a.position());long travel=num(a,"travel");if(previous!=null&&a.position().subtract(previous).horizontalDistanceSqr()>.04)travel=Math.min(600,travel+10);else travel=Math.max(0,travel-20);num(a,"travel",travel);
        double bonus=a instanceof Llama?0:CompanionState.travelBonus((int)(travel/20));if(!(a instanceof Llama)&&Roads.onRoad(l,a))bonus+=.05;if(type(a,"donkey")&&now(a)<num(a,"motivationUntil"))bonus+=CompanionState.donkeyBonus((int)num(a,"carrots"));if(type(a,"mule"))bonus+=.05;
        if(type(a,"skeleton_horse")&&l.isDarkOutside())bonus+=.10;
        if(type(a,"horse")){if(a.isVehicle()&&travel>=200)num(a,"riddenTraining",Math.min(24000,num(a,"riddenTraining")+10));bonus+=.05*num(a,"riddenTraining")/24000.0;}
        // Quantize tiny training increments; avoid dirtying attributes every half-second.
        bonus=CompanionState.quantizeBonus(bonus);
        Double prior=lastSpeedBonus.put(a.getUUID(),bonus);
        if(prior==null||Double.compare(prior,bonus)!=0)attribute(a,Attributes.MOVEMENT_SPEED,SPEED,bonus,AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if(a.isVehicle()&&a.isInWater()&&!a.isInLava()&&!type(a,"skeleton_horse")){Vec3 v=a.getDeltaMovement();a.setDeltaMovement(v.x,Math.max(v.y,.065),v.z);}
    }
    private static boolean privateWorld(ServerLevel l){return !l.getServer().isDedicatedServer()&&!l.getServer().isPublished()&&l.getServer().getPlayerList().getPlayerCount()==1;}
    private static boolean accessible(ServerLevel l,Player p,BlockPos b){return privateWorld(l)&&l.mayInteract(p,b);}
    private static boolean container(BlockEntity be){return be instanceof Container&&Set.of("chest","trapped_chest","barrel","shulker_box").contains(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).getPath());}
    private static void search(ServerLevel l,Mob a,Player p,ItemStack stack){
        if(!privateWorld(l)){message(p,"Rastreo desactivado en servidores sin integración de permisos");return;}
        if(now(a)<num(a,"searchNext")||now(p)<num(p,"searchNext")){message(p,"Espera un momento antes de buscar otra vez");return;}num(a,"searchNext",now(a)+60);num(p,"searchNext",now(p)+60);
        int radius=8+(int)Math.min(3,num(a,"tricks"))*4;BlockPos origin=a.blockPosition(),best=null;double score=Double.MAX_VALUE;
        Mark previous=marks.get(p.getUUID());
        for(BlockPos b:BlockPos.betweenClosed(origin.offset(-radius,-radius,-radius),origin.offset(radius,radius,radius))){double distance=b.distSqr(origin);if(distance>radius*radius||distance>=score||!l.hasChunkAt(b)||!accessible(l,p,b))continue;if(previous!=null&&previous.pos.equals(b)&&previous.until>=now(a))continue;
            BlockEntity be=l.getBlockEntity(b);if(!container(be))continue;Container c=(Container)be;
            // Do not open unresolved loot containers or search other container types.
            if(be instanceof RandomizableContainerBlockEntity loot&&loot.getLootTable()!=null)continue;
            for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(stack.getItem())){best=b.immutable();score=distance;break;}
        }
        if(best==null){message(p,"No ha encontrado ese objeto");return;}
        mode(a,"FOLLOW");BlockPos approach=searchApproach(l,a,best);searches.put(a.getUUID(),new Search(best,approach,now(a)+300,p.getUUID()));if(approach!=null)move(a,approach,1.25);if(p instanceof ServerPlayer sp)marks.put(sp.getUUID(),new Mark(best,now(a)+300,dimension(l)));message(p,"Buscando...");
    }
    private static BlockPos searchApproach(ServerLevel l,Mob a,BlockPos target){
        List<BlockPos> candidates=new ArrayList<>();
        for(int dy=-8;dy<=1;dy++)for(int dx=-2;dx<=2;dx++)for(int dz=-2;dz<=2;dz++){
            BlockPos b=target.offset(dx,dy,dz);if(!safe(l,b)||!l.hasChunkAt(b.above())||!l.getBlockState(b).getCollisionShape(l,b).isEmpty()||!l.getBlockState(b.above()).getCollisionShape(l,b.above()).isEmpty()||l.getBlockState(b.below()).getCollisionShape(l,b.below()).isEmpty())continue;
            candidates.add(b);
        }
        candidates.sort(Comparator.comparingDouble(b->b.distSqr(target)*8+a.blockPosition().distSqr(b)*.05));
        for(BlockPos b:candidates.subList(0,Math.min(10,candidates.size()))){var path=a.getNavigation().createPath(b,0);if(path!=null&&path.canReach())return b;}
        return candidates.isEmpty()?null:candidates.get(0);
    }
    private static void underwaterSearch(ServerLevel l,Mob a,Player p){BlockPos origin=a.blockPosition(),best=null;double score=Double.MAX_VALUE;for(BlockPos b:BlockPos.betweenClosed(origin.offset(-8,-8,-8),origin.offset(8,8,8))){double d=b.distSqr(origin);if(d>=score||!l.hasChunkAt(b)||!accessible(l,p,b))continue;if(l.getBlockState(b).is(Blocks.BUBBLE_COLUMN)||l.getBlockState(b).is(Blocks.CHEST)&&!l.getFluidState(b).isEmpty()){best=b.immutable();score=d;}}if(best!=null){mode(a,"FOLLOW");searches.put(a.getUUID(),new Search(best,best,now(a)+300,p.getUUID()));move(a,best,1.1);}else message(p,"No encuentra nada cerca");}
    /** Small gold star-like glints on exposed horizontal faces only, private to the searcher. */
    private static void markContainer(ServerLevel l,ServerPlayer p,BlockPos b){
        if(!l.hasChunkAt(b)||!accessible(l,p,b)||!container(l.getBlockEntity(b)))return;
        var shape=l.getBlockState(b).getCollisionShape(l,b);
        if(shape.isEmpty())return;
        var bounds=shape.bounds();
        for(var face:new net.minecraft.core.Direction[]{net.minecraft.core.Direction.NORTH,net.minecraft.core.Direction.SOUTH,net.minecraft.core.Direction.WEST,net.minecraft.core.Direction.EAST}){
            BlockPos neighbor=b.relative(face);
            if(!l.hasChunkAt(neighbor)||!l.getBlockState(neighbor).getCollisionShape(l,neighbor).isEmpty())continue;
            double x=b.getX()+.5,z=b.getZ()+.5;
            switch(face){case NORTH->z=b.getZ()+bounds.minZ-.035;case SOUTH->z=b.getZ()+bounds.maxZ+.035;case WEST->x=b.getX()+bounds.minX-.035;case EAST->x=b.getX()+bounds.maxX+.035;default->{}}
            l.sendParticles(p,ParticleTypes.WAX_ON,false,false,x,b.getY()+.5,z,1,0,0,0,0);
        }
    }
    private static void foxGather(ServerLevel l,Mob a){
        BlockPos b=home(a,l);if(b==null||!l.hasChunkAt(b)||!(owner(a) instanceof Player p)||!accessible(l,p,b))return;
        BlockEntity be=l.getBlockEntity(b.below());if(!container(be)||be instanceof RandomizableContainerBlockEntity loot&&loot.getLootTable()!=null)return;Container c=(Container)be;
        ItemStack held=a.getItemBySlot(EquipmentSlot.MAINHAND);
        if(!held.isEmpty()){
            if(a.distanceToSqr(b.getX()+.5,b.getY(),b.getZ()+.5)>4){move(a,b,1.1);return;}
            for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).isEmpty()&&c.canPlaceItem(i,held)){c.setItem(i,held.copy());c.setChanged();a.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);return;}return;
        }
        if(a.distanceToSqr(b.getX()+.5,b.getY(),b.getZ()+.5)>144){move(a,b,1.1);return;}
        for(ItemEntity item:l.getEntitiesOfClass(ItemEntity.class,a.getBoundingBox().inflate(6)))if(item.distanceToSqr(a)<36&&!item.getItem().isEmpty()){
            ItemStack stack=item.getItem();if(!(stack.is(Items.SWEET_BERRIES)||stack.is(Items.GLOW_BERRIES)||stack.is(Items.EGG)||stack.is(Items.FEATHER)||stack.is(Items.RABBIT_HIDE)||stack.is(Items.RABBIT)))continue;
            if(item.distanceToSqr(a)>2){a.getNavigation().moveTo(item,1.1);return;}
            a.setItemSlot(EquipmentSlot.MAINHAND,stack.copyWithCount(1));stack.shrink(1);if(stack.isEmpty())item.discard();return;
        }
    }
    private static boolean mail(ServerLevel l,Mob a,LivingEntity owner){
        ItemStack held=a.getItemBySlot(EquipmentSlot.MAINHAND);if(!held.is(Items.WRITTEN_BOOK)){put(a,"mailTo","");return false;}
        ServerPlayer to=null;try{to=l.getServer().getPlayerList().getPlayer(UUID.fromString(read(a,"mailTo","")));}catch(IllegalArgumentException ignored){}
        boolean returning=to==null||to.level()!=l||now(a)>=num(a,"mailUntil");
        Player target=returning?(owner instanceof Player p&&p.level()==l?p:null):to;
        if(target==null){mode(a,"WAIT");return true;}
        if(a.distanceToSqr(target)>4){if(a instanceof TamableAnimal t)t.setOrderedToSit(false);a.getNavigation().moveTo(target,1.25);return true;}
        ItemStack copy=held.copy();if(!target.getInventory().add(copy))return true;
        a.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);put(a,"mailTo","");mode(a,"FOLLOW");message(target,returning?"Tu loro ha devuelto el mensaje":"Te ha llegado un mensaje");return false;
    }
}

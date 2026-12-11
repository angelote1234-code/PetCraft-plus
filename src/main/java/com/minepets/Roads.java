package com.minepets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Bounded local corridor sampling. Never asks the world to generate a chunk. */
public final class Roads {
    public static final TagKey<Block> ROAD=TagKey.create(Registries.BLOCK,Identifier.fromNamespaceAndPath(Main.ID,"road_blocks"));
    public static boolean ridingType(Entity e){return e!=null&&(Main.type(e,"horse")||Main.type(e,"donkey")||Main.type(e,"mule")||Main.type(e,"skeleton_horse")||Main.type(e,"pig"));}
    public static boolean isRoad(Level l,BlockPos feet){return l.hasChunkAt(feet)&&(l.getBlockState(feet.below()).is(ROAD)||l.getBlockState(feet).is(ROAD));}
    public static boolean onRoad(Level l,Entity e){return surface(l,e.getX(),e.getY(),e.getZ())!=null;}
    private record Surface(BlockPos floor,double y,boolean road){}
    private static Surface surface(Level l,double x,double y,double z){return surface(l,x,y,z,false);}
    private static Surface surface(Level l,double x,double y,double z,boolean allowGap){
        int base=(int)Math.floor(y);Surface best=null;double error=Double.MAX_VALUE;
        for(int dy:new int[]{-1,0,1,-2,-3}){
            BlockPos b=BlockPos.containing(x,base+dy,z);
            if(!l.hasChunkAt(b)||!l.hasChunkAt(b.above()))continue;
            var state=l.getBlockState(b);boolean road=state.is(ROAD);
            if(state.is(Blocks.POWDER_SNOW)||!road&&!allowGap||!l.getFluidState(b.above()).isEmpty()||!l.getFluidState(b).isEmpty()||state.is(Blocks.MAGMA_BLOCK)||state.is(Blocks.CAMPFIRE)||state.is(Blocks.SOUL_CAMPFIRE)||state.is(Blocks.CACTUS)||state.is(Blocks.SWEET_BERRY_BUSH)||l.getBlockState(b.above()).is(Blocks.FIRE)||l.getBlockState(b.above()).is(Blocks.SOUL_FIRE))continue;
            var shape=state.getCollisionShape(l,b);if(shape.isEmpty())continue;
            double top=b.getY()+shape.max(Direction.Axis.Y),d=Math.abs(top-y);
            if(!InterfaceRules.roadStepAllowed(top-y)||d>=error)continue;
            best=new Surface(b,top,road);error=d;
        }return best;
    }
    private static boolean clear(Level l,Entity e,double x,double y,double z){
        // A dirt path is 1/16 block lower than neighboring grass. Ignore that
        // tiny lip so a mount can recenter on a two-block-wide path.
        AABB box=e.getBoundingBox().move(x-e.getX(),y-e.getY()+.09,z-e.getZ()).inflate(.035,0,.035);
        // Include head clearance for the rider, not just the mount's own body.
        if(e.isVehicle())box=new AABB(box.minX,box.minY,box.minZ,box.maxX,Math.max(box.maxY,y+e.getBbHeight()+.70),box.maxZ);
        for(double bx:new double[]{box.minX,box.maxX})for(double bz:new double[]{box.minZ,box.maxZ})if(!l.hasChunkAt(BlockPos.containing(bx,y,bz)))return false;
        return !l.getBlockCollisions(e,box).iterator().hasNext();
    }
    private static Surface at(Level l,Entity e,double x,double y,double z){return at(l,e,x,y,z,false);}
    private static Surface at(Level l,Entity e,double x,double y,double z,boolean gap){
        Surface s=surface(l,x,y,z,gap);if(s==null)return null;
        if(clear(l,e,x,s.y,z))return s;
        // While crossing a one-block descent, the rear of the mount still overlaps the higher step.
        if(s.y<y&&y-s.y<=1.05&&clear(l,e,x,y,z))return s;
        if(e.getY()>s.y+.10&&e.getY()-s.y<=1.05&&clear(l,e,x,e.getY(),z))return s;
        return null;
    }
    public static BlockPos nearToward(Level l,Entity mount,BlockPos target){BlockPos from=mount.blockPosition();BlockPos best=null;double score=Double.MAX_VALUE;for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++){if(dx==0&&dz==0)continue;double x=from.getX()+dx+.5,z=from.getZ()+dz+.5;Surface s=at(l,mount,x,mount.getY(),z);if(s==null)continue;BlockPos b=BlockPos.containing(x,s.y+.01,z);if(b.distSqr(target)>=from.distSqr(target)-1)continue;double cost=b.distSqr(target)+from.distSqr(b)*.15;if(cost<score){score=cost;best=b;}}return best;}
    // The front hooves reach a step before the center does. Test the highest
    // support touched by the footprint, then let vanilla handle the actual step.
    private static boolean footprint(Level l,Entity e,double x,double z,Surface center){
        double radius=e.getBbWidth()*.5+.001;
        double top=center.y;
        for(int bx=(int)Math.floor(x-radius);bx<=Math.floor(x+radius);bx++)
            for(int bz=(int)Math.floor(z-radius);bz<=Math.floor(z+radius);bz++){
                Surface floor=surface(l,bx+.5,center.y,bz+.5,true);
                if(floor==null||!InterfaceRules.roadStepAllowed(floor.y-center.y))return false;
                if(!floor.road&&floor.y>center.y+.09)return false;
                top=Math.max(top,floor.y);
                for(int h=1;h<=Math.ceil(e.getBbHeight()+1.5);h++){
                    BlockPos pos=floor.floor.above(h);
                    var state=l.getBlockState(pos);
                    if(!state.getFluidState().isEmpty()||state.is(Blocks.FIRE)||state.is(Blocks.SOUL_FIRE)
                        ||state.is(Blocks.SWEET_BERRY_BUSH)||state.is(Blocks.POWDER_SNOW)
                        ||state.is(Blocks.CACTUS)||state.is(Blocks.CAMPFIRE)||state.is(Blocks.SOUL_CAMPFIRE))return false;
                }
            }
        if(top-e.getY()>e.maxUpStep()+.06)return false;
        AABB box=e.getBoundingBox().move(x-e.getX(),top-e.getY()+.005,z-e.getZ());
        if(e.getFirstPassenger()!=null){
            var rider=e.getFirstPassenger();
            double height=Math.max(e.getBbHeight()+.70,rider.getY()-e.getY()+rider.getBbHeight());
            box=new AABB(box.minX,box.minY,box.minZ,box.maxX,Math.max(box.maxY,top+height),box.maxZ);
        }
        return l.getWorldBorder().isWithinBounds(box)&&!l.getBlockCollisions(e,box).iterator().hasNext();
    }

    public static double clearance(Entity e,float yaw,double distance,Object material){
        Level l=e.level();
        double angle=Math.toRadians(yaw),dx=-Math.sin(angle),dz=Math.cos(angle),y=e.getY();
        int n=(int)Math.ceil(distance/.25);
        for(int i=1;i<=n;i++){
            double d=distance*i/n,x=e.getX()+dx*d,z=e.getZ()+dz*d;
            Surface s=surface(l,x,y,z);
            if(s==null||l.getBlockState(s.floor).getBlock()!=material||!footprint(l,e,x,z,s))return distance*(i-1)/n;
            y=s.y;
        }
        return distance;
    }
    static RoadCorridor.Grid grid(Level l,Entity mount){
        Map<Long,RoadCorridor.Cell> cache=new HashMap<>();
        return (x,z)->{
            long key=((long)x<<32)^(z&0xffffffffL);
            if(cache.containsKey(key))return cache.get(key);
            Surface s=surface(l,x+.5,mount.getY(),z+.5);
            // A stone layer under grass is not an exposed lane or shoulder.
            if(s!=null){
                BlockPos above=s.floor.above();
                if(!l.getBlockState(above).getCollisionShape(l,above).isEmpty())s=null;
            }
            RoadCorridor.Cell cell=s==null?null:new RoadCorridor.Cell(l.getBlockState(s.floor).getBlock(),s.y);
            cache.put(key,cell);return cell;
        };
    }
    public static RoadCorridor.Lane start(Level l,Entity mount,float yaw){
        if(!onRoad(l,mount))return null;
        int axis=RoadCorridor.axis(yaw);RoadCorridor.Grid grid=grid(l,mount);
        // Never start toward the opposite direction; camera chooses heading only once.
        RoadCorridor.Lane best=null;double score=Double.MAX_VALUE;
        for(int delta:new int[]{0,-1,1}){
            var candidate=RoadCorridor.find(grid,mount.getX(),mount.getZ(),axis+delta);if(candidate==null)continue;
            double error=Math.abs(InterfaceRules.angleDelta(candidate.axis()*90f,yaw));
            if(error<score&&error<=100){score=error;best=candidate;}
        }
        return best;
    }
}

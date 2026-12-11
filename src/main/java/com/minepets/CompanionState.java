package com.minepets;
public final class CompanionState {
    public static final long LOST_TICKS=1200;
    // Independent roll for each valid custom taming interaction. Native taming is unchanged.
    public static double tamingChance(String kind) { return switch(kind) {
        case "enderman" -> .07;
        case "wither" -> .13;
        case "bee", "chicken" -> .25;
        case "pig", "slime", "cow", "sheep", "fox", "axolotl", "camel" -> .33;
        default -> 0;
    }; }
    public static boolean tameRoll(String kind,double roll){return roll>=0 && roll<tamingChance(kind);}
    public static boolean endermanBlinkDue(double distanceSquared,long now,long next){return distanceSquared>16 && now>=next;}
    // Main loop runs every ten ticks; spread index refreshes over four groups.
    public static boolean indexDue(long tick,int identity){return Math.floorMod(tick/10,4)==Math.floorMod(identity,4);}
    public static double quantizeBonus(double value){return Math.round(value*1000)/1000.0;}
    public static boolean validDeed(String animal, String bound, String owner, String issuer, String nonce, String current){return animal.equals(bound)&&owner.equals(issuer)&&!nonce.isEmpty()&&nonce.equals(current);}
    public enum Mode { FOLLOW, WAIT, FREE, HOME, CAVE, CLOSE }
    public static boolean followsOwner(String mode){return "FOLLOW".equals(mode)||"CLOSE".equals(mode)||"CAVE".equals(mode);}
    public static float followStart(boolean close,float normal){return close?1.45f:normal;}
    public static float followStop(boolean close,float normal){return close?.85f:normal;}
    public record HeelVector(double x,double z) {}
    // Direction comes from actual horizontal travel, not camera turns while idle.
    public static HeelVector heelHeading(double hx,double hz,double dx,double dz){
        double length=Math.hypot(dx,dz);
        if(length<.025||length>2)return new HeelVector(hx,hz);
        double x=dx/length,z=dz/length;
        // An about-face must not collapse the vector to zero.
        if(hx*x+hz*z<-.7)return new HeelVector(x,z);
        double a=hx*.72+x*.28,b=hz*.72+z*.28,n=Math.hypot(a,b);
        return new HeelVector(a/n,b/n);
    }
    public static HeelVector heelOffset(double hx,double hz,int side){return new HeelVector(-hz*.68*side-hx*.34,hx*.68*side-hz*.34);}
    public static HeelVector heelCorrection(double dx,double dz){
        double length=Math.hypot(dx,dz);
        if(length<.035)return new HeelVector(0,0);
        double step=Math.min(.48,length*.86);
        return new HeelVector(dx*step/length,dz*step/length);
    }
    public static boolean heelLocalRange(double dx,double dy,double dz){return dx*dx+dz*dz<=9&&Math.abs(dy)<=2;}
    public static boolean heelJumpHeight(double rise){return rise>.30&&rise<=1.0;}
    public static double heelFloorOffset(java.util.function.DoublePredicate supported){
        if(supported.test(0))return 0;
        for(int i=1;i<=5;i++){
            double h=i*.25;
            if(h<=1&&supported.test(h))return h;
            if(supported.test(-h))return -h;
        }
        return Double.NaN;
    }
    public Mode mode = Mode.FOLLOW;
    private int criticalUses;
    public boolean consumeCritical() { if (criticalUses >= 3) return false; criticalUses++; return true; }
    public int remainingCritical() { return 3-criticalUses; }
    public static int witherLimit(int players,int override){return override>0?override:Math.max(1,players/20);}
    public static int llamaSlots(int strength) { return switch(strength) { case 1 -> 9; case 2 -> 12; case 3 -> 15; case 4 -> 18; case 5 -> 27; default -> throw new IllegalArgumentException(); }; }
    public static double travelBonus(int seconds) { return seconds >= 30 ? .15 : seconds >= 20 ? .10 : seconds >= 10 ? .05 : 0; }
    public static double donkeyBonus(int carrots) { return Math.max(0, Math.min(4, carrots)) * .10; }
    public static double llamaResistance(int count) { return count >= 7 ? .15 : count >= 5 ? .10 : count >= 3 ? .05 : 0; }
}

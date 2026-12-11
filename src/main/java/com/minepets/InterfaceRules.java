package com.minepets;

/** Pure layout and steering functions, independent of Minecraft runtime. */
public final class InterfaceRules {
    private InterfaceRules() {}
    public static final int COLUMNS=5, ROWS=3, VISIBLE=COLUMNS*ROWS;
    public static int maxScroll(int slots){return Math.max(0,(slots+COLUMNS-1)/COLUMNS-ROWS);}
    public static int visibleIndex(int slot,int scroll){int n=slot-scroll*COLUMNS;return n>=0&&n<VISIBLE?n:-1;}
    public static double laneScore(double distance,double imbalance,double clearance,int angle){return distance*6-imbalance*4+clearance*2-Math.abs(angle)*.13;}
    public static boolean roadStepAllowed(double heightDelta){return Math.abs(heightDelta)<=1.05;}
    public static int roadGap(int previous,boolean road){return road?0:previous>=2?-1:previous+1;}
    public static float angleDelta(float target,float current){float delta=(target-current)%360f;if(delta>=180f)delta-=360f;if(delta< -180f)delta+=360f;return delta;}
    public static float steer(float current,float target){float delta=angleDelta(target,current);if(Math.abs(delta)<.3f)return current+delta;float step=Math.min(9f,Math.abs(delta)*.28f);return current+Math.copySign(step,delta);}
    public static float targetSpeed(float error){return Math.max(.32f,1f-Math.abs(error)/105f);}
    public static float approach(float current,float target,float step){return current+Math.max(-step,Math.min(step,target-current));}
}

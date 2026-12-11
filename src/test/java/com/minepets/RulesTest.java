package com.minepets;
public final class RulesTest {
 public static void main(String[] args) {
  for(String mode:new String[]{"FOLLOW","CLOSE","CAVE"})if(!CompanionState.followsOwner(mode))throw new AssertionError("follow/recovery "+mode);
  for(String mode:new String[]{"FREE","WAIT","HOME"})if(CompanionState.followsOwner(mode))throw new AssertionError("non-follow "+mode);
  if(CompanionState.followStop(true,1.4f)>=CompanionState.followStart(true,2f)||CompanionState.followStart(true,2f)>=2f||CompanionState.followStop(false,1.4f)!=1.4f||CompanionState.followStart(false,2f)!=2f)throw new AssertionError("close follow hysteresis");
  var heel=CompanionState.heelOffset(0,1,1);eq(heel.x(),-.68);eq(heel.z(),-.34);
  var mirror=CompanionState.heelOffset(0,1,-1);eq(mirror.x(),.68);eq(mirror.z(),-.34);
  var stationary=CompanionState.heelHeading(0,1,.001,0);eq(stationary.x(),0);eq(stationary.z(),1);
  var reverse=CompanionState.heelHeading(0,1,0,-.2);eq(reverse.x(),0);eq(reverse.z(),-1);
  var steer=CompanionState.heelHeading(0,1,.2,0);eq(Math.hypot(steer.x(),steer.z()),1);
  var quiet=CompanionState.heelCorrection(.01,.01);eq(quiet.x(),0);eq(quiet.z(),0);
  var capped=CompanionState.heelCorrection(3,4);eq(Math.hypot(capped.x(),capped.z()),.48);
  if(!CompanionState.heelLocalRange(.8,1,.4)||!CompanionState.heelLocalRange(.8,-1,.4)||CompanionState.heelLocalRange(.8,2.1,.4)||CompanionState.heelLocalRange(3.1,0,0))throw new AssertionError("local heel terrain bounds");
  if(!CompanionState.heelJumpHeight(.5)||!CompanionState.heelJumpHeight(1)||CompanionState.heelJumpHeight(0)||CompanionState.heelJumpHeight(-1)||CompanionState.heelJumpHeight(1.25))throw new AssertionError("heel jump bounds");
  eq(CompanionState.heelFloorOffset(h->h==1),1);
  eq(CompanionState.heelFloorOffset(h->h==.5),.5);
  eq(CompanionState.heelFloorOffset(h->h==-1),-1);
  eq(CompanionState.heelFloorOffset(h->h==0||h==1),0);
  if(!Double.isNaN(CompanionState.heelFloorOffset(h->h==-2||h==1.5)))throw new AssertionError("unsafe ledge must use normal navigation");
  double catZ=0,ownerZ=.34;
  for(int tick=0;tick<100;tick++){ownerZ+=.28;catZ+=CompanionState.heelCorrection(0,ownerZ-.34-catZ).z();}
  if(Math.abs(ownerZ-.34-catZ)>.07)throw new AssertionError("heel lag on continuous travel");
  for(String kind:new String[]{"pig","slime","cow","sheep","fox","axolotl","camel","bee","chicken","enderman","wither"}){
    double chance=CompanionState.tamingChance(kind);
    if(chance<=0||chance>=1||!CompanionState.tameRoll(kind,0)||CompanionState.tameRoll(kind,chance)||CompanionState.tameRoll(kind,.99999))throw new AssertionError("independent taming roll "+kind);
  }
  if(CompanionState.tameRoll("wolf",0)||CompanionState.tamingChance("enderman")>=CompanionState.tamingChance("wither"))throw new AssertionError("native or rarity");
  if(CompanionState.endermanBlinkDue(16,20,20)||CompanionState.endermanBlinkDue(25,19,20)||!CompanionState.endermanBlinkDue(25,20,20))throw new AssertionError("blink cooldown");
  if(CompanionState.LOST_TICKS!=60*20)throw new AssertionError("home timeout");
  if(!CompanionState.validDeed("animal","animal","owner","owner","nonce","nonce")||CompanionState.validDeed("animal","animal","owner2","owner","nonce","nonce")||CompanionState.validDeed("animal","animal","owner","owner","nonce","")||CompanionState.validDeed("animal","other","owner","owner","nonce","nonce"))throw new AssertionError("deed validation");
  for(int id=-12;id<=12;id++){int hits=0;for(int tick=0;tick<40;tick+=10)if(CompanionState.indexDue(tick,id))hits++;if(hits!=1)throw new AssertionError("index stagger");}
  eq(CompanionState.quantizeBonus(.15000001),.15);eq(CompanionState.quantizeBonus(.05001),.05);
  CompanionState s=new CompanionState();
  for(int i=0;i<3;i++){if(!s.consumeCritical()||s.remainingCritical()!=2-i)throw new AssertionError("critical");}
  if(s.consumeCritical())throw new AssertionError("fourth critical");
  int[] caps={9,12,15,18,27};for(int i=1;i<=5;i++)if(CompanionState.llamaSlots(i)!=caps[i-1])throw new AssertionError("slots");
  eq(CompanionState.travelBonus(9),0);eq(CompanionState.travelBonus(10),.05);eq(CompanionState.travelBonus(20),.10);eq(CompanionState.travelBonus(30),.15);
  eq(CompanionState.donkeyBonus(-1),0);eq(CompanionState.donkeyBonus(3),.30);eq(CompanionState.donkeyBonus(5),.40);
  eq(CompanionState.llamaResistance(2),0);eq(CompanionState.llamaResistance(3),.05);eq(CompanionState.llamaResistance(5),.10);eq(CompanionState.llamaResistance(10),.15);
  // Every stored cargo index must be reachable, without overlap in a viewport.
  for(int size:new int[]{18,27,36}){
    boolean[] seen=new boolean[size];
    for(int row=0;row<=InterfaceRules.maxScroll(size);row++){
      boolean[] occupied=new boolean[15];
      for(int i=0;i<size;i++){int n=InterfaceRules.visibleIndex(i,row);if(n>=0){if(occupied[n])throw new AssertionError("overlap");occupied[n]=true;seen[i]=true;}}
    }
    for(boolean v:seen)if(!v)throw new AssertionError("unreachable cargo slot");
  }
  eq(InterfaceRules.angleDelta(-179,179),2);eq(InterfaceRules.angleDelta(179,-179),-2);
  for(float target:new float[]{-90,90,179,-179}){float yaw=0;for(int i=0;i<80;i++){float next=InterfaceRules.steer(yaw,target);if(Math.abs(InterfaceRules.angleDelta(next,yaw))>9.001f)throw new AssertionError("snap");yaw=next;}if(Math.abs(InterfaceRules.angleDelta(target,yaw))>.31f)throw new AssertionError("turn did not converge");}
  if(InterfaceRules.targetSpeed(90)>=InterfaceRules.targetSpeed(0))throw new AssertionError("corner speed");
  eq(CompanionState.witherLimit(1,0),1);eq(CompanionState.witherLimit(39,0),1);eq(CompanionState.witherLimit(40,0),2);eq(CompanionState.witherLimit(50,1),1);
  if(InterfaceRules.laneScore(5,0,1,8)<=InterfaceRules.laneScore(5,1.4,0,0))throw new AssertionError("center preference");
  if(InterfaceRules.laneScore(5,0,1,0)<=InterfaceRules.laneScore(1.5,0,1,0))throw new AssertionError("road continuity");
  if(!InterfaceRules.roadStepAllowed(-1)||!InterfaceRules.roadStepAllowed(1)||InterfaceRules.roadStepAllowed(-2))throw new AssertionError("road height");
  int gap=InterfaceRules.roadGap(0,false);gap=InterfaceRules.roadGap(gap,false);if(gap!=2||InterfaceRules.roadGap(gap,false)!=-1||InterfaceRules.roadGap(gap,true)!=0)throw new AssertionError("bounded road gap");
  testCorridors();
  System.out.println("OK: corredores de 2/3 bloques, curvas y cruces");
  System.out.println("OK: desniveles y limite de discontinuidad (reglas puras)");
  System.out.println("OK: interfaz de carga y suavizado de giros");
  System.out.println("OK: reglas puras de rescate, carga, viaje, motivacion y caravanas");
 }
 private static void testCorridors(){
  RoadCorridor.Cell stone=new RoadCorridor.Cell("stone",0);
  for(int w=2;w<=3;w++){
   final int width=w;
   RoadCorridor.Grid straight=(x,z)->x>=0&&x<width&&z>=-15&&z<=15?stone:null;
   for(double x:new double[]{.25,width*.5,width-.25}){
    var lane=RoadCorridor.find(straight,x,.5,0);if(lane==null||lane.width()!=w)throw new AssertionError("width "+w);eq(lane.center(),-w*.5);
    var plan=RoadCorridor.plan(straight,lane,x,.5,0);if(plan==null||plan.end()||plan.turn()!=null)throw new AssertionError("straight");eq(plan.x(),w*.5);
    var end=RoadCorridor.plan(straight,lane,w*.5,14.4,0);if(end==null||!end.end()||end.turn()!=null||end.z()<14.4)throw new AssertionError("dead end");
   }
   if(RoadCorridor.find(straight,w*.5,.5,1)!=null)throw new AssertionError("false transverse road");
   for(int sign:new int[]{-1,1}){
    RoadCorridor.Grid corner=(x,z)->(x>=0&&x<width&&z>=-15&&z<width||z>=0&&z<width&&(sign==1?x<=20&&x>=0:x>=-20&&x<width))?stone:null;
    var lane=RoadCorridor.find(corner,w*.5,-3.5,0);
    for(double z:new double[]{-3.5,-1.0,0.2,w*.5-.25}){
     var plan=RoadCorridor.plan(corner,lane,w*.5,z,0);if(plan==null||plan.turn()==null||plan.turn().axis()!=(sign==1?3:1))throw new AssertionError("corner "+w+" "+sign+" "+z+" "+plan);eq(plan.x(),w*.5);eq(plan.z(),w*.5);
     var next=RoadCorridor.plan(corner,plan.turn(),plan.x(),plan.z(),0);if(next==null||next.turn()!=null||next.end())throw new AssertionError("turn exit");
    }
   }
   RoadCorridor.Grid cross=(x,z)->(x>=0&&x<width||z>=0&&z<width)?stone:null;
   var lane=RoadCorridor.find(cross,w*.5,-2,0);
   var plan=RoadCorridor.plan(cross,lane,w*.5,-2,0);if(plan.turn()!=null||plan.end())throw new AssertionError("cross straight");
   for(int turn:new int[]{-1,1}){var branch=RoadCorridor.plan(cross,lane,w*.5,-2,turn);if(branch.turn()==null||!branch.selected()||branch.turn().axis()!=Math.floorMod(turn,4))throw new AssertionError("cross choice");eq(branch.z(),w*.5);}
   RoadCorridor.Grid tee=(x,z)->(x>=0&&x<width&&z<width||z>=0&&z<width)?stone:null;
   var t=RoadCorridor.plan(tee,RoadCorridor.find(tee,w*.5,-2,0),w*.5,-2,0);if(!t.end()||t.turn()!=null)throw new AssertionError("T must not U-turn");
  }
  // Every heading, both turn signs, and width transitions. Signed coordinates
  // are intentionally translated through negative world positions.
  for(int axis=0;axis<4;axis++)for(int incoming=2;incoming<=3;incoming++)for(int outgoing=2;outgoing<=3;outgoing++)for(int turn:new int[]{-1,1}){
   final int a=axis, iw=incoming,ow=outgoing,t=turn;
   RoadCorridor.Grid corner=(x,z)->{
    double f=RoadCorridor.along(a,x+.5-17,z+.5+23),side=RoadCorridor.side(a,x+.5-17,z+.5+23);
    return (side>=0&&side<iw&&f>=-15&&f<ow||f>=0&&f<ow&&(t>0?side>=0&&side<20:side>=-20&&side<iw))?stone:null;
   };
   double x=17+RoadCorridor.dx(a)*-2.5+RoadCorridor.dx(a+1)*iw*.5,z=-23+RoadCorridor.dz(a)*-2.5+RoadCorridor.dz(a+1)*iw*.5;
   var lane=RoadCorridor.find(corner,x,z,a);if(lane==null||lane.width()!=iw)throw new AssertionError("rotated start");
   var plan=RoadCorridor.plan(corner,lane,x,z,0);if(plan==null||plan.turn()==null||plan.turn().axis()!=Math.floorMod(a+t,4)||plan.turn().width()!=ow)throw new AssertionError("rotated corner "+a+" "+iw+" "+ow+" "+t+" "+plan);
   double exit=RoadCorridor.along(plan.turn().axis(),plan.x(),plan.z());
   var next=RoadCorridor.plan(corner,plan.turn(),plan.x(),plan.z(),-t,exit+.8);if(next==null||next.turn()!=null)throw new AssertionError("no turn back into same junction");
  }
  if(RoadCorridor.find((x,z)->stone,1,.5,0)!=null)throw new AssertionError("open field");
  if(RoadCorridor.find((x,z)->x==0?stone:null,.5,.5,0)!=null)throw new AssertionError("one block");
  for(int offset=0;offset<2;offset++){
   final int edge=offset;
   RoadCorridor.Grid narrowing=(x,z)->(z<6?x>=0&&x<3:x>=edge&&x<edge+2)?stone:null;
   var wide=RoadCorridor.find(narrowing,1.5,-4,0);
   var narrow=RoadCorridor.adapt(narrowing,wide,1.5,1.25);
   if(narrow.width()!=2)throw new AssertionError("early alignment");
   eq(narrow.center(),-edge-1.0);
   if(!RoadCorridor.adapt(narrowing,narrow,1.5,2.25).equals(narrow))throw new AssertionError("width oscillation");
   RoadCorridor.Grid widening=(x,z)->narrowing.at(x,11-z);
   eq(RoadCorridor.adapt(widening,narrow,edge+1,6.1).center(),-1.5);
  }
  RoadCorridor.Grid square=(x,z)->(x>=0&&x<2||z>=4)?stone:null;
  var beforeSquare=RoadCorridor.find(square,1,-1,0);
  if(!RoadCorridor.plan(square,beforeSquare,1,.5,0).end())throw new AssertionError("unbounded square");
  var slope=(RoadCorridor.Grid)(x,z)->x>=0&&x<=1?new RoadCorridor.Cell("stone",z>=2?1:0):null;
  var cliff=(RoadCorridor.Grid)(x,z)->x>=0&&x<=1?new RoadCorridor.Cell("stone",z>=2?2:0):null;
  var lane=RoadCorridor.find(slope,1,.5,0);if(lane==null||RoadCorridor.plan(slope,lane,1,.5,0).end())throw new AssertionError("step");
  if(!RoadCorridor.plan(cliff,lane,1,.5,0).end())throw new AssertionError("cliff");
 }
 private static void eq(double a,double b){if(Math.abs(a-b)>1e-9)throw new AssertionError(a+" != "+b);}
}

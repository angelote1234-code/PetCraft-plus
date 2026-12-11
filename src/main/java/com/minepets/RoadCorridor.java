package com.minepets;

/** Cardinal centerline planner. Signed grid coordinates are projections on
 * the forward and right axes, so even-width roads have exact integer centers. */
public final class RoadCorridor {
    private RoadCorridor() {}
    public record Cell(Object material,double height) {}
    @FunctionalInterface public interface Grid { Cell at(int x,int z); }
    public record Lane(int axis,int start,int width,Object material) {public double center(){return start+width*.5;}}
    public record Plan(double x,double z,Lane turn,boolean selected,boolean end) {}
    public static int axis(float yaw){return Math.floorMod(Math.round(yaw/90f),4);}
    public static int dx(int axis){return switch(Math.floorMod(axis,4)){case 1->-1;case 3->1;default->0;};}
    public static int dz(int axis){return switch(Math.floorMod(axis,4)){case 0->1;case 2->-1;default->0;};}
    public static double along(int a,double x,double z){return x*dx(a)+z*dz(a);}
    public static double side(int a,double x,double z){return along(a+1,x,z);}
    private static Cell at(Grid g,int a,int row,int side){return g.at((int)Math.floor(dx(a)*(row+.5)+dx(a+1)*(side+.5)),(int)Math.floor(dz(a)*(row+.5)+dz(a+1)*(side+.5)));}
    private static boolean same(Cell a,Cell b){return a!=null&&b!=null&&a.material().equals(b.material())&&Math.abs(a.height()-b.height())<=1.05;}
    private static boolean row(Grid g,Lane l,int r){Cell prev=null;for(int s=l.start;s<l.start+l.width;s++){Cell c=at(g,l.axis,r,s);if(c==null||!l.material.equals(c.material())||prev!=null&&!same(prev,c))return false;prev=c;}return true;}
    private static boolean connected(Grid g,Lane l,int a,int b){if(!row(g,l,a)||!row(g,l,b))return false;for(int s=l.start;s<l.start+l.width;s++)if(!same(at(g,l.axis,a,s),at(g,l.axis,b,s)))return false;return true;}
    private static int extent(Grid g,Lane l,int origin,int sign,int max){int r=origin;while(Math.abs(r-origin)<max&&connected(g,l,r,r+sign))r+=sign;return r;}
    private static boolean edge(Grid g,Lane l,int r,boolean left){int s=left?l.start:l.start+l.width-1;return !same(at(g,l.axis,r,s),at(g,l.axis,r,s+(left?-1:1)));}
    /** Choose the lane once. Allow boundaries behind or ahead of an intersection. */
    public static Lane find(Grid g,double x,double z,int a){
        a=Math.floorMod(a,4);double s=side(a,x,z);int r=(int)Math.floor(along(a,x,z));Lane best=null;double score=-1e9;
        for(int w=2;w<=3;w++)for(int start=(int)Math.floor(s)-w+1;start<=(int)Math.floor(s);start++){
            Cell c=at(g,a,r,start);if(c==null)continue;Lane l=new Lane(a,start,w,c.material());if(!row(g,l,r))continue;
            int lo=extent(g,l,r,-1,5),hi=extent(g,l,r,1,6);if(hi-lo+1<3)continue;
            boolean e1=false,e2=false;for(int i=lo;i<=hi;i++){e1|=edge(g,l,i,true);e2|=edge(g,l,i,false);}
            if(!e1||!e2)continue;
            double v=(hi-lo)*.6-Math.abs(l.center()-s)*2+w*.2;
            if(v>score){best=l;score=v;}
        }return best;
    }
    /** Change width only after confirming both edges of three consecutive
     * cross sections. A side street has an open edge and cannot steal the lane. */
    private static boolean wider(Grid g,Lane in,int r){
        for(int start=in.start-1;start<=in.start;start++){
            Lane wide=new Lane(in.axis,start,3,in.material);
            if(row(g,wide,r)&&edge(g,wide,r,true)&&edge(g,wide,r,false))return true;
        }
        return false;
    }
    public static Lane adapt(Grid g,Lane in,double x,double z) {
        int r=(int)Math.floor(along(in.axis,x,z));
        int width=5-in.width;
        for(int first=r;first<=r+(width==2?5:0);first++){
            if(!row(g,in,first)&&first>r&&!row(g,in,first-1))break;
            for(int offset=0;offset<=1;offset++){
                Lane next=new Lane(in.axis,in.start+(in.width==3?offset:-offset),width,in.material);
                if(!row(g,next,first)||!edge(g,next,first,true)||!edge(g,next,first,false))continue;
                boolean valid=true;
                for(int i=first+1;i<=first+2;i++){
                    if(!connected(g,next,i-1,i)||!edge(g,next,i,true)||!edge(g,next,i,false)){valid=false;break;}
                }
                if(!valid)continue;
                // Narrow early to align BEFORE the edge. Widen only once inside.
                if(width==3&&(!row(g,next,r+3)||!row(g,next,r+4)||!row(g,next,r+5)))continue;
                if(extent(g,next,r,1,first-r)==first&&row(g,next,r))return next;
            }
        }
        return in;
    }

    /** Search only perpendicular branches with at least three rows beyond the
     * incoming strip. Its width determines the actual turn center. */
    private static Lane branch(Grid g,Lane in,int first,int width,int turn){
        int a=Math.floorMod(in.axis+turn,4);double f=first+width*.5,s=in.center();
        double x=dx(in.axis)*f+dx(in.axis+1)*s,z=dz(in.axis)*f+dz(in.axis+1)*s;
        double branchSide=side(a,x,z);int start=(int)Math.round(branchSide-width*.5);
        Lane out=new Lane(a,start,width,in.material);
        int cross=(int)Math.floor(along(a,x,z));
        if(!row(g,out,cross))return null;
        int outside=(int)Math.round(along(a,dx(in.axis)*f+dx(in.axis+1)*(s+turn*in.width*.5),dz(in.axis)*f+dz(in.axis+1)*(s+turn*in.width*.5)));
        // outside is the first row strictly beyond the incoming strip.
        for(int r=cross;r<outside+2;r++)if(!connected(g,out,r,r+1))return null;
        boolean left=false,right=false;for(int r=outside;r<=outside+2;r++){left|=edge(g,out,r,true);right|=edge(g,out,r,false);}
        return left&&right?out:null;
    }
    private static Plan point(Lane l,double f,Lane turn,boolean selected,boolean end){return new Plan(dx(l.axis)*f+dx(l.axis+1)*l.center(),dz(l.axis)*f+dz(l.axis+1)*l.center(),turn,selected,end);}
    public static Plan plan(Grid g,Lane in,double x,double z,int requested){return plan(g,in,x,z,requested,Double.NEGATIVE_INFINITY);}
    public static Plan plan(Grid g,Lane in,double x,double z,int requested,double turnAllowedAfter){
        double f=along(in.axis,x,z);int r=(int)Math.floor(f);
        if(!row(g,in,r))return null;
        int last=extent(g,in,r,1,9);int open=0;
        for(int i=r;i<=last;i++){
            if(edge(g,in,i,true)&&edge(g,in,i,false)||in.width==2&&wider(g,in,i))open=0;
            else if(++open>=4){last=i-4;break;}
        }
        double end=last+.12; // leave .88 block of support at the edge
        Lane chosen=null;double at=Double.POSITIVE_INFINITY;boolean explicit=false;
        for(int first=r-2;first<=Math.min(last,r+6);first++)for(int w=2;w<=3;w++){
            double mid=first+w*.5;if(mid<f-.12||mid<turnAllowedAfter||first+w-1>last)continue;
            Lane left=branch(g,in,first,w,-1),right=branch(g,in,first,w,1);
            Lane candidate=requested<0?left:requested>0?right:null;boolean selected=candidate!=null;
            // Straight has priority; automatic turn only at the terminal intersection.
            if(candidate==null&&first+w-1==last&&(left==null)!=(right==null))candidate=left!=null?left:right;
            if(candidate!=null&&(mid<at-.001||Math.abs(mid-at)<.001&&candidate.width>chosen.width)){chosen=candidate;at=mid;explicit=selected;}
        }
        if(chosen!=null)return point(in,at,chosen,explicit,false);
        // Receding horizon: do not classify a long straight road as a dead end.
        boolean terminal=last<r+9;
        return point(in,terminal?Math.max(f,end):f+3,null,false,terminal);
    }
}

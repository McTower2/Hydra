import java.util.*;

// A mouse gesture owns a single footprint, even at self-intersections.
final class Walls {
    static final class StrokePath {
        final List<java.awt.geom.Point2D.Double> points=new ArrayList<>();
        final BitSet cells=new BitSet();
        void add(double x,double y){
            if(!points.isEmpty() && points.get(points.size()-1).distance(x,y)<.16)return;
            points.add(new java.awt.geom.Point2D.Double(x,y));
        }
        void rasterize(WorldGrid w){
            for(int i=0;i<points.size();i++){
                java.awt.geom.Point2D.Double a=points.get(Math.max(0,i-1)), b=points.get(i);
                // Sweep a fixed disk at sub-cell intervals, including both endpoints.
                int steps=Math.max(1,(int)Math.ceil(a.distance(b)*4));
                for(int j=0;j<=steps;j++){
                    double x=a.x+(b.x-a.x)*j/steps,y=a.y+(b.y-a.y)*j/steps;
                    for(int v=Math.max(0,(int)y-1);v<=Math.min(w.h-1,(int)y+1);v++)
                    for(int u=Math.max(0,(int)x-1);u<=Math.min(w.w-1,(int)x+1);u++)
                        if(Math.hypot(u+.5-x,v+.5-y)<=1.05)cells.set(v*w.w+u);
                }
            }
        }
        double distance(double x,double y){
            double best=Double.POSITIVE_INFINITY;
            for(int i=0;i<points.size();i++){
                java.awt.geom.Point2D.Double a=points.get(Math.max(0,i-1)),b=points.get(i);
                best=Math.min(best,java.awt.geom.Line2D.ptSegDist(a.x,a.y,b.x,b.y,x,y));
            }
            return best;
        }
    }
    final WorldGrid grid;
    final int[] count;
    final List<StrokePath> items=new ArrayList<>();
    int revision;
    Walls(WorldGrid grid){this.grid=grid;count=new int[grid.n];}

    StrokePath nearest(double x,double y){
        StrokePath best=null;
        double limit=2.2;
        for(StrokePath s:items){
            double d=s.distance(x,y);
            if(d<=limit){best=s;limit=d;}
        }
        return best;
    }
    void erase(double x,double y){
        StrokePath s=nearest(x,y);
        if(s==null)return;
        for(int i=s.cells.nextSetBit(0);i>=0;i=s.cells.nextSetBit(i+1))
            grid.wall[i]=--count[i]>0;
        items.remove(s);revision++;
    }
    // Move covered agents to the closest free cell. Reject a completely sealed grid.
    void build(StrokePath s,List<Agent> agents){
        if(items.size()>=256||s==null)return;
        s.rasterize(grid);
        int free=0,added=0;
        for(int i=0;i<grid.n;i++)if(count[i]==0){
            if(s.cells.get(i))added++;else free++;
        }
        if(free==0||added==0)return;
        items.add(s);revision++;
        for(int i=s.cells.nextSetBit(0);i>=0;i=s.cells.nextSetBit(i+1)){
            count[i]++;grid.wall[i]=true;grid.water[i]=0;
        }
        Map<Integer,Integer> exits=new HashMap<>();
        for(Agent a:agents){
            int cell=grid.cell(a.x,a.y);
            if(!grid.wall[cell])continue;
            int dest=exits.computeIfAbsent(cell,this::closestOpen);
            a.x=dest%grid.w+.5; a.y=dest/grid.w+.5;
            Arrays.fill(a.tx,a.x);Arrays.fill(a.ty,a.y);
            a.remaining=0;
        }
    }
    private int closestOpen(int cell){
        int best=-1,score=Integer.MAX_VALUE;
        for(int i=0;i<grid.n;i++)if(!grid.wall[i]){
            int x=i%grid.w-cell%grid.w,y=i/grid.w-cell/grid.w;
            int d=x*x+y*y;
            if(d<score){score=d;best=i;}
        }
        return best;
    }
}

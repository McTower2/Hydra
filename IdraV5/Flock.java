import processing.core.PVector;
import java.util.Random;

// All headings are computed before anyone moves. Positions are in grid cells.
final class Flock {
    private final PVector direction=new PVector(), spacing=new PVector(),
        alignment=new PVector(), center=new PVector(), escape=new PVector();

    // Inverse CDF of a truncated power law. Short trips are more frequent.
    static double distance(Random rng, ConfigLoader c){
        double exponent=1-c.levyExponent;
        return Math.pow(Math.pow(3,exponent)+rng.nextDouble()*
            (Math.pow(c.maxTrip,exponent)-Math.pow(3,exponent)),1/exponent);
    }

    private void add(PVector force,double weight){
        direction.add(force.normalize().mult((float)weight));
    }

    void plan(SimulationEngine e,Agent a){
        ConfigLoader c=e.c;
        WorldGrid w=e.grid;
        double wet=w.water[w.cell(a.x,a.y)];
        a.dry=wet<c.dryLevel?a.dry+1:Math.max(0,a.dry-3);
        if(wet>c.settleLevel){a.remaining=0; a.dry=0;}
        if(a.dry>=c.dryTicks && a.remaining<=0){
            a.remaining=distance(e.rng,c);
            a.bearing=a.angle+e.rng.nextGaussian()*1.25;
            a.dry=0;
            e.event("migration",a.x/w.w,a.y/w.h,a.remaining/c.maxTrip);
        }
        boolean travelling=a.remaining>0;
        spacing.set(0,0); alignment.set(0,0); center.set(0,0); escape.set(0,0);
        int b=e.bucket(a), budget=48;
        // Visit the home bucket first. The interaction index uses three-cell bins.
        scan: for(int offset=0;offset<25;offset++){
            int slot=offset==0?12:offset<=12?offset-1:offset;
            int dx=slot%5-2,dy=slot/5-2,k=b+dx+dy*e.stride;
            if(k<0||k>=e.first.length||b%e.stride+dx<0||b%e.stride+dx>=e.stride)continue;
            for(int j=e.first[k];j>=0;j=e.next[j]){
                if(budget--<=0)break scan;
                Agent other=e.agents.get(j);
                if(other==a)continue;
                float x=(float)(other.x-a.x), y=(float)(other.y-a.y);
                float d=x*x+y*y;
                if(d>36 || d<0.00001f)continue;
                if(d<2.25f)spacing.add(-x/d,-y/d);
                if(other.group==a.group){
                    center.add(x,y);
                    alignment.add((float)Math.cos(other.angle),(float)Math.sin(other.angle));
                }else if(d<16 && other.group.wealth>1.5*a.group.wealth) escape.add(-x/d,-y/d);
            }
        }
        double t=a.angle+e.rng.nextGaussian()*(travelling?.045:.14);
        direction.set((float)Math.cos(t),(float)Math.sin(t));
        add(spacing,c.separation);
        add(alignment,c.alignment);
        add(center,c.cohesion*(1-a.group.gini)*(travelling?.25:1));
        add(escape,c.avoidance);
        if(travelling)direction.add((float)(.48*Math.cos(a.bearing)),(float)(.48*Math.sin(a.bearing)));
        double left=t-.75,right=t+.75;
        double slope=w.water[w.cell(a.x+3*Math.cos(right),a.y+3*Math.sin(right))]
                    -w.water[w.cell(a.x+3*Math.cos(left),a.y+3*Math.sin(left))];
        a.planned=direction.heading()+c.waterPull*slope;
    }
}

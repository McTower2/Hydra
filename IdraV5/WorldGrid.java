import java.util.Random;

final class WorldGrid {
    final ConfigLoader c;
    final int w,h,n;
    final boolean[] wall;
    final double[] basin, damage;
    double[] water, next;
    double mean;

    WorldGrid(ConfigLoader config, Random rng) {
        c=config; w=c.cols; h=c.rows; n=w*h;
        water=new double[n]; next=new double[n]; basin=new double[n]; damage=new double[n]; wall=new boolean[n];
        // Superpose aquifers of different scales, independent of screen size.
        for(int k=0;k<34;k++){
            double x=rng.nextDouble()*w, y=rng.nextDouble()*h, r=h*(.035+.12*rng.nextDouble());
            for(int i=0;i<n;i++){
                double dx=i%w-x, dy=i/w-y;
                basin[i]+=.37*Math.exp(-(dx*dx+dy*dy)/(r*r));
            }
        }
        for(int i=0;i<n;i++){
            basin[i]=.09+.91*(1-Math.exp(-basin[i]*1.65));
            water[i]=basin[i];
        }
        measure();
    }

    static double unit(double x){ return Math.max(0, Math.min(1,x)); }
    int cell(double x,double y){
        return Math.min(w-1,Math.max(0,(int)x))+w*Math.min(h-1,Math.max(0,(int)y));
    }

    void measure(){
        double sum=0;
        for(int i=0;i<n;i++) if(!wall[i]) sum+=water[i];
        mean=sum/n;
    }

    static final int LIFE=900;
    final java.util.List<Pulse> pulses=new java.util.ArrayList<>();
    final class Pulse {
        final int x,y,start;
        final double amount;
        Pulse(int x,int y,int start,double amount){
            this.x=x;this.y=y;this.start=start;this.amount=amount;
        }
        double envelope(int tick){return unit((start+LIFE-tick)/300.0);}
        void apply(double scale){
            int r=c.radius;
            for(int j=Math.max(0,y-r);j<=Math.min(h-1,y+r);j++)
            for(int i=Math.max(0,x-r);i<=Math.min(w-1,x+r);i++){
                int k=j*w+i;
                if(wall[k])continue;
                double weight=1-((x-i)*(x-i)+(y-j)*(y-j))/(double)(r*r);
                if(weight>0)water[k]=unit(water[k]+amount*weight*weight*scale);
            }
        }
    }
    int revision;
    void trigger(int x,int y,double amount,int tick){
        pulses.removeIf(s->Math.hypot(s.x-x,s.y-y)<c.radius*.55);
        if(pulses.size()>=32)pulses.remove(0);
        Pulse s=new Pulse(x,y,tick,amount);
        pulses.add(s);s.apply(1);revision++;
    }
    // Reflecting boundaries. Recharge weakens in dry soil and stops at capacity.
    void step(boolean rain,int tick){
        for(int i=0;i<n;i++){
            if(wall[i]) { next[i]=0; continue; }
            double a=water[i], flux=0;
            if(i%w>0 && !wall[i-1]) flux+=water[i-1]-a;
            if(i%w<w-1 && !wall[i+1]) flux+=water[i+1]-a;
            if(i>=w && !wall[i-w]) flux+=water[i-w]-a;
            if(i<n-w && !wall[i+w]) flux+=water[i+w]-a;
            damage[i]=Math.max(0,damage[i]-c.recovery*a);
            double source=c.recharge*(1-.85*damage[i])*Math.max(0,basin[i]-a)*(.32+1.6*a);
            next[i]=unit(a+c.diffusion*flux+source-c.evaporation*a+(rain?c.rain:0));
        }
        double[] tmp=next; next=water; water=tmp;
        pulses.removeIf(s->tick>=s.start+LIFE);
        for(Pulse s:pulses)s.apply(.021*s.envelope(tick));
    }
}

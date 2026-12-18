// Presets only set the initial landscape and populations. No scripted outcomes.
final class Scenarios {
    static double hill(double x,double y,double rx,double ry){
        return Math.exp(-x*x/(rx*rx)-y*y/(ry*ry));
    }
    static void seed(SimulationEngine e){
        WorldGrid w=e.grid;
        for(int i=0;i<w.n;i++){
            double x=(i%w.w+.5)/w.w-.5, y=(i/w.w+.5)/w.h-.5;
            double v=w.basin[i];
            switch(e.scenario){
                case FIRST_CONTACT: v=.055+.92*hill(x,y,.18,.14); break;
                case EXODUS:
                    v=.035+.92*hill(x-.24,y,.23,.47)+.105*hill(x+.09,y,.23,.37); break;
                case SYMBIOSIS: v=.77+.23*hill(0,y,1,.28); break;
                case EMPIRE: v=.135+.84*hill(x,y,.18,.27); break;
                case ABUNDANCE:
                    v=.38+.61*hill(Math.abs(x)-.27,Math.abs(y)-.24,.17,.18); break;
                case DROUGHT:
                    w.damage[i]=.62; v*=.12; break;
                case COLLISION: v=.08+.91*hill(x,y,.135,.135);break;
                case DELTA: break;
            }
            w.water[i]=w.basin[i]=WorldGrid.unit(v);
        }
        switch(e.scenario){
            case FIRST_CONTACT:
                colony(e,.31,.50,35,0,1);colony(e,.69,.50,35,Math.PI,1);break;
            case EXODUS:
                for(int j=0;j<3;j++)colony(e,.34,.28+j*.22,27,0,1.35);break;
            case SYMBIOSIS:
                colony(e,.26,.54,20,-.14,1);
                colony(e,.26,.46,20, .14,1);break;
            case EMPIRE:
                colony(e,.5,.5,100,0,1.12);
                ring(e,3,.094,15);
                if(e.groups.size()>2)for(Agent agent:e.groups.get(2).members)
                    agent.efficiency=.65+.36*(agent.efficiency-.95);
                break;
            case ABUNDANCE:
                for(int j=0;j<4;j++)colony(e,.23+.54*(j%2),.26+.48*(j/2),17,j*1.57,1.65);break;
            case DROUGHT: ring(e,4,.28,27);break;
            case COLLISION: ring(e,6,.086,27);break;
            case DELTA: ring(e,e.c.initialGroups,.29,e.c.members);break;
        }
    }
    static void ring(SimulationEngine e,int n,double radius,int size){
        for(int i=0;i<n;i++){
            double t=i*2*Math.PI/n;
            colony(e,.5+radius*Math.cos(t),.5+radius*Math.sin(t),size,t+Math.PI,1);
        }
    }
    static void colony(SimulationEngine e,double u,double v,int size,double heading,double energy){
        int n=e.groups.size();
        e.spawn(u*e.grid.w,v*e.grid.h,size);
        if(n==e.groups.size())return;
        Faction f=e.groups.get(n);
        for(Agent a:f.members){
            a.angle=heading+.28*e.rng.nextGaussian();
            a.energy*=energy;
        }
        f.measure();
    }
}

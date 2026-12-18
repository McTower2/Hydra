// The same synthesis graph plays both the whole map and the listening area.
final class SoundLens {
    boolean active;
    double x,y,radius,water,friction,travel;
    int population;
    final double[] movement=new double[20];
    final double[] presence=new double[20];
    final double[] position=new double[20];

    void resize(double amount,ConfigLoader c){
        radius=Math.max(4,Math.min(36,(radius==0?c.listenRadius:radius)-amount*1.5));
    }
    double weight(double px,double py){
        double dx=px-x,dy=py-y;
        return Math.max(0,1-(dx*dx+dy*dy)/(radius*radius));
    }

    void sample(SimulationEngine e,double u,double v,boolean enabled){
        WorldGrid w=e.grid;
        active=enabled && u>=0 && v>=0 && u<1 && v<1;
        if(!active)return;
        x=u*w.w;y=v*w.h;if(radius==0)resize(0,e.c);
        double sum=0,wet=0,moving=0,mass=0,heat=0;
        population=0;
        for(int j=Math.max(0,(int)(y-radius));j<=Math.min(w.h-1,y+radius);j++)
        for(int i=Math.max(0,(int)(x-radius));i<=Math.min(w.w-1,x+radius);i++){
            double k=weight(i+.5,j+.5);
            sum+=k;wet+=k*w.water[i+j*w.w];
        }
        water=wet/Math.max(1,sum);
        for(int i=0;i<e.groups.size();i++){
            Faction f=e.groups.get(i);
            double volume=0,pan=0,localTravel=0;
            for(Agent a:f.members){
                double k=weight(a.x,a.y);
                if(k<=0)continue;
                population++;mass+=k;
                if(a.remaining>0){moving+=k;localTravel+=k;}
                volume+=k;pan+=k*a.x;
            }
            movement[i]=localTravel/Math.max(.001,volume);
            presence[i]=volume/(volume+2);
            position[i]=volume>0?pan/volume/w.w:f.x/w.w;
        }
        travel=moving/Math.max(1,mass);
        for(Signal s:e.impacts)if(s.type.equals("raid"))
            heat+=weight(s.x*w.w,s.y*w.h)*Math.max(0,1-(e.tick-s.tick)/60.0);
        friction=WorldGrid.unit(heat*.42);
    }
}

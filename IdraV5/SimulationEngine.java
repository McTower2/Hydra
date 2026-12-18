import java.util.*;

final class Signal {
    final String type;
    final double x,y,level;
    final int tick;
    Signal(String type,double x,double y,double level,int tick){
        this.type=type; this.x=x; this.y=y; this.level=level; this.tick=tick;
    }
}

final class SimulationEngine {
    final ConfigLoader c;
    WorldGrid grid;
    MacroMetrics metrics;
    Union union;
    Random rng;
    int tick,rainUntil,serial;
    final List<Agent> agents=new ArrayList<>();
    final List<Faction> groups=new ArrayList<>();
    final Map<String,Signal> signals=new LinkedHashMap<>();
    final int[] first,next;
    enum Scenario { FIRST_CONTACT, EXODUS, SYMBIOSIS, EMPIRE, ABUNDANCE, DROUGHT, COLLISION, DELTA }
    Scenario scenario;
    Walls walls;
    final ArrayDeque<Signal> impacts=new ArrayDeque<>();
    final int stride;
    final ArrayDeque<Signal> glows=new ArrayDeque<>();
    void glow(String type,Agent a,Agent b){
        double x=(a.x+b.x)*.5,y=(a.y+b.y)*.5;
        for(Iterator<Signal> it=glows.iterator();it.hasNext();){
            Signal old=it.next();
            if(Math.hypot(old.x-x,old.y-y)<7){
                if(old.type.equals("raid") && type.equals("aid") && tick-old.tick<36)return;
                it.remove();
            }
        }
        if(glows.size()>=48)glows.removeFirst();
        glows.addLast(new Signal(type,x,y,1,tick));
    }

    SimulationEngine(ConfigLoader config){
        c=config; stride=(c.cols+2)/3;
        first=new int[stride*((c.rows+2)/3)];
        next=new int[c.maxAgents]; scenario=Scenario.values()[c.startPreset-1];
        reset();
    }

    void reset(){
        tick=rainUntil=serial=0;
        agents.clear(); groups.clear(); signals.clear();
        impacts.clear(); glows.clear();
        rng=new Random(c.seed);
        grid=new WorldGrid(c,rng);
        walls=new Walls(grid);
        metrics=new MacroMetrics();
        union=new Union(this);
        Scenarios.seed(this);
        grid.measure();
        signals.clear();
        metrics.update(this,0,true);
    }

    void event(String kind,double u,double v,double level){
        if(kind.equals("raid") || kind.equals("add") || kind.equals("drain")){
            if(impacts.size()>=160)impacts.removeFirst();
            impacts.addLast(new Signal(kind,u,v,level,tick));
        }
        signals.put(kind,new Signal(kind,WorldGrid.unit(u),WorldGrid.unit(v),WorldGrid.unit(level),tick));
    }

    void spawn(double x,double y){spawn(x,y,c.members);}
    void spawn(double x,double y,int count){
        if(groups.size()>=c.maxGroups || agents.size()>=c.maxAgents || grid.wall[grid.cell(x,y)])return;
        Faction f=new Faction(serial++,tick+c.splitDelay);
        groups.add(f);
        for(int k=0;k<count && agents.size()<c.maxAgents;k++){
            double px=x+3*rng.nextGaussian(),py=y+3*rng.nextGaussian();
            if(px<0||py<0||px>=grid.w||py>=grid.h||grid.wall[grid.cell(px,py)]){px=x;py=y;}
            Agent a=new Agent(f,px,py,rng);
            agents.add(a); f.members.add(a); 
        }
        f.measure();
        event("spawn",x/grid.w,y/grid.h,.7);
    }

    void rain(){ rainUntil=tick+c.rainTicks; event("rain",.5,.5,.75); }

    void brush(int cx,int cy,double amount){
        if(grid.wall[grid.cell(cx,cy)])return;
        grid.trigger(cx,cy,amount,tick);
        event(amount>0?"add":"drain",(cx+.5)/grid.w,(cy+.5)/grid.h,1);
    }

    void move(Agent a){
        int i=grid.cell(a.x,a.y);
        double speed=c.speed*(1-.79*metrics.monopolyIndex)*(a.remaining>0?1.65:1);
        a.angle=a.planned;
        double x=a.x+speed*Math.cos(a.angle),y=a.y+speed*Math.sin(a.angle);
        if(x<0||y<0||x>=grid.w||y>=grid.h||grid.wall[grid.cell(x,y)]||
           grid.wall[grid.cell(a.x,y)]||grid.wall[grid.cell(x,a.y)]) {
            a.angle+=2.6; a.remaining=0; a.dry=0;
        }
        else { a.x=x; a.y=y; a.remaining=Math.max(0,a.remaining-speed); }
        if(tick%3==0){
            a.head=(a.head+1)%a.tx.length;
            a.tx[a.head]=a.x; a.ty[a.head]=a.y;
        }
        i=grid.cell(a.x,a.y);
        double take=Math.min(grid.water[i],c.harvest*a.efficiency*(.24+grid.water[i])*
            Math.max(0,1-a.energy/5));
        a.group.netFlow+=take-c.upkeep;
        grid.water[i]-=take;
        grid.damage[i]=WorldGrid.unit(grid.damage[i]+take*c.wear);
        a.energy=Math.max(0,a.energy+take-c.upkeep);
    }

    int bucket(Agent a){ return (int)a.x/3+stride*((int)a.y/3); }

    // One encounter per initiator. Cap work even in a crowded oasis.
    int encounter(int index){
        Agent a=agents.get(index);
        int b=bucket(a),budget=32;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
            int k=b+dy*stride+dx;
            if(k<0||k>=first.length||b%stride+dx<0||b%stride+dx>=stride)continue;
            for(int j=first[k];j>=0;j=next[j]){
                if(--budget<0)return 0;
                Agent z=agents.get(j);
                if(j<=index||a.group==z.group || Math.hypot(a.x-z.x,a.y-z.y)>2.35)continue;
                if(grid.wall[grid.cell((a.x+z.x)/2,(a.y+z.y)/2)])continue;
                Agent rich=a.group.wealth>z.group.wealth?a:z, poor=rich==a?z:a;
                if(rich.group.wealth>c.powerRatio*poor.group.wealth){
                    poor.group.patron=rich.group;
                    poor.group.expires=tick+c.bondTicks;
                    return 0;
                }
                if(a.group.patron==z.group || z.group.patron==a.group)return 0;
                // Scarcity creates pressure, but a valuable shared patch is also a prize.
                double supply=(grid.water[grid.cell(a.x,a.y)]+grid.water[grid.cell(z.x,z.y)])*.5;
                double risk=c.raidChance*(.25+metrics.scarcityIndex+c.prizePressure*supply*supply);
                // Shared abundance reduces competition; an isolated oasis is still a prize.
                double pressure=WorldGrid.unit((metrics.scarcityIndex-.23)/.55);
                risk*=.002+.998*pressure*pressure;
                if(rng.nextDouble()<Math.min(1,risk)){
                    Agent winner=rng.nextDouble()*(a.energy+z.energy)<a.energy?a:z;
                    Agent loser=winner==a?z:a;
                    double loot=Math.min(.09,loser.energy*.25);
                    loser.energy-=loot; winner.energy+=loot*(1-c.loss);
                    loser.angle+=Math.PI;
                    if(loot>0){union.raid(a.group,z.group);glow("raid",a,z); event("raid",a.x/grid.w,a.y/grid.h,loot/.09); return 1;}
                } else if(supply>=.30 && a.energy>0 && z.energy>0 &&
                          tick>=a.nextAid && tick>=z.nextAid && Math.abs(a.energy-z.energy)>.11){
                    Agent donor=a.energy>z.energy?a:z, recipient=donor==a?z:a;
                    donor.energy-=.05; recipient.energy+=.05;
                    a.nextAid=z.nextAid=tick+48;
                    union.aid(donor.group,recipient.group);
                    glow("aid",a,z);
                    event("aid",(a.x+z.x)/2/grid.w,(a.y+z.y)/2/grid.h,.85);
                }
                return 0;
            }
        }
        return 0;
    }

    final Flock flock=new Flock();

    // A contact can leave a temporary obligation after the groups separate.
    void settle(){
        for(Faction f:groups){
            Faction p=f.patron;
            if(p==null)continue;
            if(tick>=f.expires || !groups.contains(p) || p.wealth<=f.wealth){
                f.patron=null; continue;
            }
            if(tick%30!=0)continue;
            Agent payer=f.members.get(f.members.size()-1);
            Agent receiver=p.members.get(0);
            double tax=Math.min(.18*payer.energy,30*c.tribute);
            payer.energy-=tax; receiver.energy+=tax;
            f.netFlow-=tax; p.netFlow+=tax;
            if(tax>0)union.payment(f,p);
            if(tax>0)event("tribute",payer.x/grid.w,payer.y/grid.h,.45);
        }
    }

    // One possible birth per group per interval. The parent funds the child.
    void reproduce(){
        if(tick%c.birthInterval!=0)return;
        for(Faction f:groups){
            if(agents.size()>=c.maxAgents)break;
            for(int j=f.members.size()-1;j>=0;j--){
                Agent a=f.members.get(j);
                if(a.energy<c.birthEnergy || grid.water[grid.cell(a.x,a.y)]<.26)continue;
                Agent child=new Agent(f,a.x,a.y,rng);
                child.energy=a.energy*.35; a.energy*=.6;
                child.efficiency=.7*a.efficiency+.3*child.efficiency;
                agents.add(child); f.members.add(child);
                event("birth",a.x/grid.w,a.y/grid.h,.5);
                break;
            }
        }
    }

    void step(){
        grid.step(tick<rainUntil,tick); tick++;
        while(!glows.isEmpty() && tick-glows.getFirst().tick>=105)glows.removeFirst();
        while(!impacts.isEmpty() && tick-impacts.peekFirst().tick>60)impacts.removeFirst();
        Arrays.fill(first,-1);
        for(int j=0;j<agents.size();j++){
            int k=bucket(agents.get(j)); next[j]=first[k]; first[k]=j;
        }
        for(Agent a:agents)flock.plan(this,a);
        Arrays.fill(first,-1); 
        for(int j=0;j<agents.size();j++){
            Agent a=agents.get(j);
            move(a);
            int k=bucket(a); next[j]=first[k]; first[k]=j;
        }
        int raids=0;
        for(int j=0;j<agents.size();j++)raids+=encounter(j);
        agents.removeIf(a->a.energy<=0);
        for(Faction f:groups)f.members.clear();
        for(Agent a:agents){a.group.members.add(a); }
        groups.removeIf(f->f.members.isEmpty());
        for(Faction f:groups)f.measure();
        settle();
        for(Faction f:groups)f.recordBalance(c.balanceSeconds*60);
        reproduce();
        for(Faction f:groups)f.measure();
        for(int i=0;i<groups.size() && groups.size()<c.maxGroups;i++){
            Faction f=groups.get(i);
            if(f.members.size()<9||tick<f.eligible||f.gini<c.splitGini)continue;
            f.eligible=tick+c.splitDelay;
            Faction child=new Faction(serial++,f.eligible);
            groups.add(child);
            List<Agent> low=f.members.subList(0,f.members.size()/3);
            for(Agent a:low){a.group=child; child.members.add(a); a.angle+=Math.PI;}
            low.clear(); child.measure(); f.measure();
            union.split(f,child);
            event("split",child.x/grid.w,child.y/grid.h,1);
        }
        grid.measure();
        union.update();
        metrics.update(this,raids,false);
    }
}

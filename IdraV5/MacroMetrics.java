import java.util.*;

final class Agent {
    Faction group;
    double x,y,angle,energy,efficiency;
    final double[] tx=new double[48],ty=new double[48];
    int head,dry,nextAid;
    double planned,remaining,bearing;
    Agent(Faction f,double x,double y,Random r){
        group=f; this.x=x; this.y=y;
        angle=r.nextDouble()*6.283;
        energy=.45+.65*r.nextDouble();
        efficiency=.45+r.nextDouble();
        Arrays.fill(tx,x); Arrays.fill(ty,y);
    }
}

final class Faction {
    final int id;
    int eligible,expires,lockedUntil;
    double netFlow,rollingNet;
    double[] ledger;
    int ledgerCursor,samples,colorRGB;
    Union.Link link;
    void recordBalance(int size){
        if(ledger==null)ledger=new double[size];
        rollingNet+=netFlow-ledger[ledgerCursor];
        ledger[ledgerCursor]=netFlow;
        ledgerCursor=(ledgerCursor+1)%size;
        samples=Math.min(size,samples+1);
        netFlow=0;
    }
    void clearAccount(){ledger=null;rollingNet=netFlow=0;ledgerCursor=samples=0;}

    Faction patron;
    double wealth,gini,x,y,moving;
    final List<Agent> members=new ArrayList<>();
    Faction(int id,int eligible){ this.id=id; this.eligible=eligible; }

    void measure(){
        members.sort(Comparator.comparingDouble(a->a.energy));
        int n=members.size();
        double rank=0;
        wealth=x=y=moving=0;
        for(int i=0;i<n;i++){
            Agent a=members.get(i);
            x+=a.x; y+=a.y; wealth+=a.energy;
            if(a.remaining>0)moving+=1.0/n;
            rank+=(2*i+1-n)*a.energy;
        }
        x/=Math.max(1,n); y/=Math.max(1,n);
        gini=wealth>0?rank/(n*wealth):0;
    }
}

final class MacroMetrics {
    double migrationShare,soilStress;
    double scarcityIndex,inequalityIndex,frictionRate,monopolyIndex,harmonyIndex;
    String regime="BALANCE", candidate=regime;
    int age;

    void update(SimulationEngine e,int raids,boolean initial){
        ConfigLoader c=e.c;
        double total=0,largest=0;
        inequalityIndex=0;
        for(Faction f:e.groups){
            total+=f.wealth;
            largest=Math.max(largest,f.wealth);
            inequalityIndex=Math.max(inequalityIndex,f.gini);
        }
        monopolyIndex=total>0?largest/total:0;
        int travelling=0;
        for(Agent a:e.agents)if(a.remaining>0)travelling++;
        migrationShare=(double)travelling/Math.max(1,e.agents.size());
        soilStress=0;
        for(double damage:e.grid.damage)soilStress+=damage;
        soilStress/=e.grid.n;
        scarcityIndex=1-e.grid.mean;
        frictionRate+=.025*(WorldGrid.unit(60.0*raids/Math.max(1,e.agents.size()))-frictionRate);
        harmonyIndex=e.agents.isEmpty()?0:e.grid.mean*(1-inequalityIndex)*(1-frictionRate)*(1-monopolyIndex);
        if(initial)return;

        // Schmitt thresholds plus a consecutive-tick dwell time.
        boolean still=regime.equals("STASIS");
        boolean dominant=monopolyIndex>=c.dominance-((still||regime.equals("HEGEMONY"))?c.margin:0);
        String target="BALANCE";
        if(e.groups.size()<2 || (dominant && frictionRate<c.quiet+(still?c.margin:0)))
            target="STASIS";
        else if(inequalityIndex>=c.fracture-(regime.equals("INTERNAL_SPLIT")?c.margin:0))
            target="INTERNAL_SPLIT";
        else if(dominant) target="HEGEMONY";
        else if(frictionRate>=c.friction-(regime.equals("OPEN_CONFLICT")?c.margin:0))
            target="OPEN_CONFLICT";
        if(!candidate.equals(target)){ candidate=target; age=0; }
        if(!target.equals(regime) && ++age>=c.holdTicks){
            regime=target;
            e.event("regime",.5,.5,1);
        }
    }
}

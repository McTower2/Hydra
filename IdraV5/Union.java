import java.util.*;

final class Union {
    final SimulationEngine e;
    final ConfigLoader c;
    int lastChange=-1000;
    String lastLabel="";
    boolean lastWasMerge;
    final TreeMap<Long,Link> links=new TreeMap<>();
    static final int PERIOD=6;
    Union(SimulationEngine engine){e=engine;c=e.c;}
    static final class Link {
        final Faction a,b;
        Faction debtor;
        int aidAB=-100000,aidBA=-100000,raid=-100000,payments,paidAt=-1,subjectSince;
        int progress,blockedUntil,required;
        boolean eligible;
        Link(Faction a,Faction b){this.a=a;this.b=b;}
        double fraction(){return required==0?0:Math.min(1,progress/(double)required);}
        Faction other(Faction f){return f==a?b:a;}
        String name(){return debtor==null?"MERGE":"ANNEX";}
        void clearBond(){
            payments=progress=0; paidAt=-1; debtor=null;
            aidAB=aidBA=-100000;
        }
    }
    Link pair(Faction f,Faction g){
        Faction a=f.id<g.id?f:g,b=a==f?g:f;
        long key=(((long)a.id)<<32)|(b.id&0xffffffffL);
        Link link=links.get(key);
        if(link==null){link=new Link(a,b);links.put(key,link);}
        return link;
    }
    void aid(Faction from,Faction to){
        Link l=pair(from,to);
        if(from==l.a)l.aidAB=e.tick;else l.aidBA=e.tick;
    }
    void raid(Faction x,Faction y){pair(x,y).raid=e.tick;}
    void payment(Faction debtor,Faction patron){
        Link l=pair(debtor,patron);
        if(l.debtor!=debtor){l.clearBond();l.debtor=debtor;l.subjectSince=e.tick;}
        l.payments++;l.paidAt=e.tick;
    }
    void split(Faction f,Faction child){
        forget(f);
        f.clearAccount();
        f.lockedUntil=child.lockedUntil=e.tick+1;
        pair(f,child).blockedUntil=e.tick+60*c.reunionDelay;
    }
    void forget(Faction f){
        links.values().removeIf(l->l.a==f||l.b==f);
        if(f.link!=null)f.link.other(f).link=null;
        f.link=null;
    }
    // Merge the already sorted energy lists virtually. Never mutate either population.
    static double combinedGini(Faction a,Faction b){
        int i=0,j=0,n=a.members.size()+b.members.size();
        double rank=0,total=a.wealth+b.wealth;
        for(int k=0;k<n;k++){
            double x=i<a.members.size()?a.members.get(i).energy:Double.POSITIVE_INFINITY;
            double y=j<b.members.size()?b.members.get(j).energy:Double.POSITIVE_INFINITY;
            if(x<=y)i++;else j++;
            rank+=(2*k+1-n)*Math.min(x,y);
        }
        return total>0?rank/(n*total):1;
    }
    double wet(Faction f){
        double sum=0;
        for(Agent a:f.members)sum+=e.grid.water[e.grid.cell(a.x,a.y)];
        return sum/f.members.size();
    }
    boolean close(Agent a,Agent b){
        double dx=b.x-a.x,dy=b.y-a.y;
        if(dx*dx+dy*dy>c.nearRange*c.nearRange)return false;
        if(e.walls.items.isEmpty())return true;
        int n=(int)Math.ceil(3*Math.max(Math.abs(dx),Math.abs(dy)));
        for(int i=1;i<n;i++)
            if(e.grid.wall[e.grid.cell(a.x+dx*i/n,a.y+dy*i/n)])return false;
        return true;
    }
    double overlap(Faction f,Faction g){
        int count=0;
        for(Agent a:f.members)for(Agent b:g.members)if(close(a,b)){count++;break;}
        return count/(double)f.members.size();
    }
    boolean qualify(Link l){
        Faction a=l.a,b=l.b;
        if(e.tick<l.blockedUntil||e.tick<a.lockedUntil||e.tick<b.lockedUntil||
           a.gini>=c.splitGini||b.gini>=c.splitGini)return false;
        double ma=a.wealth/a.members.size(), mb=b.wealth/b.members.size();
        if(l.debtor!=null){
            Faction d=l.debtor,p=l.other(d);
            return d.patron==p && p.patron==null && p.wealth>c.annexRatio*d.wealth &&
                d.wealth/d.members.size()<p.wealth/p.members.size() &&
                d.samples>=c.balanceSeconds*60 && d.rollingNet < -1e-8 &&
                l.payments>=c.minPayments && e.tick-l.paidAt<=30 &&
                d.moving<c.maxMigration && p.moving<c.maxMigration &&
                overlap(d,p)>=c.annexOverlap;
        }
        return a.patron==null && b.patron==null &&
            e.tick-Math.min(l.aidAB,l.aidBA)<=60*c.aidWindow &&
            e.tick-l.raid>=60*c.peaceSeconds &&
            a.gini<c.mergeGini && b.gini<c.mergeGini &&
            Math.max(a.wealth,b.wealth)<c.mergeRatio*Math.min(a.wealth,b.wealth) &&
            Math.abs(ma-mb)<c.meanGap*Math.max(ma,mb) &&
            wet(a)>c.mergeWater && wet(b)>c.mergeWater &&
            combinedGini(a,b)<Math.min(c.mergedGini,c.splitGini) &&
            overlap(a,b)>c.overlap && overlap(b,a)>c.overlap;
    }
    void update(){
        for(Iterator<Link> it=links.values().iterator();it.hasNext();){
            Link l=it.next();
            if(!e.groups.contains(l.a)||!e.groups.contains(l.b)){
                if(l.a.link==l)l.a.link=null;
                if(l.b.link==l)l.b.link=null;
                it.remove();continue;
            }
            if(l.debtor!=null&&l.debtor.patron!=l.other(l.debtor)){
                l.clearBond();
                if(l.a.link==l)l.a.link=null;
                if(l.b.link==l)l.b.link=null;
            }
        }
        if(e.tick%PERIOD!=0)return;
        for(Faction f:e.groups)f.link=null;
        List<Link> options=new ArrayList<>();
        for(Link l:links.values()){
            l.required=60*(l.debtor==null?c.mergeSeconds:c.annexSeconds);
            l.eligible=qualify(l);
            if(l.eligible||l.progress>0)options.add(l);
        }
        // Stable key order breaks ties. Never let a hidden second union advance.
        options.sort((x,y)->Double.compare(y.fraction(),x.fraction()));
        List<Link> ready=new ArrayList<>();
        for(Link l:options){
            boolean free=l.a.link==null && l.b.link==null;
            if(free&&l.eligible)l.progress+=PERIOD;
            else l.progress=Math.max(0,l.progress-2*PERIOD);
            if(!free||l.progress==0)continue;
            l.a.link=l.b.link=l;
            if(l.progress>=l.required && l.eligible &&
                (l.debtor==null||e.tick-l.subjectSince>=l.required))ready.add(l);
        }
        for(Link l:ready)join(l);
    }
    void join(Link l){
        Faction a=l.a,b=l.b;
        boolean merge=l.debtor==null;
        Faction result=merge?new Faction(e.serial++,0):l.other(l.debtor);
        if(merge)result.colorRGB=blend(baseColor(a),baseColor(b),.5);
        for(Faction old:new Faction[]{a,b}){
            if(old==result)continue;
            for(Agent agent:old.members){
                agent.group=result;
                result.members.add(agent);
            }
            old.members.clear();
            e.groups.remove(old);
        }
        if(merge)e.groups.add(result);
        result.clearAccount();
        result.measure();
        result.lockedUntil=e.tick+c.transitionRest*60;
        result.eligible=Math.max(result.eligible,result.lockedUntil);
        for(Faction f:e.groups)if(f.patron==a||f.patron==b){
            if(f==result || result.wealth<=f.wealth)f.patron=null;
            else f.patron=result;
        }
        forget(a);forget(b);
        lastChange=e.tick;
        lastWasMerge=merge;
        lastLabel=merge?"MERGED  "+(a.id+1)+" + "+(b.id+1)+"  >  "+(result.id+1)
                       :"ANNEXED  "+(l.debtor.id+1)+"  >  "+(result.id+1);
        e.event(merge?"merge":"annex",result.x/e.grid.w,result.y/e.grid.h,1);
    }
    static final int[] palette={0xff865d,0xcaff76,0xc6a0ff,0xffcf70,0x75edff,0xff8ac8};
    static int baseColor(Faction f){
        if(f.colorRGB!=0)return f.colorRGB;
        return f.id<palette.length?palette[f.id]:java.awt.Color.HSBtoRGB((float)(f.id*.618%1),.6f,1)&0xffffff;
    }
    static int blend(int x,int y,double t){
        int rgb=0;
        for(int k=0;k<24;k+=8)rgb|=((int)Math.round((1-t)*((x>>k)&255)+t*((y>>k)&255)))<<k;
        return rgb;
    }
}

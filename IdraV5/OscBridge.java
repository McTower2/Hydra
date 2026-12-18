import oscP5.*;
import netP5.*;
import java.util.*;

final class OscBridge {
    private OscP5 osc;
    private NetAddress target;
    private final ConfigLoader c;
    private int frames;
    private final Set<Integer> playing=new HashSet<>();
    private final Map<String,Integer> sent=new HashMap<>();

    OscBridge(Object owner,ConfigLoader config){
        c=config;
        try {
            target=new NetAddress(c.host,c.port);
            osc=new OscP5(owner,c.listenPort);
        } catch(Exception ex){System.err.println("OSC disabled: "+ex);}
    }
    void close(){if(osc!=null)osc.stop(); osc=null;}
    private void send(String name,double... values){
        if(osc==null)return;
        OscMessage msg=new OscMessage("/stagnazione/"+name);
        for(double value:values)msg.add((float)value);
        // Message first for compatibility with the Processing lab library.
        try {osc.send(msg, target);}
        catch(Exception ex){System.err.println(ex); close();}
    }
    void reset(){frames=0; sent.clear(); playing.clear(); send("reset",1);}
    void publish(SimulationEngine e,boolean paused,SoundLens lens){
        if(++frames<c.sendIntervalFrames)return;
        frames=0;
        MacroMetrics m=e.metrics;
        double water=lens.active?lens.water:1-m.scarcityIndex;
        double friction=lens.active?lens.friction:m.frictionRate;
        double harmony=lens.active?water*(1-friction)*(1-m.monopolyIndex)*(1-m.inequalityIndex):m.harmonyIndex;
        send("state",1-water,m.inequalityIndex,friction,m.monopolyIndex,
             harmony,paused?1:0);
        playing.removeIf(id->{
            for(Faction f:e.groups)if(f.id==id)return false;
            send("retire",id);return true;
        });
        double total=0;
        for(Faction f:e.groups)total+=f.wealth;
        for(int i=0;i<e.groups.size();i++){
            Faction f=e.groups.get(i);
            double pan=lens.active?lens.position[i]:f.x/e.grid.w;
            double gain=lens.active?lens.presence[i]:f.wealth/Math.max(total,.000001);
            playing.add(f.id);
            Union.Link l=f.link;
            int destination=f.id;
            double blend=0;
            if(l!=null && l.fraction()>.5){
                destination=l.debtor==null?e.serial:l.other(l.debtor).id;
                if(l.debtor==null||l.debtor==f)blend=2*l.fraction()-1;
            }
            send("voice",f.id,pan,gain,f.patron==null?f.id:f.patron.id,
                 lens.active?lens.movement[i]:f.moving,destination,blend);
        }
        // Keep only the latest occurrence per kind, with independent rate limits.
        for(Signal s:e.signals.values()){
            if(e.tick-s.tick>Math.max(24,c.sendIntervalFrames*8))continue;
            double gain=1;
            if(lens.active && !s.type.equals("rain") && !s.type.equals("regime")){
                gain=lens.weight(s.x*e.grid.w,s.y*e.grid.h);
                if(gain<=0)continue;
            }
            int last=sent.getOrDefault(s.type,-100);
            if(s.tick>last && (s.tick-last>=12 || s.type.equals("regime"))){
                send(s.type,s.x,s.y,s.level*gain);
                sent.put(s.type,s.tick);
            }
        }
    }
}



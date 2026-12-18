import java.util.*;

enum Action { ADD, DRAIN, BUILD, ERASE, SPAWN, RAIN, PAUSE, RESET, HUD, LISTEN, FIRST_CONTACT, EXODUS, SYMBIOSIS, EMPIRE, ABUNDANCE, DROUGHT, COLLISION, DELTA }

final class InputCommand {
    final Action action;
    final double u,v;
    Walls.StrokePath path;
    InputCommand(Action action,double u,double v){this.action=action; this.u=u; this.v=v;}
}

interface InputSource {
    InputCommand poll();
    void clear();
}

final class DesktopInputAdapter implements InputSource {
    final ConfigLoader c;
    Action tool=Action.ADD;
    double u,v;
    boolean down,held;
    Action pending;
    final ArrayDeque<InputCommand> gestures=new ArrayDeque<>();
    boolean dragging;
    Walls.StrokePath path;
    boolean inside(){return u>=0&&v>=0&&u<1&&v<1;}
    void press(){
        if(!inside())return;
        if(tool==Action.BUILD){
            dragging=true; path=new Walls.StrokePath(); drag();
        }else if(tool==Action.ERASE||tool==Action.ADD||tool==Action.DRAIN)
            gestures.add(new InputCommand(tool,u,v));
    }
    void drag(){
        if(dragging)path.add(WorldGrid.unit(u)*c.cols,WorldGrid.unit(v)*c.rows);
    }
    void release(){
        if(dragging && tool==Action.BUILD){
            drag();
            InputCommand line=new InputCommand(tool,0,0);
            line.path=path; gestures.add(line);
        }
        dragging=false;path=null;
    }
    DesktopInputAdapter(ConfigLoader c){this.c=c;}

    void key(char key,boolean pressed){
        if(!pressed){held=false;return;}
        if(key==65535)return;
        if(held)return;
        held=true;
        dragging=false;
        if(key>='1' && key<='8'){pending=Action.values()[Action.FIRST_CONTACT.ordinal()+key-'1'];return;}
        if(Character.toLowerCase(key)=='l'){pending=Action.LISTEN;return;}
        int i=c.keys.indexOf(Character.toLowerCase(key));
        if(i<0)return;
        if(i<5)tool=Action.values()[i];
        else pending=Action.values()[i];
    }

    public InputCommand poll(){
        Action a=pending; pending=null;
        if(a==null && !gestures.isEmpty())return gestures.removeFirst();
        if(a==null && down && tool==Action.SPAWN)a=tool;
        return a==null?null:new InputCommand(a,u,v);
    }

    public void clear(){tool=Action.ADD; down=held=dragging=false; gestures.clear(); pending=null;}
}

final class InputSystem {
    final List<InputSource> sources=new ArrayList<>();
    final int[] ready=new int[Action.values().length];
    boolean paused,hud=true,listen=true;
    int frame;
    double speed=1;
    boolean vectors;
    void changeSpeed(int direction){speed=Math.max(1,Math.min(4,speed+.25*direction));}

    boolean poll(SimulationEngine e){
        frame++;
        for(InputSource source:sources){
            if(source==null)continue;
            InputCommand cmd=source.poll();
            if(cmd==null||cmd.action==null)continue;
            Action a=cmd.action;
            int k=a.ordinal();
            if(frame<ready[k] && a==Action.SPAWN)continue;
            double u=cmd.u,v=cmd.v;
            if(paused && k<=5 && a!=Action.BUILD && a!=Action.ERASE)continue;
            if(k<5 && !(u>=0&&v>=0&&u<1&&v<1))continue;
            ConfigLoader c=e.c;
            double x=u*c.cols,y=v*c.rows;
            ready[k]=frame+(a==Action.SPAWN?c.spawnCooldown:c.cooldown);
            switch(a){
                case ADD: case DRAIN: e.brush((int)x,(int)y,a==Action.ADD?c.brush:-c.brush); break;
                case BUILD:
                    e.walls.build(cmd.path,e.agents);
                    break;
                case ERASE: e.walls.erase(x,y); break;
                case LISTEN: listen=!listen; break;
                case SPAWN: e.spawn(x,y); break;
                case RAIN: e.rain(); break;
                case PAUSE: paused=!paused; break;
                case HUD: hud=!hud; break;
                case FIRST_CONTACT: case EXODUS: case SYMBIOSIS: case EMPIRE:
                case DELTA: case ABUNDANCE: case COLLISION: case DROUGHT:
                    e.scenario=SimulationEngine.Scenario.values()[k-Action.FIRST_CONTACT.ordinal()];
                    // Fall through: reinitialize the selected scenario.
                case RESET:
                    for(InputSource s:sources)if(s!=null)s.clear();
                    Arrays.fill(ready,0); paused=false; hud=true; listen=true; frame=0;speed=1;vectors=false;
                    e.reset(); return true;
            }
        }
        return false;
    }
}


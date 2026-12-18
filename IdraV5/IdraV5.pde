import oscP5.*;
import netP5.*;

ConfigLoader cfg;
SimulationEngine engine;
DesktopInputAdapter desktop;
InputSystem controls;
Renderer view;
SoundLens lens=new SoundLens();
OscBridge bridge;
long previous;
double remainder;

public void settings(){
  cfg = new ConfigLoader(sketchPath("../config/simulation_config.json"));
  size(cfg.width, cfg.height, JAVA2D);
  smooth();
}

public void setup(){
  surface.setTitle("STAGNAZIONE // IDRA 05");
  frameRate(60);
  engine = new SimulationEngine(cfg);
  controls = new InputSystem();
  desktop = new DesktopInputAdapter(cfg);
  controls.sources.add(desktop);
  view = new Renderer(this, cfg);
  bridge = new OscBridge(this, cfg);
  previous = System.nanoTime();
}

public void draw(){
  long now = System.nanoTime();
  double dt = Math.max(0, Math.min(4, (now-previous)*60.0d/1000000000.0d));
  previous = now;
  updatePointer();
  desktop.down = focused && mousePressed && mouseButton == LEFT;
  if (!focused) { desktop.held=false; desktop.dragging=false; }
  if (controls.poll(engine)){
    updatePointer();
    lens.radius=0;
    bridge.reset();
    remainder=dt=0;
  }
  if (!controls.paused) remainder+=dt*controls.speed;
  while (remainder>=1){ engine.step(); remainder-=1; }
  lens.sample(engine,desktop.u,desktop.v,controls.listen && focused);
  view.render(engine,desktop,controls,lens);
  bridge.publish(engine,controls.paused,lens);
}

public void updatePointer(){
  desktop.u = mouseX / (double)(controls.hud ? view.mapWidth : width);
  desktop.v = mouseY / (double)height;
}

public void mousePressed(){
  if(desktop!=null && mouseButton==LEFT && (!controls.paused || desktop.tool==Action.BUILD || desktop.tool==Action.ERASE)){ updatePointer(); desktop.press(); }
}
public void mouseReleased(){
  if(desktop!=null && mouseButton==LEFT){ updatePointer(); desktop.release(); }
}
public void mouseDragged(){
  if(desktop!=null){updatePointer();desktop.drag();}
}
public void mouseWheel(processing.event.MouseEvent evt){
  if(cfg!=null)lens.resize(evt.getCount(),cfg);
}
public void keyPressed(){
  if(desktop==null || key==CODED)return;
  if(key=='+' || key=='='){controls.changeSpeed(1);return;}
  if(key=='-'){controls.changeSpeed(-1);return;}
  if(key=='v'||key=='V'){controls.vectors=!controls.vectors;return;}
  desktop.key(key,true);
}
public void keyReleased(){ if (desktop != null) desktop.key(key,false); }
public void exit(){
  if (bridge != null) bridge.close();
  super.exit();
}

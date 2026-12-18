(
// IDRA 05 | Mixer. Edit defaults in dB. Set false and reload Start.scd to hide the console.
var showMixingConsoleGUI = true;
var levels = (
    master: -6, ambientChords: -1, arpeggio: -10, factionVoices: -2,
    resourceDrone: -21, conflict: -15, raid: -24, tribute: -13,
    migration: -11, split: -10, birth: -5, cooperation: -11,
    spawn: -10, addWater: -9, drainWater: -11, rain: -18
);
var strips = [\master, \ambientChords, \arpeggio, \factionVoices, \resourceDrone,
    \conflict, \raid, \tribute, \migration, \split, \birth, \cooperation, \spawn,
    \addWater, \drainWater, \rain];
var layers = (idraWater: \ambientChords, idraCurrent: \arpeggio,
    idraDrone: \resourceDrone, idraFriction: \conflict);
var path = thisProcess.nowExecutingPath.dirname +/+ "Voices.scd";
var group, bus, mix, master, faders, watchdog, window, startGUI;
var capture, samples=Array.fill(1024,0.0), scopeBuffer, scopeNode, scope, peaks, readout, warning, holdUntil=0, high=0;
var formatDb = { |x| if(x<0.00001, {"-inf"}, {x.ampdb.round(0.1).asString}) };
var nodes = IdentityDictionary.new, clans = Dictionary.new, seen = Dictionary.new;
var last = -100.0, lastEvent = IdentityDictionary.new, running = true;
var root = "/stagnazione/", local = NetAddr("127.0.0.1", nil);
var slot = { |key| faders.index + strips.indexOf(key) };
var pitchFor = { |id| 110 * [1,1.5,2,1.25,2.5,3,5/3,0.5].wrapAt(id.asInteger) };
var releaseClan = { |id|
    var voice=clans.removeAt(id);
    if(voice.notNil){voice.set(\gate,0)};
    seen.removeAt(id);
};
// Strip, minimum gap, Hz, attack, decay, interval, reply level, delay, bend, stereo travel.
var score = (
    raid:      [\raid,        0.60, 110, 0.10, 0.51, 1,    0,   0,    0.91, 0],
    tribute:   [\tribute,     0.85, 165, 0.22, 1.15, 1,    0,   0,    1,    0],
    migration: [\migration,   0.94, 220, 0.47, 1.55, 1.5,  0.3, 0.2,  1.12, 0.42],
    split:     [\split,       0.60, 330, 0.16, 1.9,  1.04, 0.7, 0.13, 1,    0.23],
    birth:     [\birth,       0.27, 660, 0.06, 2.45, 2,    0.3, 0.07, 1,    0],
    aid:       [\cooperation, 1.10, 220, 0.65, 2.10, 1.5,  0,   0,    1,    0],
    merge:     [\cooperation, 0.40, 165, 0.70, 2.75, 1.5,  0.7, 0.18, 1,    0],
    annex:     [\tribute,     0.40, 110, 0.55, 2.05, 2,    0.3, 0.18, 0.75, 0],
    spawn:     [\spawn,       0.60, 220, 0.15, 1.34, 2,    0.4, 0.16, 1,    0],
    add:       [\addWater,    0.24, 440, 0.07, 1.09, 1,    0,   0,    1.25, 0],
    drain:     [\drainWater,  0.24, 165, 0.10, 0.95, 1,    0,   0,    0.67, 0],
    rain:      [\rain,        1.00, 550, 0.38, 2.41, 1.2,  0.4, 0.24, 1,    0.22]
);
var keyFor = { |kind| ("idra_" ++ kind).asSymbol };
var stop;
~idraStop.value;
~idraMix = levels;
~printMix = {
    "var levels = (".postln;
    strips.do { |key,i|
        ("    " ++ key ++ ": " ++ levels[key].round(0.1) ++ if(i < (strips.size-1), {","}, {""})).postln;
    };
    ");".postln;
};
~setVolume = { |key,db|
    var i = strips.indexOf(key);
    if(i.notNil) {
        levels[key] = db.clip(-60,6);
        if(faders.notNil) { faders.setAt(i, if(levels[key] <= -60, {0}, {levels[key].dbamp})) };
    };
};
~mute = { |key| ~setVolume.value(key,-60) };
startGUI = {
    if(running) {
        window = Window("IDRA 05  /  MIXER     dB",Rect(70,80,900,565));
        StaticText(window,Rect(476,14,400,24)).string_("MASTER  /  L + R     POST LIMITER");
        scope = UserView(window,Rect(476,48,404,302));
        scope.background = Color.fromHexString("#08191E");
        scope.drawFunc_({ |view|
            var w=view.bounds.width, h=view.bounds.height;
            2.do { |ch|
                var mid=h*(0.25+(0.5*ch)), scale=h*0.215;
                var tint=[Color.fromHexString("#74EDD8"),Color.fromHexString("#CCE983")][ch];
                Pen.width=1;
                [-0.86,0,0.86].do { |v|
                    Pen.color=if(v==0,{Color.gray(0.35)},{Color(0.45,0.29,0.19)});
                    Pen.line(0@(mid+(v*scale)),w@(mid+(v*scale)));Pen.stroke;
                };
                Pen.color=tint;
                Pen.stringAtPoint(["L","R"][ch],6@(mid-scale));
                512.do { |i|
                    var point=(i*w/511)@(mid-(samples[(i*2)+ch]*scale));
                    if(i==0){Pen.moveTo(point)}{Pen.lineTo(point)};
                };
                Pen.stroke;
            };
        });
        scopeNode = Synth.after(master,\idraScope,[\in,mix.index,\bufnum,scopeBuffer.bufnum]);
        capture=OSCFunc({ |msg|
            if(running and: {window.notNil} and: {msg[1]==scopeNode.nodeID}){
                scopeBuffer.getn(0,1024,{ |values|
                    {if(running and: {window.notNil}){samples=values;scope.refresh}}.defer;
                });
            };
        },'/idra/capture',s.addr);
        readout = StaticText(window,Rect(476,364,404,64)).string_("Waiting for audio");
        warning = StaticText(window,Rect(476,432,404,34));
        StaticText(window,Rect(476,470,404,32)).string_("Ceiling -1.31 dBFS   /   Lower master if limiting persists.");
        Button(window,Rect(476,516,404,32)).states_([["Reset peak hold"]]).action_({high=0});
        peaks = OSCFunc({ |msg|
            if(msg[1]==master.nodeID){
                {
                    if(window.notNil and: {running}){
                        var limiting;
                        high=high.max(msg[4]).max(msg[5]);
                        if(msg[3]>=0.86){holdUntil=Main.elapsedTime+0.65};
                        limiting=Main.elapsedTime<holdUntil;
                        readout.string_("PRE   " ++ formatDb.(msg[3]) ++ " dBFS     HOLD   " ++ formatDb.(high)
                            ++ " dBFS\nOUT   L " ++ formatDb.(msg[4]) ++ "     R " ++ formatDb.(msg[5]) ++ " dBFS");
                        warning.string_(if(limiting, {"LIMITER  /  input above ceiling"}, {"HEADROOM  /  below ceiling"}));
                        warning.stringColor_(if(limiting,{Color.red},{Color(0.1,0.55,0.42)}));
                    };
                }.defer;
            };
        },'/idra/peaks',s.addr);
        master.set(\monitor,1);
        strips.do { |key,i|
            var y = 12+(i*31);
            var label = StaticText(window,Rect(355,y,102,24));
            var slider = Slider(window,Rect(151,y,193,23));
            StaticText(window,Rect(14,y,135,24)).string_(key.asString);
            slider.action_({ |item|
                var db = item.value.linlin(0,1,-60,6).round(0.1);
                ~setVolume.value(key,db);
                label.string_(if(db <= -60, {"MUTE"}, {db.asString ++ " dB"}));
            });
            slider.valueAction_(levels[key].linlin(-60,6,0,1));
        };
        Button(window,Rect(14,516,443,32)).states_([["Print settings to Post window"]])
            .action_({ ~printMix.value });
        window.onClose_({
            window=nil; peaks.free; capture.free;
            if(running){master.set(\monitor,0);scopeNode.free;scopeBuffer.free;scopeBuffer=nil};
        });
        window.front;
    };
};
stop = {
    running = false;
    if(watchdog.notNil) {watchdog.stop};
    if(window.notNil) {{if(window.notNil){window.close}}.defer};
    if(group.notNil){
        score.keys.do { |k| OSCdef(keyFor.value(k)).free };
        [\idraState,\idraVoice,\idraReset,\idraRetire].do { |k| OSCdef(k).free };
        group.free; if(scopeBuffer.notNil){scopeBuffer.free}; bus.free; mix.free; faders.free;
    };
    ~idraReplace=nil; ~idraStop=nil;
};
~idraStop=stop;
s.waitForBoot {
    path.load.do { |def| def.add };
    if(showMixingConsoleGUI and: {running}){scopeBuffer=Buffer.alloc(s,512,2)};
    s.sync;
    if(running) {
        bus=Bus.control(s,6); mix=Bus.audio(s,2);
        faders=Bus.control(s,strips.size);
        strips.do { |key| ~setVolume.value(key,levels[key]) };
        bus.setn([1,0,0,0,0,1]);
        group=Group.tail(s);
        master=Synth.tail(group,\idraMaster,[\in,mix.index,\ctl,bus.index,\fader,slot.(\master)]);
        ~idraReplace = { |name|
            var previous=nodes[name];
            if(previous.notNil){previous.free};
            nodes[name]=Synth.before(master,name,[\out,mix.index,\ctl,bus.index,\fader,slot.(layers[name])]);
        };
        layers.keys.do { |name| ~idraReplace.value(name) };
        OSCdef(\idraState,{ |msg|
            if((msg.size==7) and: { msg.copyRange(1,6).every { |v| v.isNumber } }){
                bus.setn(msg.copyRange(1,6).clip(0,1));
                last=Main.elapsedTime;
            };
        },root ++ "state",local);
        OSCdef(\idraVoice,{ |msg|
            if(([6,8].includes(msg.size)) and: { msg.copyRange(1,msg.size-1).every { |v| v.isNumber } }){
                var id=msg[1].asInteger;
                var note=pitchFor.(msg[4]);
                var target=if(msg.size==8,{pitchFor.(msg[6])},{note});
                var blend=if(msg.size==8,{msg[7].clip(0,1)},{0});
                if(clans[id].isNil and: { clans.size<20 }){
                    clans[id]=Synth.before(master,\idraClan,[\out,mix.index,\ctl,bus.index,
                        \freq,note,\fader,slot.(\factionVoices)]);
                };
                if(clans[id].notNil){
                    seen[id]=Main.elapsedTime;
                    clans[id].set(\freq,note,\pan,msg[2].clip(0,1)*2-1,
                        \share,msg[3].clip(0,1),\travel,msg[5].clip(0,1),
                        \destination,target,\blend,blend);
                };
            };
        },root ++ "voice",local);
        OSCdef(\idraRetire,{ |msg|
            if((msg.size==2) and: {msg[1].isNumber}){releaseClan.(msg[1].asInteger)};
        },root ++ "retire",local);
        OSCdef(\idraReset,{
            clans.keys.do(releaseClan); lastEvent.clear; last = -100.0; master.set(\alive,0)
        },root ++ "reset",local);
        score.keysValuesDo { |kind,row|
            OSCdef(keyFor.(kind),{ |msg|
                var now=Main.elapsedTime;
                if((msg.size==4) and: { msg.copyRange(1,3).every { |v| v.isNumber } } and: {
                    (now - (lastEvent[kind] ?? { -100.0 })) >= row[1] }){
                    lastEvent[kind]=now;
                    if(kind==\aid){
                        Synth.before(master,\idraAid,[\out,mix.index,\fader,slot.(row[0]),
                            \freq,row[2],\attack,row[3],\tail,row[4],\pan,msg[1].clip(0,1)*2-1,
                            \level,msg[3].clip(0,1)]);
                    }{
                        Synth.before(master,\idraGesture,[\out,mix.index,\fader,slot.(row[0]),
                            \freq,row[2],\attack,row[3],\tail,row[4],\interval,row[5],\second,row[6],
                            \delay,row[7],\bend,row[8],\sweep,row[9],\pan,msg[1].clip(0,1)*2-1,
                            \level,msg[3].clip(0,1)]);
                    };
                };
            },root ++ kind.asString,local);
        };
        watchdog=Routine({
            loop {
                seen.keys.do { |id| if((Main.elapsedTime-seen[id])>3){releaseClan.(id)} };
                master.set(\alive,((Main.elapsedTime-last)<4).asInteger);
                0.25.wait;
            };
        }).play(SystemClock);
        if(showMixingConsoleGUI){startGUI.defer};
        ("IDRA ready on UDP " ++ NetAddr.langPort).postln;
    };
};
)

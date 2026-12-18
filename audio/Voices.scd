(
var trim = { |bus| Lag.kr(In.kr(bus, 1), 0.06) };
[
    // The terrain controls only the colour of a low, continuous bed.
    SynthDef(\idraDrone, { |out=0, ctl=0, fader=0|
        var wet = 1 - Lag.kr(In.kr(ctl), 3);
        var bed = SinOsc.ar([55,55.15]) + (SinOsc.ar([110,110.12]) * (0.12 + (0.5 * wet)));
        Out.ar(out, bed * 0.052 * trim.(fader));
    }),
    SynthDef(\idraWater, { |out=0, ctl=0, fader=0|
        var tension = Lag.kr(In.kr(ctl+2), 1.1);
        var breath = SinOsc.kr([0.06,0.07,0.08,0.09,0.1,0.11]).range(0.65,1);
        var chord = SinOsc.ar([110,165,220,275,330,366.667], 0,
            [0.072,0.06,0.039,0.045,0.032,0.023] * breath);
        Out.ar(out, Splay.ar(chord) * (1-(0.64*tension)) * trim.(fader));
    }),
    SynthDef(\idraCurrent, { |out=0, ctl=0, fader=0|
        var state = Lag.kr(In.kr(ctl,6),0.7);
        // A 13-note line over 9 unequal spaces. Long gaps leave room for the clans.
        var gaps = Dseq([0.72,1.14,0.87,2.95,1.23,0.79,3.8,0.93,1.62],inf);
        var pulse = TDuty.kr(gaps,0,1);
        var ratio = Demand.kr(pulse,0,Dseq([1,1.5,2,1.25,5/3,1.5,1,2.5,2,1.5,1.25,2,5/3],inf));
        var env = Decay2.kr(pulse,0.14,1.35);
        var bell = SinOsc.ar(165*ratio) + (0.075*SinOsc.ar(330*ratio));
        var clarity = (1-state[2]) * (1-(0.7*state[3])) * SinOsc.kr(0.046).range(0.25,1);
        Out.ar(out, Pan2.ar(bell * env * clarity * 0.049, SinOsc.kr(0.075,0,0.55)) * trim.(fader));
    }),
    // Both pitches grow together with no second attack.
    SynthDef(\idraAid, { |out=0, fader=0, pan=0, level=1, attack=0.65, tail=2.1, freq=220|
        var env = EnvGen.kr(Env([0,1,0],[attack,tail],\sine),doneAction:2);
        var chord = SinOsc.ar(freq) + (0.42*SinOsc.ar(freq*1.5)) + (0.18*SinOsc.ar(freq*1.003));
        Out.ar(out,Pan2.ar(chord * env * level * 0.085,pan) * trim.(fader));
    }),
    // Continuous beating instead of triggered noise.
    SynthDef(\idraFriction, { |out=0, ctl=0, fader=0|
        var heat = LagUD.kr(In.kr(ctl+2).clip(0,1),0.38,1.7).sqrt;
        var drift = 0.28 + (heat*6.2);
        var grain = SinOsc.ar(165) + SinOsc.ar(165+drift);
        var tension = grain + (SinOsc.ar(220-drift)*0.45);
        Out.ar(out, Pan2.ar(tension * heat * 0.091, SinOsc.kr(0.14,0,0.29)) * trim.(fader));
    }),
    SynthDef(\idraClan, { |out=0, ctl=0, fader=0, freq=110, pan=0, share=0, travel=0, gate=1, destination=110, blend=0|
        var heat = Lag.kr(In.kr(ctl+2),0.6);
        var motion = Lag.kr(travel,0.4);
        var pitch = Lag.kr(freq,0.95) * (1+(SinOsc.kr(2.4)*heat*0.012));
        var env = EnvGen.kr(Env.asr(0.32,1,0.75),gate,doneAction:2);
        var body = SinOsc.ar(pitch) + (SinOsc.ar(pitch*1.5)*(0.16+(motion*0.52)));
        var together = Lag.kr(blend,0.32);
        var wave = (body*(1-together)) + (SinOsc.ar(Lag.kr(destination,0.32))*together);
        var pos = (Lag.kr(pan,0.42)+(SinOsc.kr(0.19)*motion*0.23)).clip(-1,1);
        Out.ar(out, Pan2.ar(wave, pos, Lag.kr(share,0.22).sqrt * 0.092 * env) * trim.(fader));
    }),
    // An individually shaped gesture with a delayed second voice.
    SynthDef(\idraGesture, { |out=0, fader=0, pan=0, freq=220, level=1, attack=0.12,
        tail=1, interval=1.5, second=0, delay=0, bend=1, sweep=0|
        var duration = attack+tail+delay;
        var env = EnvGen.kr(Env.perc(attack,tail,1,-3));
        var env2 = EnvGen.kr(Env([0,0,1,0],[delay,attack,tail],-3),doneAction:2);
        var pitch = freq*XLine.kr(1,bend,duration);
        var first = SinOsc.ar(pitch)*env;
        var reply = SinOsc.ar(pitch*interval)*env2*second;
        var pos = (pan + Line.kr(sweep.neg,sweep,duration)).clip(-1,1);
        Out.ar(out, Pan2.ar((first+reply)*level*0.105,pos) * trim.(fader));
    }),
    SynthDef(\idraScope, { |in=0, bufnum=0|
        // Capture one short stereo window every 50 ms, then leave it stable for OSC.
        var trig = Impulse.kr(20);
        RecordBuf.ar(In.ar(in,2),bufnum,loop:0,trigger:trig);
        SendReply.kr(TDelay.kr(trig,0.025),'/idra/capture',[1]);
    }),
    SynthDef(\idraMaster, { |in=0, ctl=0, alive=0, fader=0, monitor=0|
        var open = Lag.kr(alive*(1-In.kr(ctl+5)),0.55);
        var mix = LeakDC.ar(In.ar(in,2))*trim.(fader)*open*8;
        var limited = Limiter.ar(mix,0.86,0.01);
        var clock = Impulse.kr(20)*monitor;
        var before = Peak.kr(mix,clock);
        var after = Peak.kr(limited,clock);
        SendReply.kr(clock,'/idra/peaks',[before[0].max(before[1]),after[0],after[1]]);
        ReplaceOut.ar(in,limited);
        Out.ar(0,limited);
    })
]
)

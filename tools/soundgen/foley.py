"""Living Cities original effects. Python 3 + ffmpeg, no third-party sound library or samples.

Run from the project root: python tools/soundgen/foley.py [effect ...]
The optional names select families, e.g. vending_drop glass_slide. The two
original effects are still generated independently by generate_sounds.sh.
"""
from array import array
from math import cos, exp, pi, sin, sqrt, tanh, tau
from pathlib import Path
from random import Random
import subprocess
import sys

RATE = 44100
OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/livingcities/sounds"
# Short, differently damped resonances of the surfaces being struck.
MODES = {
    "key": ((810, .6, .007), (1730, .35, .011), (3190, .16, .006)),
    "spring": ((483, .44, .043), (1192, .33, .03), (2184, .26, .022), (3317, .17, .013)),
    "wood": ((215, .72, .024), (388, .49, .017), (694, .33, .01), (1210, .22, .008)),
    "box": ((111, .74, .045), (214, .51, .036), (387, .28, .024), (645, .18, .016)),
    "metal": ((272, .41, .062), (694, .35, .041), (1140, .36, .088), (1656, .19, .035), (2640, .12, .023)),
    "glass": ((1236, .23, .097), (2092, .32, .064), (3601, .12, .039), (4623, .04, .023)),
    "rubber": ((97, .91, .029), (159, .56, .023), (292, .29, .017)),
    "bead": ((888, .54, .012), (1460, .34, .018), (2282, .19, .011)),
}


class Track:
    def __init__(self, name, take):
        self.r = Random(name + str(take))
        self.mix = [0.] * (RATE * 3)
        self.last = 0

    def add(self, t, samples):
        i = round(t * RATE)
        for value in samples:
            self.mix[i] += value
            i += 1
        self.last = max(i, self.last)

    def tone(self, t, hz, duration, level, end=None, decay=0., attack=.003, release=.008):
        """Linear chirp, optionally with exponential ring-down."""
        start = tau * hz / RATE
        slope = pi * ((end if end is not None else hz) - hz) / (duration * RATE * RATE)
        n = round(duration * RATE)
        a, b = max(1, attack * RATE), max(1, release * RATE)
        k = exp(-1 / (RATE * decay)) if decay else 1.
        def wave():
            gain = level
            for i in range(n):
                yield gain * min(i/a, (n-i)/b, 1.) * sin(i * (start + i*slope))
                gain *= k
        self.add(t, wave())

    def texture(self, t, duration, low, high, level, attack=.018, release=.025, decay=0., flutter=0.):
        """Difference of low-pass filters with randomized friction and optional rotor pulses."""
        n = round(duration * RATE)
        a, b = max(1, attack*RATE), max(1, release*RATE)
        l, h = 1-exp(-tau*low/RATE), 1-exp(-tau*high/RATE)
        gain = level * sqrt(3000/(high-low))
        k = exp(-1/(RATE*decay)) if decay else 1.
        rand = self.r.random
        def wave():
            lo = hi = 0.
            env = gain
            pulse = tau*flutter/RATE
            for i in range(n):
                if i % 229 == 0:
                    grain = .68 + .52*rand()
                x = 2*rand()-1
                hi += h*(x-hi)
                lo += l*(x-lo)
                yield (hi-lo)*env*grain*min(i/a, (n-i)/b, 1.)*(1+.33*sin(i*pulse))
                env *= k
        self.add(t, wave())

    def tap(self, t, material, volume=1., pitch=1.):
        pitch *= self.r.uniform(.958, 1.046)
        for hz, gain, decay in MODES[material]:
            d = decay*self.r.uniform(.88, 1.08)
            self.tone(t, hz*pitch, d*5, volume*gain*.73, decay=d, attack=.00045, release=.003)
        # Many quieter, rapidly damped modes break up the pure whistle of an ideal resonator.
        center = {"glass":2350, "metal":940, "box":361, "rubber":187, "wood":485}.get(material, 1440)
        for _ in range(10):
            partial = self.r.uniform(.47, 2.75)
            d = self.r.uniform(.009, .032) / sqrt(partial)
            self.tone(t, center * partial, 4*d, volume*self.r.uniform(.036,.131),
                      decay=d, attack=.0008, release=.003)
        soft = material in ("rubber", "box", "wood")
        self.texture(t, .048, 210, 1700 if soft else 7400, volume*1.52,
                     attack=.00032, release=.004, decay=.007 if soft else .004)

    def motor(self, t, d, f, end, volume, teeth=4):
        for k, gain in ((1, .35), (2, .13), (teeth, .074), (teeth*2, .028)):
            self.tone(t, f*k, d, volume*gain, end*k, attack=.031, release=.048)
        self.texture(t, d, 175, 1550, volume*.77, .035, .043, flutter=35.)

    def rail(self, t, d, volume, heavy=False):
        self.texture(t, d, 150 if heavy else 615, 1780 if heavy else 4800, volume*.26, .05, .06, flutter=17)
        self.texture(t, d, 95, 550, volume*.32, .05, .06, flutter=27)
        # Small rollers over two rails with a slightly staggered start.
        for j in range(2):
            start = t + j*.018
            f = 248 if heavy else 457
            self.tone(start, f*.82, d*.54, .052*volume, f, attack=.065, release=.042)
            self.tone(start + d*.44, f, d*.51, .052*volume, f*.64, attack=.042, release=.046)
        for i in range(10):
            self.tap(t + d*(.08 + i*.088) + self.r.uniform(0, .012), "wood" if heavy else "key",
                     volume*self.r.uniform(.034, .094), self.r.uniform(.59, .93))

    def paper(self, t, d, volume):
        self.texture(t, d, 1640, 8000, .6*volume, .03, .038)
        for _ in range(round(95*d)):
            low = self.r.uniform(1300, 3800)
            self.texture(t+self.r.uniform(0, d-.015), .026, low, low+2600, volume*self.r.uniform(.17, .67),
                         attack=.0005, release=.007, decay=.004)

    def beep(self, t, hz, d=.068, volume=.3):
        self.tone(t, hz, d, volume, attack=.005, release=.015)
        self.tone(t, 2*hz, d, volume*.09, release=.013)

    def splash(self, t, d, volume, cup=False):
        self.texture(t, d, 320, 3650, volume*.64, .055, .074, flutter=10)
        for i in range(round(91*d)):
            v = self.r.random()
            f = self.r.uniform(360, 1650)*(1+.48*v)
            self.tone(t+v*d, f, .027, volume*self.r.uniform(.057, .23), f*1.37, decay=.008, attack=.001)
        for i in range(5):
            f = (470 if cup else 245) + 60*i + self.r.uniform(-45, 50)
            self.tone(t + i*d*.185, f, d*.21, .08*volume, f*1.37, attack=.02, release=.04)

    def encode(self, path):
        # Very short early reflections. No long ambience, so repeated actions stay legible.
        mix = self.mix
        for offset, level in ((.0097, .115), (.0231, .075), (.0417, .042)):
            delay = round(offset*RATE)
            for i in range(self.last):
                mix[i+delay] += mix[i]*level
        end = self.last+round(.05*RATE)
        while end>0 and abs(mix[end-1])<.00023:
            end -= 1
        mix = mix[:end+round(.02*RATE)]
        # Set gain by the most active 70 ms. Cap transients before Vorbis encoding.
        w = int(.07*RATE)
        energy = max(sum(x*x for x in mix[i:i+w])/w for i in range(0,len(mix),w//4))
        gain = min(.123/sqrt(energy), 1.48/max(map(abs,mix)))
        audio = array("f", [.0]*220 + [.72*tanh(x*gain/.72) for x in mix])
        if sys.byteorder != "little":
            audio.byteswap()
        subprocess.run(["ffmpeg","-v","error","-nostdin","-y","-f","f32le","-ar",str(RATE),"-ac","1",
                        "-i","pipe:0","-af","highpass=f=58,lowpass=f=11700","-c:a","libvorbis","-q:a","5",
                        "-fflags","+bitexact",str(path)], input=audio.tobytes(), check=True)


def compose(name, take):
    s = Track(name, take)
    tap, hiss, tone, beep = s.tap, s.texture, s.tone, s.beep
    r = s.r.uniform
    if name in ("rail_hang", "rail_take"):
        hang = name == "rail_hang"
        t = r(.122,.171) if hang else .019
        hiss(.004, .285, 250, 2830, .54, .03, .061, flutter=19)
        hiss(.11 if hang else .17, .228, 870, 5250, .22, .029, .107, flutter=26)
        tap(t, "metal", .115, 1.24)
        tap(t+.014, "wood", .27, 1.29)
        tap(t+.052, "key", .12, 1.13)
        if hang:
            tap(t+.106, "wood", .125, 1.55)
        else:
            hiss(t+.02,.08,1340,4210,.16,.005,.025)
    elif name == "stitch":
        t=.04
        tap(.006,"key",.3,.82)
        s.motor(.025,.25,92,176,.25,5)
        s.motor(.235,.31,176,81,.24,5)
        for delay in (.104,.081,.073,.069,.077,.102):
            tap(t,"key",.24,1.3)
            tap(t+.027,"metal",.065,1.82)
            hiss(t+.008,.048,369,3890,.16,.006,.02)
            t+=delay*r(.94,1.04)
        tap(t,"rubber",.36,1.24)
    elif name in ("bag_unfold","bag_crease"):
        unfolding = name == "bag_unfold"
        s.paper(.006,.21 if unfolding else .13,.59)
        for i in range(9 if unfolding else 6):
            start=.025+i*.029+r(0,.021)
            hiss(start,r(.026,.061),r(760,1920),r(6800,11000),r(.083,.175),.002,.021)
        if unfolding:
            tone(.163,187,.078,.098,94,attack=.005,release=.06)
            hiss(.162,.16,280,1420,.19,.015,.11)
            s.paper(.224,.165,.43)
        else:
            s.paper(.162,.101,.5)
            tap(.235,"rubber",.15,1.85)
    elif name in ("sash_slide","sash_latch"):
        opening = name == "sash_slide"
        t = r(.326,.41)
        tap(.006, "key", .28 if opening else .1, 1.05)
        s.rail(.035,t,.34)
        hiss(.045,t,2100,6150,.052,.09,.08,flutter=45.)
        tap(t+.036,"rubber",.41,.84)
        tap(t+.046,"glass",.087,1.24)
        if not opening:
            tap(t+.086,"metal",.23,1.7)
            tap(t+.129,"key",.37,.82)
    elif name in ("line_hang","line_fold"):
        hanging = name == "line_hang"
        for start in (.012,.189,.418):
            hiss(start,.242,218,3021,.222,.052,.074,flutter=29.)
            hiss(start+.015,.156,1711,7519,.116,.018,.064)
            if hanging:
                tap(start+.101,"wood",.24,2.1)
                tap(start+.11,"key",.122,1.62)
            else:
                tap(start+.093,"rubber",.12,1.44)
    elif name in ("shade_out","shade_in"):
        extend = name == "shade_out"
        t = .639 if extend else .456
        hiss(.009,t,130,2133,.21,.076,.094,flutter=18.)
        tone(.012,138 if extend else 101,t,.07,94 if extend else 169,attack=.1,release=.116)
        for k in range(7):
            phase=k/7
            t0=.024+t*(phase**(.81 if extend else 1.17))
            tap(t0,"bead",.076,1.31 if extend else 1.62)
        tap(t+.019,"metal",.137,.714)
        tap(t+.035,"rubber",.36,1.3)
    elif name == "drain_drip":
        for i in range(6):
            start=.016+.148*i+r(0,.075)
            f=r(671,1195)
            tone(start,f,.049,r(.075,.195),f*1.76,attack=.004,release=.038)
            hiss(start,.067,860,6700,.088,.006,.051)
            tap(start,"metal",.024,.52)
        hiss(.018,.83,367,3269,.049,.18,.219,flutter=41.)
    elif name == "entry_key":
        tap(.006,"key",.33,1.08)
        for f in (697,1336): tone(.024,f,.087,.105,attack=.004,release=.021)
        tap(.103,"key",.117,1.4)
    elif name == "entry_chime":
        for t in (0.,.61):
            for i,f in enumerate((659,988,784)):
                start=t+.012+.119*i
                tone(start,f,.154,.28,attack=.013,release=.051)
                tone(start,f*2.013,.129,.054,attack=.008,release=.033)
                hiss(start,.087,675,3740,.041,.016,.045)
        tap(.014,"bead",.071,1.4)
    elif name == "entry_reply":
        tap(.004,"key",.16,.83)
        for t,p in ((.043,523.25),(.158,783.99)):
            tone(t,p,.167,.25,attack=.008,release=.058)
            tone(t,p*2,.115,.056,attack=.008,release=.038)
        hiss(.013,.338,305,2490,.084,.014,.078)
    elif name == "parcel_open":
        tap(.004,"metal",.23,1.63)
        tap(.044,"key",.34,.83)
        hiss(.05,.268,338,1840,.17,.027,.063,flutter=21.)
        tone(.051,383,.213,.042,263,attack=.035,release=.044)
        tap(.319,"rubber",.18,.86)
    elif name == "parcel_shut":
        hiss(.006,.176,171,1260,.12,.038,.029)
        tap(.164,"box",.47,.84)
        tap(.173,"metal",.24,.63)
        tap(.211,"key",.27,.83)
    elif name == "grate_step":
        tap(.003,"rubber",.38,.8)
        for t in (.012,.037,.057): tap(t,"metal",r(.052,.13),r(.51,.84))
        hiss(.022,.147,201,2450,.24,.009,.061)
    elif name == "swing_creak":
        # Load on the bush rises and falls as the chains reverse.
        length = r(.27,.44)
        pitch = r(466,615)
        for t, ratio, level in [(0,1,.17),(.011,2.035,.059),(.022,3.2,.022)]:
            f=pitch*ratio
            tone(.018+t,f,length*.59,level,f*.78,attack=.059,release=.05)
            tone(.019+t+length*.48,f*.78,length*.62,level*.61,f*.96,attack=.034,release=.093)
        hiss(.025,length,550,4560,.093,.083,.086,flutter=62.)
        tap(.023,"bead",.056,.74)
    elif name == "swing_lock":
        for i in range(5):
            tap(.01+i*.04+r(0,.015),"metal",.15 if i<2 else .072,r(1.43,2.45))
        tap(.059,"rubber",.36,.91)
        hiss(.011,.223,660,3290,.19,.015,.11)
    elif name == "round_roll":
        hiss(.006,1.22,123,859,.34,.217,.34,flutter=12.)
        tone(.012,126,1.14,.085,180,attack=.352,release=.37)
        for i in range(7):
            tap(.06+i*.139,"bead",.034,.63)
    elif name == "slide_glide":
        hiss(.015,.515,357,4510,.31,.087,.164,flutter=37.)
        hiss(.05,.462,2012,8650,.19,.13,.245,flutter=54.)
        tap(.421,"rubber",.23,.93)
    elif name == "mat_step":
        tap(.013,"rubber",.39,.9)
        hiss(.005,.126,162,952,.33,.007,.084)
        hiss(.028,.102,1130,5698,.14,.006,.054)
    elif name == "step_pump":
        for i in (0,.329):
            hiss(.013+i,.285,315,3443,.26,.061,.14,flutter=21.)
            tone(.014+i,282,.25,.13,153,attack=.057,release=.076)
            tap(.246+i,"rubber",.25,1.1)
            tap(.268+i,"metal",.057,1.29)
    elif name == "grip_bar":
        for t in (.005,.163):
            tap(t,"rubber",.31,1.7)
            hiss(t,.201,730,5570,.25,.029,.126,flutter=25.)
            tone(t+.028,617,.113,.087,449,attack=.037,release=.052)
        tap(.377,"metal",.09,.72)
    elif name in ("fountain_start","fountain_stop","fountain_ripple"):
        start, stop = name == "fountain_start", name == "fountain_stop"
        if start or stop:
            tap(.008,"metal",.12,.93)
            tap(.043,"rubber",.16,.85)
            tone(.018,154 if start else 212,.31,.095,212 if start else 108,attack=.047,release=.129)
        # Independently scattered bubbling transients over two bands of falling water.
        span = .93 if start else .69 if stop else 1.94
        for lo,hi,level in [(360,2240,.12),(2370,6150,.055)]:
            hiss(.069 if start else .006,span,lo,hi,level,.194 if start else .041 if stop else .33,
                 .32 if stop else .285,flutter=r(7,15))
        for i in range(round(56*span)):
            at = r(0,span)
            pitch = r(470,2080)
            gain = (.13+.87*at/span) if start else 1-at/span if stop else .67
            gain *= min(1., (span-at)*6, at*11)
            tone(.049+at,pitch,.083,r(.022,.11)*gain,pitch*r(1.19,1.8),decay=r(.009,.027),attack=.002)
            hiss(.046+at,.058,1820,8330,.086*gain,.003,.043)
        if stop:
            for t,h in [(.483,751),(.69,1078),(.821,690)]:
                tone(t,h,.096,.071,h*1.41,attack=.002,decay=.021)
    elif name in ("leaf_brush","root_ball"):
        if name == "root_ball":
            tap(.017,"rubber",.42,.8)
            hiss(.008,.22,86,530,.41,.019,.163)
        for i in range(13):
            at = r(.013,.32)
            hiss(at,r(.047,.149),r(1130,3880),r(5700,12100),r(.037,.135),.009,.034,flutter=r(29,63))
        hiss(.034,.362,440,3010,.11,.08,.173,flutter=13.)
    elif name in ("stone_tap","stone_shift","stone_set"):
        t=.19 if name=="stone_shift" else .01
        if name=="stone_shift":
            hiss(.004,.327,183,2471,.25,.034,.18,flutter=32.)
        if name!="stone_tap":
            tap(t,"rubber",.37,.68)
            hiss(t,.139,73,472,.29,.003,.096)
        for hz in (281,539,1264,2268):
            tone(t,hz*r(.94,1.04),.13,.14,attack=.001,decay=.021)
        hiss(t,.088,709,7110,.29,.002,.075)
        for i in range(6):
            hiss(t+r(0,.138),.054,2207,9320,.082,.002,.039)
    elif name == "planter_set":
        tap(.006, "box", .36, .86)
        tap(.019, "glass", .16, .43)
        tone(.023, 427, .237, .21, decay=.055, attack=.003)
        for t in (.003, .079, .137):
            hiss(t, .111, 1216, 4820, .089, .022, .064, flutter=39.)
    elif name == "model_light":
        tap(.006, "rubber", .28, 1.4)
        tap(.039, "spring", .12, 1.14)
        tone(.049, 523.25, .156, .17, attack=.017, decay=.082)
        tone(.089, 783.99, .188, .12, attack=.013, decay=.105)
    elif name == "key_hook":
        for i in range(5):
            at = .005+i*.054+r(0,.015)
            tap(at, "metal", .12 if i<3 else .07, r(1.37,2.1))
            for hz in (1799,2722,3754):
                tone(at, hz*r(.95,1.05), .183, .078, attack=.001, decay=.047)
        tap(.326,"wood",.15,1.23)
    elif name == "plan_flip":
        tap(.005,"spring",.13,1.04)
        hiss(.028,.22,720,5400,.29,.066,.059,flutter=23.)
        hiss(.157,.261,420,3100,.44,.036,.092,flutter=16.)
        hiss(.351,.153,244,1970,.27,.005,.112)
        tap(.407,"box",.26,.94)
    elif name == "brochure":
        tap(.008,"rubber",.15,.85)
        s.motor(.045,.274,227,451,.22,6)
        for t in (.056,.193,.315):
            hiss(t,.106,1103,7130,.27,.009,.038,flutter=72.)
        tap(.411,"spring",.17,1.3)
        hiss(.44,.181,1270,6930,.19,.018,.099)
    elif name in ("portfolio_slide","portfolio_stop"):
        opening = name == "portfolio_slide"
        tap(.012,"wood",.28 if opening else .1,.9)
        hiss(.026,.315,140,1750,.43,.037,.083,flutter=28.)
        tone(.053,178 if opening else 250,.197,.09,231 if opening else 153,attack=.05,release=.049)
        hiss(.178,.174,790,3780,.13,.025,.048)
        tap(.319,"wood",.17 if opening else .44,.62)
        if not opening:tap(.333,"rubber",.35,.67)
    elif name == "vacancy_start":
        tap(.006, "rubber", .21)
        beep(.04, 659, .088, .27)
        beep(.127, 988, .115, .24)
        s.motor(.207, .244, 420, 237, .17)
        hiss(.22, .29, 2000, 7700, .13, .06, .09, flutter=31.)
        tap(.47, "spring", .14, 1.33)
    elif name == "map_select":
        tap(.003, "glass", .09, .76)
        tone(.012, 523, .146, .33, attack=.011, decay=.062)
        tone(.061, 784, .199, .25, attack=.012, decay=.072)
    elif name == "stamp_press":
        tap(.005,"spring",.23,.81)
        hiss(.015,.097,610,4340,.18,.015,.025)
        tap(.092,"rubber",.76,.7)
        tap(.097,"wood",.48,.78)
        tone(.099,158,.13,.31,82,decay=.036)
        tap(.26,"spring",.24,1.22)
        hiss(.28,.128,1850,7400,.16,.026,.057)
    elif name in ("archive_slide","archive_catch"):
        opening = name == "archive_slide"
        tap(.009,"metal",.21 if opening else .09,.89)
        hiss(.024,.323,196,1770,.38,.045,.086,flutter=32.)
        tone(.037,220 if opening else 319,.243,.12,309 if opening else 167,attack=.042,release=.063)
        tap(.341,"box",.23 if opening else .52,.7)
        if not opening:tap(.367,"spring",.26,.84)
    elif name in ("file_lift","file_return"):
        for i in range(4):
            hiss(.008+.051*i,r(.09,.18),1920,8200,.137,.025,.048)
        if name == "file_return":tap(.238,"box",.25,1.41)
        else:tap(.016,"rubber",.16,.83)
    elif name == "press_stroke":
        tap(.006, "spring", .26, .71)
        s.motor(.045, .41, 98, 182, .36)
        hiss(.055, .38, 310, 2980, .33, .064, .052)
        tap(.427, "metal", .65, .41)
        tap(.436, "rubber", .65, .72)
        tone(.429, 118, .33, .38, 54, attack=.005, decay=.094)
        hiss(.68, .39, 1010, 4780, .31, .038, .13)
        s.motor(.70, .44, 178, 78, .24)
        tap(1.126, "metal", .22, .58)
    elif name == "mill_cut":
        hz = r(235, 260)
        s.motor(.002, .247, 94, hz, .38, 6)
        s.motor(.198, .67, hz, hz*.94, .42, 6)
        hiss(.238, .538, 670, 3650, .28, .04, .117, flutter=54.)
        for t in (.262, .39, .517, .64):
            tone(t, hz*4.8, .119, .062, hz*5.2, attack=.022, release=.033)
        s.motor(.82, .417, hz*.94, 66, .32, 6)
        tap(1.16, "metal", .17, .71)
    elif name == "weld_arc":
        tap(.006, "key", .25)
        tone(.07, 101, .855, .095, attack=.025, release=.045)
        hiss(.079, .85, 832, 7000, .18, .035, .073, flutter=32.)
        t = .078
        while t < .92:
            hiss(t, r(.01,.033), 1240, 8870, r(.28,.65), .0004, .005, decay=.0048)
            tone(t, r(334,702), .043, .11, 130, decay=.007, attack=.0004)
            t += r(.006,.034)
        tap(.996,"key",.13,.77)
    elif name == "belt_drive":
        s.motor(.017,1.049,71,107,.26,7)
        s.rail(.042,.969,.6,True)
        for i in range(10):
            tap(.048+i*.103,"rubber",.21,.84)
            tap(.057+i*.103,"metal",.055,.43)
        tap(1.09,"metal",.16,.5)
    elif name in ("breaker_on","breaker_off"):
        closing=name=="breaker_on"
        tap(.002, "key", .52, .59)
        tap(.044 if closing else .081, "spring", .49, .85 if closing else .64)
        tap(.058 if closing else .10, "metal", .41, .47)
        tone(.074, 89 if closing else 150, .28, .18, 147 if closing else 69, decay=.127)
    elif name in ("valve_open","valve_close"):
        opening=name=="valve_open"
        tap(.011,"metal",.3,.52)
        for i in range(3):
            t=.04+i*.147
            tone(t,328+56*i,.145,.084,497+32*i,attack=.026,release=.03)
            hiss(t,.137,376,1973,.29,.023,.034,flutter=28.)
        hiss(.29 if opening else .01,.548,542,3927,.33,.15 if opening else .036,.246 if opening else .11)
        tone(.237 if opening else .046, 143 if opening else 208, .468, .115, 208 if opening else 118, attack=.04)
        tap(.564,"metal",.29,.43)
    elif name == "jack_raise":
        # Two short piston strokes with a pawl click at each return.
        for t in (.002, .353):
            tap(t, "metal", .29, .64)
            hiss(t+.02, .22, 380, 4200, .34, .017, .065)
            tone(t+.025, 217, .21, .12, 424, attack=.032, release=.061)
            tap(t+.204, "spring", .45, .87)
        tap(.661, "rubber", .48, .81)
    elif name == "jack_lower":
        tap(.003, "spring", .38)
        hiss(.041,.407,430,6110,.43,.018,.144)
        tone(.049,416,.36,.15,132,attack=.03,release=.08)
        tap(.402, "box", .54, .69)
        tap(.417, "metal", .32, .55)
    elif name == "roller_run":
        s.motor(.002,.83,83,166,.31,12)
        s.rail(.042,.762,.74,True)
        s.paper(.214,.39,.39)
        for i in range(8):
            tap(.06+i*.089, "metal", r(.08,.15), .42+i*.038)
        tap(.84, "box", .58, .77)
        beep(.938, 1114, .078, .132)
    elif name == "roller_stop":
        tap(.001,"key",.37)
        for t in (.023,.143):
            tone(t,338,.079,.186,269,attack=.006)
            tone(t,676,.079,.073,538,attack=.006)
    elif name == "dock_call":
        tap(.001,"spring",.31)
        beep(.028,752,.104,.18)
        beep(.171,1003,.152,.19)
    elif name == "bin_unlatch":
        tap(.003,"key",.39,.81)
        tap(.06,"spring",.48,.77)
        s.paper(.094,.268,.48)
        tap(.30,"box",.53,.61)
    elif name == "bin_latch":
        s.paper(.002,.194,.36)
        tap(.148,"box",.67,.59)
        tap(.186,"metal",.23,.73)
        tap(.229,"spring",.4,.94)
    elif name == "desk_chime":
        tap(.006, "spring", .19, 1.48)
        pitch = r(1270, 1300)
        for f, vol, decay in ((1, .41, .47), (1.004, .24, .38), (2.65, .19, .145), (4.72, .07, .08)):
            tone(.018, pitch*f, 1.72, vol, decay=decay, attack=.001, release=.23)
        tap(.145, "key", .11)
    elif name == "encode_card":
        tap(.002, "key", .39, .87)
        s.motor(.045, .338, 172, 279, .28, 7)
        s.rail(.071, .262, .42)
        tap(.34, "spring", .37)
        beep(.392, 781, .06, .23)
        beep(.467, 1043, .11, .16)
    elif name == "lock_accept":
        beep(.002, 1185, .062, .23)
        beep(.081, 1580, .074, .2)
        tap(.144, "spring", .36, 1.13)
    elif name == "lock_deny":
        for t in (.003, .13):
            tone(t, 338, .09, .31, 295, attack=.004)
            tone(t, 676, .09, .16, 590)
    elif name == "guest_call":
        for t,hz in ((.002, 659), (.278, 494)):
            tone(t,hz,.92,.35,decay=.34,attack=.011,release=.18)
            tone(t,2.01*hz,.69,.15,decay=.18,attack=.008)
    elif name in ("door_glide", "door_seal"):
        closing = name == "door_seal"
        tap(.01, "spring", .23, .79)
        s.motor(.03, .4, 115 if closing else 92, 82 if closing else 141, .23, 3)
        s.rail(.05, .34, .3)
        hiss(.025, .48, 375, 4180, .63, .09, .16)
        tap(.452, "rubber", .65, .72)
        if closing:
            tap(.493, "metal", .29, .67)
    elif name in ("case_unzip", "case_zip"):
        closing = name == "case_zip"
        t = r(.013, .018)
        hiss(.01, t*25, 1150, 11800, .7, .04, .065)
        for i in range(24):
            k = 23-i if closing else i
            tap(.026+t*i, "key", .09+k*.003, .52+.034*k)
        tap(.026+t*24, "metal", .18, 1.91)
        tap(.07+t*24, "rubber", .34)
    elif name == "pump_test":
        tap(.006, "spring", .41)
        beep(.04, 915, .064, .22)
        s.motor(.12, 1.36, 112, 149, .29, 3)
        for k in range(18):
            tap(.15 + k*.071, "key", .11 + .045*(k%3 == 0), r(.81, 1.2))
        tap(1.47, "metal", .29, .72)
        beep(1.52, 1240, .084, .18)
    elif name == "compressor_run":
        tap(.003, "metal", .28, .71)
        s.motor(.024, .17, 58, 112, .4, 4)
        s.motor(.175, 1.18, 108, 101, .53, 5)
        for k in range(19):
            tap(.105 + k*.065, "rubber", r(.23, .36), 1.41)
        hiss(.22, 1.23, 2830, 12500, .48, .156, .11, flutter=.13)
        s.motor(1.34, .27, 105, 47, .32)
        tap(1.47, "spring", .33, .71)
        hiss(1.51, .36, 1650, 11000, 1.07, .006, .16, .112)
    elif name == "tire_vent":
        tap(.004, "key", .31, .75)
        hiss(.02, r(.81, 1.04), 4150, 16000, 1.35, .01, .19, .29)
        tone(.025, r(2750, 3030), .51, .062, 1610, .14)
        tap(.72, "rubber", .28, .83)
    elif name == "tire_set":
        tap(.002, "rubber", .74, r(.75, .88))
        tap(.109, "rubber", .23, 1.09)
        hiss(.026, .18, 252, 2050, .58, .003, .088, .063)
    elif name in ("tool_slide", "tool_lock"):
        opening = name == "tool_slide"
        s.rail(.035, .26, .52)
        tap(.005 if opening else .31, "spring", .31)
        tap(.313, "metal", .26 if opening else .54, .58)
        for k in range(6):
            tap((.05 if opening else .28)+r(.001,.12), "metal", r(.055,.105), r(1.6,3.8))
    elif name == "bench_flex":
        # Load on the slats, stick-slip in the joint, then a short settling knock.
        tap(.006, "wood", .55, .66)
        hiss(.009, .18, 83, 960, .58, .009, .098)
        for t, d, f in ((.034, .135, r(187,221)), (.178, .069, r(156,174))):
            tone(t, f, d, .072, f*.69, attack=.018, release=.039)
            hiss(t, d, 270, 1620, .34, .018, .035, flutter=62)
            for i in range(int(d*96)):
                tap(t+i*.0104, "wood", r(.012,.036), .9-i*.031)
        tap(.23, "wood", .21, .78)
    elif name.startswith(("post_", "cast_")):
        hollow = name.startswith("post_")
        lift = name.endswith(("free","lift"))
        small = name.endswith("tap")
        # Thin drawn tube versus massive casting. Damp the ringing on the ground.
        start = .003 if small or lift else .089
        f = r(1.09,1.18) if hollow else r(.59,.68)
        if not small:
            hiss(.007, .156, 140, 2780, .54, .017, .052, flutter=31)
            tap(.013 if not lift else .094, "key", .38, f)
        tap(start,"metal", .53 if hollow else .37, f)
        tap(start+.003,"box", .39 if hollow else .84, f*.82)
        if hollow:
            tone(start,404*f,.32,.115,decay=.077)
            tone(start,913*f,.185,.049,decay=.052)
        if not small:
            tap(start+.047, "rubber", .65, .94)
            tap(start+.078, "metal", .145, .86*f)
    elif name == "atm_key":
        tap(.002, "key", .52, .9)
        tap(.009, "rubber", .43, 1.41)
        tap(.053, "key", .23, 1.09)
        hiss(.003,.052,540,4350,.16,.001,.024)
    elif name == "atm_read":
        tap(.002,"key",.45)
        hiss(.009,.17,430,4400,.46,.014,.042)
        s.motor(.029,.22,167,241,.32)
        tap(.213,"rubber",.41)
        tap(.231,"key",.26)
        beep(.284,1410,.054,.15)
    elif name in ("atm_prompt","atm_done","atm_error"):
        hz = {"atm_prompt":1092,"atm_done":1370,"atm_error":764}[name]
        tap(.002,"key",.24,.81)
        beep(.021,hz,.058,.17)
        if name != "atm_done":
            beep(.129,hz if name=="atm_prompt" else hz*.81,.086,.14)
    elif name in ("atm_cash","atm_deposit"):
        incoming = name=="atm_deposit"
        tap(.007,"key",.36)
        s.motor(.048,.64,124,224,.44)
        s.motor(.66,.18,220,85,.34)
        for i in range(9 if incoming else 6):
            t=.11+i*(.057 if incoming else .081)+r(-.004,.004)
            tap(t,"rubber",r(.14,.31),1.83)
            hiss(t,.053,650,5350,.42,.004,.03)
            tap(t+.021,"key",.057,1.06)
        s.paper(.024 if incoming else .587,.225,.51)
        tap(.762,"box",.35,1.24)
        tap(.796,"key",.31)
        beep(.85,1370,.052,.11)
    elif name == "bill_feed":
        # Separate impacts, paper edge and motor ramp down.
        t = r(.05, .061)
        s.motor(.002, 10*t+.11, 185, 294, .36, 5)
        for k in range(10):
            s.paper(.06+k*t, .065, r(.32, .53))
            tap(.05+k*t, "rubber", .28, 1.2)
        s.motor(10*t+.055, .185, 274, 84, .33)
        tap(10*t+.205, "key", .4)
    elif name == "teller_bell":
        tap(.002, "spring", .27, 1.26)
        base = r(1120, 1150)
        for ratio, gain, life in ((1, .37, .31), (1.009, .18, .41), (2.43, .14, .21), (3.92, .05, .12)):
            tone(.012, base*ratio, 1.37, gain, decay=life, attack=.001, release=.21)
    elif name in ("safe_open", "safe_shut"):
        opening = name == "safe_open"
        t = .018 if opening else .33
        for k in range(3):
            tap(t+.057*k, "metal", .29+.04*k, .63)
        s.rail(.16 if opening else .005, .32, .47, True)
        t = .503 if opening else .262
        tap(t, "rubber", .76, .74)
        tone(t, 141, .25, .27, 78, decay=.071)
        tap(t+.022, "metal", .41, .5)
    elif name == "station_call":
        # Damped, pitched metal gong with two alternating strikers and a trailing resonance.
        for j,t in enumerate((.012,.26,.56,.81)):
            f=(711 if j%2==0 else 882)*r(.992,1.008)
            tap(t,"spring",.29)
            for partial,amp in ((1,.24),(1.51,.114),(2.09,.058),(3.7,.029)):
                tone(t+.004,f*partial,.62,amp,decay=.175,attack=.002,release=.08)
    elif name == "station_reset":
        tap(.006,"key",.66); tap(.066,"spring",.55); beep(.093,843,.081,.11); beep(.185,544,.088,.096)
    elif name == "station_poll":
        tap(.002,"key",.4)
        hiss(.019,.183,370,2920,.14,flutter=36)
        for t,h in ((.043,742),(.126,1113)):beep(t,h*r(.99,1.01),.059,.13)
    elif name == "hydrant_test":
        for t in (.006,.057,.127):
            tap(t,"metal",r(.14,.32),r(.64,.8))
        hiss(.01,.17,213,1470,.32,.015,.07,flutter=30)
        hiss(.135,.61,64,654,.85,.042,.164,flutter=10)
        hiss(.178,.46,1160,7310,.39,.066,.123)
        tap(.656,"box",.62,.79)
        tap(.661,"metal",.41,.63)
        tap(.714,"metal",.11,.94)
    elif name == "hose_dry":
        tap(.005,"metal",.52,.79); tap(.083,"spring",.56); tap(.12,"rubber",.55)
        hiss(.023,.16,220,1230,.27,release=.055)
    elif name == "powder_burst":
        tap(.005,"key",.7); tap(.046,"spring",.38)
        d=r(.57,.74)
        hiss(.055,d,1320,9740,1.0,.008,.18,flutter=27)
        hiss(.06,d*.82,310,1670,.62,.007,.13,flutter=45)
        tone(.051,275,.159,.09,123,decay=.055)
        tap(d+.053,"key",.33)
    elif name == "hose_stream":
        tap(.004,"metal",.46,.75)
        d=r(.81,.98)
        hiss(.045,d,150,1550,.81,.079,.13,flutter=11)
        hiss(.041,d,1200,7900,.47,.093,.13,flutter=31)
        for i in range(18):
            t=.11+r(.01,d-.14)
            hiss(t,.056,920,r(2650,7150),.24,.002,.025)
            f=r(470,916)
            tone(t,f,.044,.042,f*1.52,attack=.004)
        tap(d+.025,"rubber",.33)
    elif name == "air_valve":
        tap(.003,"metal",.32,1.29); tap(.045,"rubber",.32)
        hiss(.057,.48,970,7450,.69,.038,.084,flutter=17)
        tone(.057,1240,.33,.047,846,decay=.125)
        hiss(.61,.51,230,1100,.47,.058,.17,flutter=6)
        tap(.577,"spring",.19)
    elif name in ("bay_drawer","bay_stop"):
        opening=name=="bay_drawer"
        d=.295 if opening else .231
        tap(.003,"metal" if opening else "rubber",.32,.81)
        s.rail(.035,d,.34,True)
        for j in range(3):tap(.05+j*d/3,"bead",.125,.85)
        tap(d+.048,"rubber" if opening else "metal",.69,.75)
        tap(d+.079,"spring",.34,.66)
    elif name in ("dispatch_in", "dispatch_out"):
        incoming = name == "dispatch_in"
        tap(.006, "key", .58)
        d = r(.47,.56) if incoming else .16
        hiss(.025,d,470,3320,.42,attack=.005,release=.009,flutter=32)
        hiss(.05,.061,1115,3650,.9,attack=.001)
        if incoming:
            for i,hz in enumerate((937,1310)):
                beep(.105+.094*i,hz,.072,.155)
            for i in range(3):
                hiss(.31+.044*i,.047,340,1500,.37,flutter=67)
        else:
            beep(.05,690,.09,.16)
        tap(.03+d, "key", .36, .86)
    elif name in ("camera_pan","camera_stop"):
        opening = name == "camera_pan"
        d=r(.27,.34) if opening else r(.15,.19)
        tap(.002, "key", .33)
        s.motor(.016,d,360 if opening else 560,610 if opening else 245,.48,5)
        tap(.011+d, "rubber", .65,1.3)
        tap(.031+d, "key", .48)
    elif name in ("terminal_boot","terminal_sleep"):
        tap(.003,"key",.66)
        start = name == "terminal_boot"
        s.motor(.03,.46,78 if start else 115,115 if start else 63,.17)
        for i,hz in enumerate((392,587,784) if start else (587,392)):
            t=.055+i*.079
            tone(t,hz,.29,.135,decay=.097,attack=.009,release=.06)
            tone(t,hz*2.004,.18,.04,decay=.05,attack=.006)
    elif name in ("armory_unlock","armory_latch"):
        unlock = name == "armory_unlock"
        t=.022 if unlock else .29
        tap(t,"spring",.41,.63)
        tap(t+.036,"metal",.65,.66)
        tap(t+.11,"metal",.59,1.33)
        s.rail(.169 if unlock else .01,.23,.55,True)
        tap(.41 if unlock else .24,"box",.96,.73)
    elif name in ("evidence_open","evidence_seal"):
        up = name == "evidence_open"
        t=.028 if up else .26
        tap(t,"box",.84,1.3)
        s.paper(.02,.31,.52)
        hiss(.06,.206,177,1500,.61,flutter=52)
        tap(t+.045,"rubber",.74)
    elif name == "cuff_chain":
        for i in range(7):
            t=.004+.041*i+r(0,.026)
            tap(t,"metal",r(.18,.5),r(1.63,2.7))
            tap(t+.008,"spring",r(.1,.37),1.69)
    elif name in ("report_stamp","report_return"):
        s.paper(.01,.21,.54)
        if name == "report_stamp":
            tap(.145,"key",.45)
            tap(.16,"rubber",1.3)
            tap(.164,"wood",.67,.88)
            tap(.249,"spring",.19)
        else:
            s.paper(.175,.28,.8)
            tap(.37,"wood",.38,1.23)
            hiss(.24,.27,371,2350,.36,flutter=14)
    elif name == "school_ring":
        # A vibrating clapper excites several damped modes of the same steel dome.
        tap(.006, "key", .25)
        motor_hz = r(12.8,14.4)
        for k in range(18):
            t=.048+k/motor_hz+r(-.004,.004)
            v=r(.73,1)
            tap(t, "metal", .065*v, 1.35)
            for hz,gain,decay in ((657,.094,.105),(662,.063,.133),(1319,.053,.16),
                                  (1758,.062,.141),(2471,.036,.13),(3548,.016,.076)):
                tone(t, hz, .83 if k==17 else .43, gain*v, decay=decay, attack=.0013, release=.061)
        tap(t+.059, "spring", .22)
        hiss(.036,t,230,1060,.039,flutter=motor_hz)
    elif name in ("chalk_write","pencil_check"):
        chalk = name == "chalk_write"
        for t,d in ([(0,.106),(.146,.107),(.304,.065),(.437,.19)] if chalk else [(0,.082),(.103,.158)]):
            f=r(1450,2070)
            tap(t,"wood" if chalk else "key", .115 if chalk else .047,1.35)
            hiss(t,d,920 if chalk else 1710,5260,.43,.008,.016,flutter=r(34,58))
            hiss(t,d*.91,200,1190,.24,.011,.029)
            if chalk:
                tone(t+.009,f,d*.85,.028,f*r(.85,1.15),attack=.015,release=.02)
    elif name in ("chalk_erase","pencil_rub"):
        large = name == "chalk_erase"
        d=.237 if large else .084
        for n in range(3 if large else 4):
            t=n*d*.9
            hiss(t,d,173 if large else 640,r(1820,2630),.57,d*.23,d*.34,flutter=45)
            hiss(t,d,88,436,.47,d*.25,d*.34)
            tap(t+d*.28,"rubber",.083,1.46)
    elif name in ("locker_open","locker_close"):
        close = name == "locker_close"
        t=r(.206,.252)
        if not close:
            tap(0,"key",.66,.77)
            tap(.036,"spring",.47,.74)
        hiss(.043,t,205,1360,.11,flutter=24)
        tone(.051,640 if close else 460,t*.78,.041,437 if close else 611,attack=.053,release=.067)
        tap(t+.036,"metal",.72 if close else .32,.75)
        tap(t+.045,"box",.79 if close else .25,1.1)
        tap(t+.064,"spring",.43 if close else .16)
        tone(t+.038,183,.29,.12 if close else .036,decay=.078)
    elif name in ("zip_open","zip_close"):
        close = name == "zip_close"
        d=r(.263,.325) if close else r(.365,.466)
        tap(.0,"bead",.26)
        hiss(.035,d,560,4910,.31,flutter=81 if close else 65)
        for i in range(27):
            x=i/27
            t=.035+d*(x*(.79+.21*x) if not close else x*(1.32-.32*x))
            hiss(t,.006,1210,6440,.36,.0006,.002)
            tone(t,r(780,960),.009,.12,decay=.003,attack=.0003,release=.002)
        tap(.043+d,"bead",.25,.78)
        tap(.061+d,"key",.13,1.08)
        hiss(.05+d,.11,166,1354,.26)
    elif name in ("bag_set","book_set","book_tap"):
        bag = name=="bag_set"
        hard = name=="book_tap"
        tap(.007,"box" if not hard else "wood",.64,.8 if bag else 1.5)
        tap(.019,"rubber",.56)
        hiss(.012,.07 if hard else .18,432,2370 if bag else 4190,.42,.009,.05,flutter=32)
        if bag:
            for i in range(4):tap(.071+i*.042,"bead",r(.08,.2),r(.92,1.38))
        elif not hard:
            for i in range(7):hiss(.051+i*.011,.017,860,4640,.243,.002,.013)
    elif name == "chart_open":
        tap(0, "box", .36, 1.12)
        for t in (.05, .13):
            hiss(t, .21, 330, 3650, .35, .065, .087, flutter=18)
            for i in range(7):
                hiss(t+r(0,.14), .024, 1400, 3600, .093, .004, .011)
        tap(.345, "key", .28, 1.38)
        tap(.37, "spring", .23, 1.64)
    elif name in ("chart_accept", "chart_review"):
        ok = name == "chart_accept"
        tap(0, "key", .35, .93)
        tap(.03, "rubber", .28)
        for t,hz in ((.058, 610 if ok else 415), (.156, 915 if ok else 311)):
            tone(t, hz, .14, .16, decay=.075, attack=.006, release=.046)
            tone(t, hz*2, .075, .026, decay=.045, attack=.006, release=.027)
    elif name == "monitor_on":
        tap(0, "key", .29)
        for t in (.072, .756):
            tone(t, 912, .095, .23, attack=.006, release=.02)
            tone(t, 1824, .078, .019, attack=.007, release=.03)
        tap(.024, "rubber", r(.13,.25))
    elif name == "monitor_off":
        tap(0, "key", .4)
        beep(.035, 688, .065, .18)
        beep(.124, 458, .087, .13)
        tap(.245, "spring", r(.07,.12))
    elif name in ("cart_open", "cart_close"):
        closing = name == "cart_close"
        d = r(.221,.28) if closing else r(.32,.43)
        tap(0, "spring", .21 if closing else .5)
        s.rail(.035, d, .52, True)
        for k in range(5):
            tap(.036+d*.18*k, "bead", r(.045,.15), r(.88,1.3))
        tap(d+.04, "rubber", .65)
        tap(d+.05, "metal", .28 if closing else .15, .81)
        tap(d+.075, "key", .33 if closing else .14)
    elif name in ("pack_rustle", "bandage_wrap", "kit_clasp"):
        wrap = name == "bandage_wrap"
        kit = name == "kit_clasp"
        if kit:
            for t in (.0, .135):
                tap(t, "key", .51, .77)
                tap(t+.021, "spring", .39, 1.08)
            tap(.215, "box", .54)
        for k in range(3 if wrap else 2):
            t = (.25 if kit else .0) + k*(.17 if wrap else .11)
            d = r(.11,.17) if wrap else r(.067,.12)
            hiss(t, d, 355, 3310 if wrap else 4570, .41, .02, .036, flutter=35)
            for i in range(8):
                hiss(t+r(0,d), r(.006,.021), 780, 4950, r(.035,.18), .002, .004)
            if not wrap:
                tap(t, "box", .24, 1.72)
        if wrap:
            hiss(.54, .086, 620, 3860, .62, .006, .041, flutter=63)
            tap(.65, "rubber", .41)
        if kit:
            tap(.596, "box", .34)
            tap(.618, "key", .44, .68)
    elif name in ("cup_clink", "tray_set"):
        tray = name == "tray_set"
        if tray:
            s.rail(0, .138, .36, True)
            tap(.14, "wood", .65, .76)
            tap(.158, "rubber", .82)
        t = .16 if tray else .004
        for offset, strength in ((.0,.62), (r(.045,.083),.29), (.105,.13)):
            tap(t+offset, "glass", strength*.66, r(.76,.88))
            tone(t+offset, r(1610,1680), .191, strength*.29, decay=.047, attack=.001)
            tone(t+offset, 2827, .122, strength*.13, decay=.033, attack=.001)
        tap(t+.114, "wood", .24, 1.28)
    elif name == "order_ready":
        # The bell follows the till or card reader in the same dispatch.
        t = .476
        tap(t, "key", .58)
        tap(t+.009, "spring", .22, .71)
        for hz, gain, decay in ((1185,.32,.186),(1192,.21,.172),(2012,.087,.11),(3324,.06,.073)):
            tone(t+.009, hz, .803, gain, decay=decay, attack=.001, release=.09)
        tap(t+.115, "key", .18, .67)
    elif name == "coffee_sip":
        # Minecraft repeats short consumption samples during the drinking animation.
        hiss(.002, .106, 365, 2420, .54, .031, .056)
        f = r(330,490)
        tone(.022, f, .065, .088, f*1.35, attack=.014, release=.037)
        for i in range(7):
            f = r(670,1470)
            tone(.018+.009*i, f, .019, r(.02,.057), f*1.34, decay=.006)
    elif name == "pastry_bite":
        hiss(0, .094, 530, 5800, .61, .004, .065)
        for _ in range(16):
            t = r(.001,.071)
            hiss(t, .023, 1200, 7700, r(.19,.62), .00025, .005, .004)
            if t < .033:
                tap(t, "wood", .15, r(1.4,2.4))
    elif name == "register_key":
        tap(0, "key", .62, 1.2)
        tap(.033, "key", .31, .75)
    elif name == "register_ready":
        tap(0, "key")
        beep(.041, 1550, .062, .16)
    elif name == "cash_drawer":
        tap(0, "spring", .92, .74)
        tap(.019, "box", .57)
        s.rail(.035, .184, .61, True)
        for f, g in ((1643, .21), (2512, .10), (3799, .063)):
            tone(.045, f, .51, g, decay=.112)
        tap(.231, "wood", .62, .78)
        for i in range(7):
            tap(.223 + .014*i, "metal", r(.06,.17), r(1.7,2.1))
    elif name == "card_accept":
        beep(0, 988, .059)
        beep(.078, 1480, .099, .25)
        s.motor(.195, .177, 229, 248, .53, 5)
        s.paper(.2, .20, .54)
        tap(.378, "key", .41)
    elif name == "payment_declined":
        beep(0, 595, .085, .25)
        beep(.112, 451, .115, .23)
    elif name == "vending_drop":
        tap(.004,"key",.42,.84)
        s.motor(.047,.428,103,156,.65)
        for i in range(8):
            tap(.063+.052*i,"spring",r(.026,.078),.68)
        tap(.46,"rubber",.34)
        s.paper(.45,.192,.48)
        # Separate the end of the screw rotation from the fall and flap rebound.
        tap(.679,"box",.88,.84)
        tap(.688,"metal",.23,.69)
        s.paper(.674,.203,.58)
        tap(.778,"rubber",.44,1.19)
        tap(.88,"key",.19,.67)
    elif name == "gumball_roll":
        tap(.001, "metal", .57, 1.24)
        for i in range(6):
            tap(.064+i*.036, "key", .34, 1-i*.044)
        tap(.262, "spring", .52)
        hiss(.278, .247, 415, 1800, .32, .041, .067, flutter=34)
        for i, t in enumerate((.283,.319,.353,.382,.41,.437,.461,.483)):
            tap(t, "bead", r(.09,.26), .91+r(-.06,.08))
        for t, v in ((.545,.71),(.635,.42),(.687,.28),(.718,.14)):
            tap(t, "bead", v, .78)
            tap(t, "metal", .24*v, 1.24)
    elif name in ("glass_slide","freezer_slide","shower_slide"):
        freezer = name == "freezer_slide"
        d = .445 if name == "shower_slide" else (.413 if freezer else .294)
        tap(0, "rubber" if freezer else "key", .4)
        s.rail(.018, d, .86, freezer)
        tone(.051, 1055 if freezer else 1722, d*.62, .042, 1320 if freezer else 1550, attack=.06, release=.068)
        tap(d, "rubber" if freezer else "spring", .63, .8)
        tap(d+.012, "glass", .16 if freezer else .22, .82 if freezer else 1.13)
        tap(d+.071, "key", .17, .59)
    elif name in ("glass_stop","freezer_stop","shower_stop"):
        d = {"glass_stop":.141, "shower_stop":.281, "freezer_stop":.205}[name]
        s.rail(0, d, .68, name == "freezer_stop")
        tap(d, "rubber", .86, 1.34)
        tap(d+.008, "glass", .18 if name == "freezer_stop" else .18)
        tap(d+.04, "key", .42)
    elif name == "cart_wheels":
        tap(.003, "rubber", .86, 1.33)
        for i in range(4):
            t = i*.042
            tap(t, "metal", .24, r(1.,1.53))
            tap(t+.015, "spring", .14, r(.85,1.3))
        hiss(.025, .27, 150, 1280, .61, flutter=26)
        tone(.11, 1982, .13, .047, 1830, attack=.042, release=.038)
        tap(.28, "rubber", .43)
    elif name.endswith(("_set","_tap","_lift")):
        material, action = name.split("_")
        if action == "tap":
            tap(.001, material, .52, 1.12)
            tap(.007, "rubber", .36, 1.8)
        else:
            if action == "lift":
                s.rail(0, .112, .85, True)
                tap(.087, "spring", .27, .73)
            t = .097 if action == "lift" else .002
            tap(t, "box", .93, 1.06)
            tap(t+.008, material, .55 if material != "glass" else .29)
            tap(t+.049, "rubber", .53, .9)
            tap(t+.07, material, .17, 1.08)
    elif name in ("wood_drawer", "metal_drawer", "drawer_stop"):
        metal = name == "metal_drawer"
        closing = name == "drawer_stop"
        if not closing:
            tap(0,"spring" if metal else "wood", .43)
        d = .16 if closing else .31
        s.rail(.019, d, .85, not metal)
        tap(d+.018,"box", .96 if closing else .49, .95)
        tap(d+.028,"metal" if metal else "wood", .42, .93)
    elif name in ("cupboard","cupboard_stop","appliance","appliance_stop","jar_lid"):
        closing = "stop" in name
        metal = name.startswith("appliance")
        if name == "jar_lid":
            hiss(0, .097, 850, 2600, .61)
            tap(.097,"glass", .37)
            tap(.113,"wood", .45, 1.33)
        else:
            t = .133 if closing else .013
            hiss(0, .18, 185, 1400, .5)
            tap(t, "box", .88 if closing else .5)
            tap(t+.009, "spring" if metal else "wood", .68, .74)
            tap(t+.043, "key", .26)
            if not closing:
                tone(.092, 572, .17, .036, 417, attack=.05, release=.06)
    elif name == "fridge_open":
        tap(.001, "rubber", .67)
        hiss(.026, .23, 560, 3700, .89, .04, .165)
        tone(.042, 167, .16, .21, 94, attack=.027, release=.1)
        tap(.167, "key", .26)
        tap(.187, "glass", .097)
    elif name == "fridge_shut":
        hiss(0., .17, 220, 1000, .58)
        tap(.142, "rubber", 1.)
        tap(.152, "box", .82, .79)
        tap(.166, "glass", .11)
        tap(.204, "key", .27, .59)
    elif name == "fabric_rustle":
        for i in range(3):
            hiss(.071*i, .15, 370, 2580, r(.43,.64), .043, .08)
        tap(.109, "rubber", .16)
    elif name == "furniture_move":
        s.rail(.012, .253, .72, True)
        tone(.049, 228, .185, .091, 137, attack=.042, release=.061)
        tap(.255, "rubber", .73)
        tap(.27, "wood", .27, .7)
    elif name == "curtain":
        hiss(0, .373, 440, 4700, .74, .092, .15)
        for i in range(8):
            tap(.039+i*.039+r(0,.01), "spring", r(.047,.16), 1.48)
    elif name in ("switch_on","switch_off","device_plug","device_unplug"):
        up = name in ("switch_on","device_plug")
        tap(0, "key", .69, .79 if up else 1.08)
        tap(.019 if up else .034, "spring", .48, 1.17 if up else .86)
        if name.startswith("device"):
            beep(.067, 1318 if up else 987, .088, .128)
            beep(.125, 1760 if up else 740, .103, .091)
    elif name in ("tv_on","tv_off","computer_on","computer_off"):
        up = name.endswith("_on")
        tv = name.startswith("tv")
        tap(0,"key", .46)
        tap(.036,"spring", .3, .67)
        if not tv:
            s.motor(.049,.51,76 if up else 121,121 if up else 68,.34,6)
        tones = (587,880) if tv else (440,659,988)
        for i,f in enumerate(tones if up else reversed(tones)):
            tone(.053+.067*i, f, .32, .15 if up else .105, decay=.094, attack=.014, release=.061)
            tone(.053+.067*i, f*2, .23, .024, decay=.063, attack=.009)
    elif name in ("fan_start","fan_stop"):
        tap(.001,"key", .52)
        up = name == "fan_start"
        s.motor(.041,.61,52 if up else 106,106 if up else 43,.49)
        hiss(.058, .72, 210, 1870, .49, .27 if up else .039, .218 if up else .45, flutter=16)
    elif name == "toaster_down":
        s.rail(0, .087, .58)
        tap(.085, "spring", .71, .72)
        tap(.105, "key", .59)
    elif name == "toaster_pop":
        tap(0, "spring", .94, .72)
        tone(.009, 365, .081, .134, 618, decay=.048)
        tap(.081, "metal", .34, 1.29)
        tap(.131, "key", .28, .75)
        tone(.08, 2196, .33, .082, decay=.083)
    elif name in ("ignite","fire_out","fire_crackle"):
        if name == "ignite":
            tap(0,"spring",.56)
            hiss(.021,.34,130,1350,.98,.057,.201)
        if name == "fire_out":
            hiss(0,.242,880,6350,.81,.037,.13)
        for _ in range(14 if name == "fire_crackle" else 6):
            t = r(0,.71 if name == "fire_crackle" else .22)
            hiss(t,.042,370,4700,r(.28,.65),.0004,.007,.006)
            tap(t,"wood",.15,r(1.23,2.69))
        if name == "fire_crackle":
            hiss(.001,.81,115,630,.53,.18,.23)

    elif name in ("espresso","kettle_pour","water_flow","water_bottle"):
        coffee = name == "espresso"
        kettle = name == "kettle_pour"
        cup = coffee or kettle
        tap(0,"key" if coffee else "glass" if cup else "metal", .38, 1.26)
        if coffee:
            s.motor(.035,.67,99,106,.71,3)
            hiss(.586,.369,1850,8100,.58,.07,.224)
        if kettle:
            tone(.021,1519,.218,.048,1466,attack=.074,release=.107)
        t = .219 if coffee else .068
        d = .531 if name == "water_bottle" else .677
        s.splash(t,d,.86,cup)
        if name == "water_bottle":
            for i in range(3):
                tone(t+i*.152,211+125*i,.10,.16,347+166*i,decay=.039)
        if cup:
            tap(t+d+.03,"glass",.23,.89)
            tap(t+d+.028,"wood",.35,1.34)
        else:
            tap(t+d,"key",.37)
            tone(t+d+.093,740,.047,.174,1350,decay=.018)
    elif name in ("sizzle","oven_ready","microwave_done"):
        micro = name == "microwave_done"
        if micro:
            s.motor(0,.30,95,98,.9,5)
            tap(.31,"spring",.59)
            for i in range(2):
                beep(.364+i*.137,1830,.082,.14)
        else:
            hiss(0,.65,1090,8450,.62,.053,.141)
            for _ in range(59):
                hiss(r(.015,.586),.021,1200,6900,r(.3,.88),.0004,.007,.003)
            if name == "oven_ready":
                tap(.385,"spring",.49)
                for f in (1320,2116,3580):
                    tone(.399,f,.51,.092,decay=.13)
            else:
                tap(.021,"metal",.33,.75)
    elif name == "clock_tick":
        tap(0,"key",.54,1.43)
        tap(.14,"key",.46,.92)
    elif name == "clock_chime":
        tap(0,"spring",.37,.76)
        for f, g in ((392,.53),(786,.19),(1216,.16),(1844,.12),(2370,.09)):
            tone(.009,f,1.27,g,decay=.24,attack=.005,release=.21)
    elif name in ("paper_turn","bin_empty","shredder"):
        if name == "shredder":
            s.motor(.007,.49,89,113,.69,7)
            hiss(.02,.46,510,4950,.77,flutter=63)
            s.paper(.15,.43,.8)
        elif name == "paper_turn":
            s.paper(0,.232,.84)
            tap(.22,"wood",.23,1.5)
        else:
            s.paper(0,.32,.88)
            tap(.188,"rubber",.55)
            tap(.222,"box",.51)
            tap(.31,"spring",.21,.66)
    elif name in ("arcade_score","arcade_prize"):
        melody = (494,659,587) if name == "arcade_score" else (659,784,988,1318,1568)
        for i, f in enumerate(melody):
            beep(.073*i, f, .076 if i+1<len(melody) else .164)
            tone(.073*i, f*3, .075, .031)
    elif name in ("dart","punch","weights","treadmill","pedals"):
        if name == "dart":
            hiss(0,.119,1150,6000,.58,.078,.018)
            tap(.101,"wood",.82,.9)
            tone(.104,458,.125,.11,349,decay=.034)
        elif name == "punch":
            hiss(0,.177,150,2400,.77,.072,.062)
            tap(.093,"rubber",1.24,.8)
            tap(.212,"metal",.16,1.24)
        elif name == "weights":
            for i in range(2):
                tap(i*.182,"metal",.54,.7)
                tap(i*.182+.028,"metal",.32,.93)
                tap(i*.182,"rubber",.82,.86)
        elif name == "treadmill":
            s.motor(0,.594,84,93,.47)
            for i in range(3):
                t = i*.205
                hiss(t,.117,330,1900,.81,.031,.042)
                tap(t+.041,"rubber",.64)
        else:
            s.motor(0,.511,83,115,.45)
            for i in range(11):
                tap(.008+i*.043,"key",r(.08,.27),1.37)
    elif name in ("piano","guitar"):
        piano = name == "piano"
        # F#4 at game pitch 1.0, matching the existing two-octave keyboard.
        freq = 369.994
        tap(.001,"wood",.14 if piano else .055,1.72)
        if not piano:
            hiss(.002,.063,1400,6690,.31,.003,.045)
        for k in range(1,10):
            f = freq*k*sqrt(1+(.00037 if piano else .000048)*k*k)
            a = (.65 if piano else abs(sin(k*1.07))*.76)/k**1.25
            d = (.51 if piano else .38)/sqrt(k)
            tone(.001, f, d*4.2, a, attack=.005 if piano else .002, decay=d,release=.089)
            if piano:
                tone(.003, f*1.0016, d*4, a*.44, attack=.006, decay=d,release=.071)
    elif name in ("kick","snare","hat"):
        if name == "kick":
            tone(0,177,.083,.9,59,decay=.026,attack=.001)
            tone(.018,66,.31,.93,55,decay=.073,attack=.013)
            tap(0,"rubber",.68,1.4)
        elif name == "snare":
            tone(0,229,.185,.88,161,decay=.041,attack=.001)
            hiss(.001,.236,640,8750,1.57,.0008,.036,.057)
        else:
            hiss(0,.246,4660,14300,1.16,.001,.079,.053)
            for f in (3180,4713,5375,6151,6898):
                tone(0,f,.213,.069,decay=.047,attack=.001)
    else:
        raise KeyError(name)
    return s


def main():
    # The registry is the manifest. Extra takes are selected by Minecraft, not world RNG.
    import re
    registry = OUT.parents[3] / "java/dev/livingcities/registry/LCSounds.java"
    families = dict(re.findall(r'effect\("([a-z_]+)", (\d+),', registry.read_text(encoding="utf-8")))
    if not families or set(sys.argv[1:])-families.keys():
        raise ValueError("Check effect names in LCSounds")
    OUT.mkdir(exist_ok=True, parents=True)
    for name in sys.argv[1:] or families:
        for i in range(1,int(families[name])+1):
            compose(name, i).encode(OUT / (name+"_"+str(i)+".ogg"))
        print(name, families[name], flush=True)


if __name__ == "__main__":
    main()

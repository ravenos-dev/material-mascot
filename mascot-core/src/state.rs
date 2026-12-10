//! Every state the mascot can be in, and the pose each one holds at a given moment.

use crate::eye::{Eye, EyeKind};
use crate::math::*;
use crate::palette::Ink;
use crate::shape::Shape;

/// Fixed-capacity list, so poses need no heap.
#[derive(Clone, Copy)]
pub(crate) struct Buf<T: Copy, const N: usize> {
    items: [Option<T>; N],
    len: usize,
}
impl<T: Copy, const N: usize> Buf<T, N> {
    pub const fn new() -> Self {
        Buf { items: [None; N], len: 0 }
    }
    /// Adds an item; silently dropped when full (decor only).
    pub fn push(&mut self, v: T) {
        if self.len < N {
            self.items[self.len] = Some(v);
            self.len += 1;
        }
    }
    pub fn iter(&self) -> impl Iterator<Item = &T> {
        self.items[..self.len].iter().flatten()
    }
    pub fn is_empty(&self) -> bool {
        self.len == 0
    }
}

#[derive(Clone, Copy)]
pub(crate) struct Dot {
    pub x: f32,
    pub y: f32,
    pub r: f32,
    pub ink: Ink,
    /// Painted on the body (blush, typing dots) rather than floating beside it.
    pub on: bool,
}

/// One instant of the mascot. Geometry is in ball-radius units, y down.
#[derive(Clone, Copy)]
pub(crate) struct Pose {
    pub shape: Shape,
    /// Second shape and how far toward it, for states that morph within themselves.
    pub shape2: Option<Shape>,
    pub mix: f32,
    /// Clock handed to shapes that move on their own.
    pub st: f32,
    pub cx: f32,
    pub cy: f32,
    pub sx: f32,
    pub sy: f32,
    pub rot: f32,
    /// Gaze, degrees: yaw right, pitch up, roll clockwise.
    pub yaw: f32,
    pub pitch: f32,
    pub roll: f32,
    /// Half the angle between the eyes.
    pub split: f32,
    pub face: bool,
    pub blink: bool,
    /// Gaze is part of the act here, so idle wandering is turned down.
    pub still: bool,
    pub el: Eye,
    pub er: Eye,
    pub dots: Buf<Dot, 6>,
    pub rings: Buf<f32, 3>,
    /// A small lump merged into the body (the waving hand).
    pub blob: Option<(f32, f32, f32)>,
    /// Face anchor resolved from the shape: (x, y, scale).
    pub fx: f32,
    pub fy: f32,
    pub fs: f32,
    pub(crate) cr: f32,
    pub(crate) sr: f32,
}

impl Pose {
    fn new(t: f32) -> Pose {
        Pose {
            shape: Shape::Ball,
            shape2: None,
            mix: 0.0,
            st: t,
            cx: 0.0,
            cy: 0.0,
            sx: 1.0,
            sy: 1.0,
            rot: 0.0,
            yaw: 0.0,
            pitch: 4.0,
            roll: 0.0,
            split: 19.0,
            face: true,
            blink: true,
            still: false,
            el: Eye::cap(0.22, 0.46),
            er: Eye::cap(0.22, 0.46),
            dots: Buf::new(),
            rings: Buf::new(),
            blob: None,
            fx: 0.0,
            fy: 0.0,
            fs: 1.0,
            cr: 1.0,
            sr: 0.0,
        }
    }
    fn eyes(&mut self, e: Eye) {
        self.el = e;
        self.er = e;
    }
    fn breathe(&mut self, t: f32, period: f32, amp: f32) {
        let b = wave(t, period, 0.0) * amp;
        self.sy = 1.0 + b;
        self.cy = -b;
    }
    fn dot(&mut self, x: f32, y: f32, r: f32, ink: Ink, on: bool) {
        self.dots.push(Dot { x, y, r, ink, on });
    }

    /// Resolve the derived fields once per frame.
    pub(crate) fn finish(mut self, cat: bool) -> Pose {
        if cat && self.shape == Shape::Ball {
            self.shape = Shape::Cat;
        }
        if cat && self.shape2 == Some(Shape::Ball) {
            self.shape2 = Some(Shape::Cat);
        }
        match self.shape.face() {
            None => self.face = false,
            Some(f) => {
                let g = self.shape2.and_then(Shape::face).unwrap_or(f);
                let m = if self.shape2.is_some() { self.mix } else { 0.0 };
                self.fx = lerp(f.0, g.0, m);
                self.fy = lerp(f.1, g.1, m);
                self.fs = lerp(f.2, g.2, m);
            }
        }
        self.cr = cos(self.rot);
        self.sr = sin(self.rot);
        self
    }

    /// Body distance at a point, with squash, rotation and offset applied.
    pub(crate) fn dist(&self, x: f32, y: f32) -> f32 {
        let qx0 = (x - self.cx) / self.sx;
        let qy0 = (y - self.cy) / self.sy;
        let qx = qx0 * self.cr + qy0 * self.sr;
        let qy = -qx0 * self.sr + qy0 * self.cr;
        let mut d = self.shape.dist(qx, qy, self.st);
        if let Some(s2) = self.shape2 {
            if self.mix > 0.0 {
                d = lerp(d, s2.dist(qx, qy, self.st), self.mix);
            }
        }
        d *= mn(self.sx, self.sy);
        if let Some((bx, by, br)) = self.blob {
            d = crate::sdf::smin(d, hypot(x - bx, y - by) - br, 0.18);
        }
        d
    }
}

macro_rules! states {
    ($($variant:ident => $name:literal),* $(,)?) => {
        /// What the mascot is feeling, doing, or has turned into.
        #[derive(Clone, Copy, PartialEq, Eq, Debug, Hash)]
        pub enum State { $($variant),* }

        impl State {
            /// Every state, in display order: emotions, objects, then the
            /// original library's shape morphs.
            pub const ALL: &'static [State] = &[$(State::$variant),*];

            /// Lowercase name, e.g. `"thinking"`.
            pub const fn name(self) -> &'static str {
                match self { $(State::$variant => $name),* }
            }

            /// Look a state up by its lowercase name.
            pub fn from_name(name: &str) -> Option<State> {
                match name { $($name => Some(State::$variant),)* _ => None }
            }
        }
    };
}

states! {
    // emotions
    Idle => "idle", Listening => "listening", Thinking => "thinking", Working => "working",
    Responding => "responding", Narrating => "narrating", Reading => "reading", Alert => "alert",
    Notify => "notify", Happy => "happy", Smile => "smile", Wink => "wink", Laugh => "laugh",
    Excited => "excited", Love => "love", Proud => "proud", Greet => "greet", Confused => "confused",
    Silly => "silly", Sad => "sad", Sleepy => "sleepy", Angry => "angry", Dizzy => "dizzy",
    // objects
    Heart => "heart", Star => "star", Droplet => "droplet", Cloud => "cloud", Ghost => "ghost",
    Bubble => "bubble", Bulb => "bulb", Gear => "gear", Moon => "moon", Flame => "flame",
    Bolt => "bolt", Diamond => "diamond", Bell => "bell", Check => "check", Cross => "cross",
    Magnifier => "magnifier", Hourglass => "hourglass", Cat => "cat",
    // the original shape morphs
    Egg => "egg", Hexagon => "hexagon", Play => "play", Exclaim => "exclaim", Burst => "burst",
    Comet => "comet", Orbit => "orbit", Swirl => "swirl",
    // added later; appended so existing ids keep their numbers
    Wander => "wander",
}

const ARC_HAPPY: Eye = Eye::of(EyeKind::Arc, 0.38, 0.15);

impl State {
    /// The pose at `t` seconds into this state. Pure: same `t`, same pose.
    pub(crate) fn pose(self, t: f32) -> Pose {
        let mut p = Pose::new(t);
        match self {
            State::Idle => p.breathe(t, 3.4, 0.03),
            State::Wander => {
                // strolls between random spots: looks where it is heading,
                // bobs as it goes, then stops for a curious look around
                const LEG: f32 = 3.2;
                // four spots, then it repeats: varied, but it loops cleanly
                let k = floor(t / LEG);
                let c = t - k * LEG;
                let k = rem(k, 4.0);
                let at = |i: f32| ((hash(i * 1.7 + 3.0) - 0.5) * 1.1, (hash(i * 2.3 + 11.0) - 0.5) * 0.22);
                let (a, b) = (at(k), at(rem(k + 1.0, 4.0)));
                let go = ease_io(c / 1.5);
                let moving = sat(c / 0.25) * sat((1.6 - c) / 0.25);
                let dir = if b.0 >= a.0 { 1.0 } else { -1.0 };
                let step = abs(sin(c * TAU * 1.4)) * moving;
                p.cx = lerp(a.0, b.0, go);
                p.cy = lerp(a.1, b.1, go) - 0.05 * step;
                p.sy = 1.0 + 0.04 * step - 0.03 * moving;
                p.sx = 2.0 - p.sy;
                p.roll = dir * 5.0 * moving;
                // stopped: glance one way, then the other
                let look = sat((c - 1.7) / 0.3) * (1.0 - sat((c - 2.5) / 0.3));
                let back = sat((c - 2.5) / 0.3) * (1.0 - sat((c - 3.0) / 0.2));
                let side = if hash(k + 5.0) > 0.5 { 1.0 } else { -1.0 };
                p.yaw = dir * 16.0 * moving + side * 18.0 * look - side * 14.0 * back;
                p.pitch = 4.0 + 8.0 * look * hash(k + 9.0);
                p.still = true;
                p.eyes(Eye::cap(0.24, 0.46 + 0.04 * look));
            }
            State::Listening => {
                // wide open, head cocked, a slow attentive lean
                p.breathe(t, 3.0, 0.02);
                p.pitch = 10.0;
                p.yaw = -6.0;
                p.roll = 7.0 + wave(t, 3.0, 0.0) * 2.0;
                p.eyes(Eye::cap(0.26, 0.54));
            }
            State::Thinking => {
                // looks up and away; one eye narrows, skeptical
                p.cy = wave(t, 2.8, 0.0) * 0.02;
                p.yaw = 11.0 + wave(t, 4.0, 0.0) * 4.0;
                p.pitch = 20.0;
                p.roll = -6.0;
                p.still = true;
                p.el = Eye::cap(0.22, 0.44).lid(0.05);
                p.er = Eye::cap(0.2, 0.4).lid(0.3 + 0.06 * wave(t, 2.0, 0.0)).slant(-0.5);
            }
            State::Working => {
                // flat focused lids, scanning
                p.cy = wave(t, 0.5, 0.0) * 0.015;
                p.pitch = -8.0;
                p.yaw = wave(t, 1.6, 0.0) * 9.0;
                p.still = true;
                p.eyes(Eye::cap(0.24, 0.4).lid(0.38));
            }
            State::Responding => {
                // the eyes "talk": they stretch and settle with each syllable
                let talk = abs(sin(t * 7.0)) * (0.6 + 0.4 * abs(sin(t * 2.3)));
                p.cy = wave(t, 0.6, 0.0) * 0.04;
                p.sy = 1.0 + wave(t, 0.6, 0.0) * 0.03;
                p.pitch = 10.0;
                p.eyes(Eye::cap(0.22 + 0.02 * talk, 0.4 + 0.14 * talk));
            }
            State::Narrating => {
                let talk = abs(sin(t * 4.5));
                p.cy = wave(t, 0.55, 0.0) * 0.03;
                p.pitch = -12.0;
                p.eyes(Eye::cap(0.22, 0.38 + 0.1 * talk).lid(0.12));
            }
            State::Reading => {
                let c = rem(t, 2.6) / 2.6;
                p.yaw = if c < 0.76 { -15.0 + 30.0 * (c / 0.76) } else { 15.0 - 30.0 * ease_io((c - 0.76) / 0.24) };
                p.pitch = -16.0;
                p.still = true;
                p.eyes(Eye::cap(0.24, 0.36).lid(0.32));
            }
            State::Alert => {
                // eyes pop wide, then hold with a tremble
                let pop = 1.0 + 0.3 * exp_neg(t * 5.0) * cos(t * 18.0);
                p.cx = wave(t, 0.12, 0.0) * 0.03;
                p.sy = 1.06;
                p.sx = 0.97;
                p.cy = -0.06;
                p.pitch = 6.0;
                p.still = true;
                p.blink = false;
                p.eyes(Eye::cap(0.34 * pop, 0.6 * pop));
            }
            State::Notify => {
                // glance aside, and a quick double squeeze: "look!"
                let c = rem(t, 2.4);
                let sq = if c < 0.36 { abs(sin(c / 0.36 * TAU)) } else { 0.0 };
                p.breathe(t, 3.0, 0.02);
                p.yaw = 10.0;
                p.pitch = 12.0;
                p.still = true;
                p.eyes(Eye::cap(0.28 + 0.06 * sq, 0.54 - 0.3 * sq));
            }
            State::Happy => {
                let h = abs(wave(t, 1.8, 0.0));
                p.cy = -0.14 * h;
                p.sy = 0.95 + 0.1 * h;
                p.sx = 1.04 - 0.06 * h;
                p.pitch = 8.0;
                p.blink = false;
                p.eyes(Eye::of(EyeKind::Arc, 0.38, 0.15 + 0.05 * h));
            }
            State::Smile => {
                // soft smiling eyes: the lower lids push up into the ovals
                p.breathe(t, 3.2, 0.02);
                p.roll = wave(t, 3.0, 0.0) * 4.0;
                p.pitch = 6.0;
                p.eyes(Eye::cap(0.23, 0.46).low(0.36 + 0.04 * wave(t, 3.2, 0.0)));
            }
            State::Wink => {
                p.breathe(t, 3.0, 0.02);
                p.roll = 8.0;
                p.pitch = 6.0;
                p.blink = false;
                p.el = Eye::cap(0.23, 0.48).low(0.22);
                p.er = Eye::of(EyeKind::Arc, 0.34, 0.15);
            }
            State::Laugh => {
                let k = abs(wave(t, 0.64, 0.0));
                p.cy = -k * 0.08;
                p.roll = wave(t, 0.64, 0.0) * 5.0;
                p.pitch = 10.0;
                p.blink = false;
                p.still = true;
                p.eyes(Eye::of(EyeKind::Chev, 0.32, 0.26 + 0.1 * k));
            }
            State::Excited => {
                // star eyes that pulse and twist
                let h = abs(wave(t, 1.0, 0.0));
                p.cy = -0.18 * h;
                p.sy = 0.94 + 0.12 * h;
                p.sx = 1.05 - 0.08 * h;
                p.pitch = 8.0;
                p.blink = false;
                p.split = 27.0;
                let s = 0.56 + 0.1 * h;
                p.eyes(Eye::of(EyeKind::Spark, s, s).tilt(wave(t, 1.0, 0.25) * 12.0));
            }
            State::Love => {
                // heart eyes, beating
                let c = rem(t, 0.9) / 0.9;
                let beat = 1.0 + 0.14 * if c < 0.5 { mx(0.0, sin(c * TAU * 2.0)) } else { 0.0 };
                p.cx = wave(t, 1.8, 0.0) * 0.04;
                p.roll = wave(t, 1.8, 0.0) * 5.0;
                p.pitch = 6.0;
                p.blink = false;
                p.split = 27.0;
                p.still = true;
                p.eyes(Eye::of(EyeKind::Heart, 0.56 * beat, 0.52 * beat));
            }
            State::Proud => {
                // smug: heavy flat lids, lower lids up, chin raised
                p.sy = 1.05 + wave(t, 3.6, 0.0) * 0.015;
                p.sx = 0.98;
                p.cy = -0.05;
                p.pitch = 14.0;
                p.roll = -5.0;
                p.still = true;
                p.eyes(Eye::cap(0.26, 0.44).lid(0.4).low(0.18));
            }
            State::Greet => {
                // hop, sway, and smiling eyes that squeeze on each hop
                let hop = abs(wave(t, 1.3, 0.0));
                p.cy = -0.1 * hop;
                p.sy = 0.97 + 0.06 * hop;
                p.roll = wave(t, 2.6, 0.0) * 8.0;
                p.pitch = 8.0;
                p.eyes(Eye::cap(0.24, 0.5).low(0.2 + 0.3 * hop));
            }
            State::Confused => {
                // one eye big, one small and squinting
                p.roll = -12.0 + wave(t, 2.6, 0.0) * 3.0;
                p.yaw = wave(t, 2.6, 0.0) * 6.0;
                p.still = true;
                p.el = Eye::cap(0.3, 0.56);
                p.er = Eye::cap(0.2, 0.36).lid(0.22).slant(-0.8);
            }
            State::Silly => {
                p.cx = wave(t, 0.9, 0.0) * 0.05;
                p.roll = wave(t, 0.9, 0.0) * 14.0;
                p.blink = false;
                p.still = true;
                p.split = 25.0;
                p.el = Eye::cap(0.3, 0.58);
                p.er = Eye::of(EyeKind::Chev, 0.32, 0.32);
            }
            State::Sad => {
                // drooping lids, eyes low, a small quiver
                let q = 1.0 + 0.025 * sin(t * 26.0) * mx(0.0, wave(t, 2.2, 0.0));
                p.sy = 0.94 + wave(t, 3.2, 0.0) * 0.012;
                p.cy = 0.08;
                p.pitch = -14.0;
                p.roll = wave(t, 4.0, 0.0) * 2.0;
                p.still = true;
                p.eyes(Eye::cap(0.24 * q, 0.44 * q).slant(-1.1).lid(0.14));
            }
            State::Sleepy => {
                // dozing: lids sink slowly, then jerk half open again
                let c = rem(t, 4.2) / 4.2;
                let lid = if c < 0.82 { 0.42 + 0.48 * ease_io(c / 0.82) } else { 0.9 - 0.48 * ease_out5((c - 0.82) / 0.18) };
                p.sy = 0.93 + wave(t, 4.2, 0.0) * 0.03;
                p.sx = 1.03;
                p.cy = 0.08;
                p.pitch = -8.0;
                p.roll = -4.0 - 3.0 * ease_io(sat(c / 0.82));
                p.blink = false;
                p.still = true;
                p.eyes(Eye::cap(0.24, 0.42).lid(lid));
            }
            State::Angry => {
                // steep lids, narrowed, shaking
                p.cx = wave(t, 0.1, 0.0) * 0.025;
                p.sy = 0.97;
                p.cy = 0.03;
                p.pitch = 2.0;
                p.still = true;
                p.blink = false;
                p.eyes(Eye::cap(0.26, 0.44 - 0.03 * abs(wave(t, 0.8, 0.0))).slant(1.2).lid(0.16));
            }
            State::Dizzy => {
                // spinning spiral eyes
                p.cx = cos(t * 4.0) * 0.06;
                p.cy = sin(t * 4.0) * 0.03;
                p.roll = wave(t, 1.6, 0.0) * 10.0;
                p.blink = false;
                p.still = true;
                p.split = 27.0;
                p.eyes(Eye::of(EyeKind::Spiral, 0.6, 0.6).tilt(t * 300.0));
            }

            State::Heart => {
                let c = rem(t, 1.1) / 1.1;
                let b = 1.0 + 0.08 * if c < 0.5 { mx(0.0, sin(c * TAU * 2.0)) } else { 0.0 };
                p.shape = Shape::Heart;
                p.sx = b;
                p.sy = b;
                p.blink = false;
                p.eyes(ARC_HAPPY);
            }
            State::Star => {
                p.shape = Shape::Star;
                p.rot = wave(t, 2.4, 0.0) * 0.16;
                p.cy = wave(t, 1.2, 0.0) * 0.03;
                // a twinkle is a quick pinch-and-pop of the whole star
                let c = rem(t, 1.6) / 1.6;
                let tw = if c < 0.18 { sin(c / 0.18 * PI) } else { 0.0 };
                p.sx = 1.0 - 0.1 * tw;
                p.sy = 1.0 + 0.08 * tw;
                p.rot += tw * 0.3;
            }
            State::Droplet => {
                p.shape = Shape::Droplet;
                p.sy = 1.0 + wave(t, 1.6, 0.0) * 0.05;
                p.sx = 1.0 - wave(t, 1.6, 0.0) * 0.04;
                p.cy = wave(t, 1.6, 0.0) * 0.03;
            }
            State::Cloud => {
                p.shape = Shape::Cloud;
                p.cx = wave(t, 4.0, 0.0) * 0.08;
                p.cy = -0.08 + wave(t, 2.0, 0.0) * 0.03;
                // puffs and settles, like it is drifting on air
                p.sx = 1.0 + wave(t, 2.0, 0.25) * 0.04;
                p.sy = 1.0 - wave(t, 2.0, 0.25) * 0.04;
            }
            State::Ghost => {
                p.shape = Shape::Ghost;
                p.cy = wave(t, 2.0, 0.0) * 0.06;
                p.eyes(Eye::cap(0.26, 0.46));
            }
            State::Bubble => {
                p.shape = Shape::Bubble;
                p.breathe(t, 2.4, 0.02);
                for i in 0..3 {
                    let f = i as f32;
                    p.dot(-0.42 + f * 0.42, -0.12 - mx(0.0, sin(t * 5.0 - f * 0.9)) * 0.14, 0.12, Ink::Eye, true);
                }
            }
            State::Bulb => {
                // switches on: a hop and a bright stretch, then a warm hum
                let c = rem(t, 2.0);
                let on = settle(c / 0.5);
                p.shape = Shape::Bulb;
                p.blink = false;
                p.cy = -0.06 * sin(sat(c / 0.4) * PI);
                p.sy = 1.0 + 0.06 * (1.0 - on) * sin(c * 20.0) + wave(t, 0.5, 0.0) * 0.012;
                p.sx = 2.0 - p.sy;
                p.eyes(ARC_HAPPY);
            }
            State::Gear => {
                p.shape = Shape::Gear;
                p.still = true;
                p.eyes(Eye::cap(0.26, 0.36).lid(0.3));
            }
            State::Moon => {
                p.shape = Shape::Moon;
                p.rot = wave(t, 3.4, 0.0) * 0.08;
                p.blink = false;
                p.still = true;
                p.split = 24.0;
                p.eyes(Eye::of(EyeKind::Arc, 0.4, 0.12).dir(-1.0));
                p.cy = wave(t, 3.4, 0.0) * 0.03;
            }
            State::Flame => {
                p.shape = Shape::Flame;
                p.sy = 1.0 + wave(t, 0.4, 0.0) * 0.03;
                p.cy = -wave(t, 0.4, 0.0) * 0.03;
            }
            State::Bolt => {
                p.shape = Shape::Bolt;
                // charged: crackling jitter, then a hard zap squash
                let k = floor(t * 12.0);
                p.cx = (hash(k) - 0.5) * 0.05;
                p.cy = (hash(k + 7.0) - 0.5) * 0.03;
                let z = rem(t, 1.4);
                let zap = if z < 0.12 { sin(z / 0.12 * PI) } else { 0.0 };
                p.sx = 1.0 + 0.1 * zap;
                p.sy = 1.0 - 0.12 * zap;
            }
            State::Diamond => {
                p.shape = Shape::Diamond;
                p.cy = wave(t, 2.2, 0.0) * 0.04;
                // turns to catch the light, with a glint-pop at the front
                p.yaw = wave(t, 2.8, 0.0) * 18.0;
                let g = abs(wave(t, 2.8, 0.0));
                p.sx = 1.0 + 0.04 * (1.0 - g);
                p.sy = p.sx;
            }
            State::Bell => {
                p.shape = Shape::Bell;
                // struck, then the swing dies away; the body rings with it
                let c = rem(t, 2.0);
                let e = exp_neg(c * 2.2);
                p.rot = sin(c * TAU * 2.0) * 0.32 * e;
                p.cy = -0.04 * e;
                p.sx = 1.0 + 0.04 * e * abs(sin(c * TAU * 4.0));
            }
            State::Check => {
                let c = rem(t, 2.4);
                let s = 0.2 + 0.8 * settle(c / 0.45);
                p.shape = Shape::Check;
                p.sx = s;
                p.sy = s;
                // a satisfied little nod once it lands
                let n = rem(c - 0.55, 2.4);
                p.cy = if c > 0.55 && n < 0.4 { 0.05 * sin(n / 0.4 * PI) } else { 0.0 };
            }
            State::Cross => {
                let c = rem(t, 2.4);
                p.shape = Shape::Cross;
                p.cx = wave(c, 0.1, 0.0) * 0.08 * mx(0.0, 1.0 - c / 0.6);
            }
            State::Magnifier => {
                p.shape = Shape::Magnifier;
                p.cx = cos(t * 2.2) * 0.14;
                p.cy = sin(t * 2.2) * 0.09;
            }
            State::Hourglass => {
                let c = t / 2.4;
                let i = floor(c);
                p.shape = Shape::Hourglass;
                // Only the parity of the turn count matters, which keeps the angle small.
                p.rot = PI * (rem(i, 2.0) + ease_io((c - i - 0.7) / 0.3));
                p.sx = 0.92;
                p.sy = 0.92;
            }
            State::Cat => {
                p.shape = Shape::Cat;
                p.breathe(t, 3.4, 0.03);
                p.eyes(Eye::cap(0.22, 0.42));
            }

            State::Egg => {
                p.shape = Shape::Egg;
                p.rot = wave(t, 1.4, 0.0) * 0.1;
                p.cx = wave(t, 1.4, 0.0) * 0.04;
            }
            State::Hexagon => {
                p.shape = Shape::Hexagon;
                p.rot = wave(t, 3.0, 0.0) * 0.12;
            }
            State::Play => {
                p.shape = Shape::Play;
                p.sx = 1.0 + wave(t, 1.2, 0.0) * 0.04;
                p.sy = 1.0 - wave(t, 1.2, 0.0) * 0.03;
                p.cx = 0.1;
            }
            State::Exclaim => {
                p.shape = Shape::Exclaim;
                p.cy = -abs(wave(t, 1.6, 0.0)) * 0.1;
            }
            State::Burst => {
                let c = rem(t, 2.6);
                let col = 1.0 - 0.834 * ease_out5(c / 0.7);
                let r = col + (1.0 - col) * ease_out5((c - 1.7) / 0.7);
                p.sx = r;
                p.sy = r;
                p.face = c > 1.95;
                p.still = true;
                // spins down as it collapses, and spins back out
                p.rot = TAU * ease_out5(c / 0.7) + TAU * ease_out5((c - 1.7) / 0.7);
            }
            State::Comet => {
                let c = rem(t, 2.4);
                let col = 1.0 - 0.83 * ease_out5(c / 0.55);
                let r = col + (1.0 - col) * ease_out5((c - 1.85) / 0.6);
                let a = c * (TAU / 1.2);
                p.sx = r;
                p.sy = r;
                p.cy = -sin(sat(c / 1.7) * PI) * 0.06;
                p.face = c > 2.05;
                p.still = true;
                if c > 0.3 && c < 2.0 {
                    // the shrunken ball itself flies the loop
                    let k = sat((c - 0.3) / 0.3) * sat((2.0 - c) / 0.3);
                    p.cx = cos(a) * 0.55 * k;
                    p.cy += sin(a) * 0.16 * k;
                }
            }
            State::Orbit => {
                let c = rem(t, 3.4);
                let back = ease_io((c - 1.4) / 0.8);
                p.shape = Shape::Play;
                p.shape2 = Some(Shape::Ball);
                p.mix = back;
                p.rot = -TAU * ease_io(c / 1.3);
                p.yaw = sin(c * 6.5) * 20.0 * (1.0 - back);
                p.still = true;
                for (i, r) in [1.22f32, 1.4, 1.58].into_iter().enumerate() {
                    let f = i as f32;
                    if c > 0.25 + f * 0.13 && c < 2.6 - f * 0.2 {
                        p.rings.push(r);
                    }
                }
            }
            State::Swirl => {
                let c = rem(t, 1.8);
                p.breathe(t, 3.4, 0.03);
                for (i, r) in [1.22f32, 1.4, 1.58].into_iter().enumerate() {
                    let f = i as f32;
                    if c > f * 0.14 && c < 0.9 + f * 0.14 {
                        p.rings.push(r);
                    }
                }
            }
        }
        p
    }
}

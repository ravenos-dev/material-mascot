/*
 * Material Mascot — a living bot avatar for Android apps.
 * Copyright (C) 2026 Max Master
 * SPDX-License-Identifier: MIT
 */

package com.maxmaster.materialmascot.engine

/**
 * What the mascot is feeling, doing, or has turned into.
 *
 * The poses themselves live in the Rust core; each object here is a handle to
 * one of them. The bot has no mouth: it emotes through eye shape, body squash,
 * and motion, never extra props.
 *
 * Emotions: [Idle], [Listening], [Thinking], [Working], [Responding],
 * [Narrating], [Reading], [Alert], [Notify], [Happy], [Smile], [Wink],
 * [Laugh], [Excited], [Love], [Proud], [Greet], [Confused], [Silly], [Sad],
 * [Sleepy], [Angry], [Dizzy].
 *
 * Objects: [Heart], [Star], [Droplet], [Cloud], [Ghost], [Bubble], [Bulb],
 * [Gear], [Moon], [Flame], [Bolt], [Diamond], [Bell], [Check], [Cross],
 * [Magnifier], [Hourglass], [Cat].
 *
 * Shape morphs kept from the first version: [Egg], [Hexagon], [Play],
 * [Exclaim], [Burst], [Comet], [Orbit], [Swirl].
 *
 * [Wander] is the default: it strolls around and looks about.
 */
public sealed class BotState(
    /** Unique lowercase identifier, e.g. "idle", "thinking". */
    public val name: String,
    /** Position of this state in the core's list. */
    internal val id: Int,
    /**
     * Length of the state's main loop, in milliseconds; 0 when it has none.
     * Several states layer motions of different lengths, so treat this as the
     * dominant rhythm rather than an exact tiling period.
     */
    public val posePeriodMs: Long = 0L
) {
    /** Duration of the morph into this state, in seconds. */
    public val morphSeconds: Float get() = BotEngine.MORPH_MS / 1000f

    override fun toString(): String = name

    // --- emotions ---

    /** Calm breathing ball facing the viewer. */
    public object Idle : BotState("idle", 0, 3400L)

    /** Wide attentive eyes, head cocked. */
    public object Listening : BotState("listening", 1, 3000L)

    /** Looks up and away, one eye narrowed. */
    public object Thinking : BotState("thinking", 2, 2800L)

    /** Flat focused lids, scanning side to side. */
    public object Working : BotState("working", 3, 1600L)

    /** Lively bob; the eyes stretch with each syllable. */
    public object Responding : BotState("responding", 4, 600L)

    /** Reading aloud: eyes lowered, speaking-cadence bob. */
    public object Narrating : BotState("narrating", 5, 550L)

    /** Eyes tracking lines of text left to right over an open book. */
    public object Reading : BotState("reading", 6, 2600L)

    /** Eyes pop wide, then hold with a tremble. */
    public object Alert : BotState("alert", 7, 500L)

    /** Glances aside with a quick double squeeze: look! */
    public object Notify : BotState("notify", 8, 2400L)

    /** Arched happy eyes and a bouncy hop. */
    public object Happy : BotState("happy", 9, 1800L)

    /** Smiling eyes: the lower lids push up into the ovals. */
    public object Smile : BotState("smile", 10, 3200L)

    /** One smiling eye, one scrunched shut. */
    public object Wink : BotState("wink", 11, 3000L)

    /** Both eyes scrunched, shaking with laughter. */
    public object Laugh : BotState("laugh", 12, 640L)

    /** Pulsing, twisting star eyes and fast hops. */
    public object Excited : BotState("excited", 13, 1000L)

    /** Beating heart eyes and a giddy sway. */
    public object Love : BotState("love", 14, 1800L)

    /** Chin up, smug lids top and bottom. */
    public object Proud : BotState("proud", 15, 3600L)

    /** Friendly hello: small hops, eyes squeezing on each. */
    public object Greet : BotState("greet", 16, 2600L)

    /** One eye big, one squinting, a head tilt. */
    public object Confused : BotState("confused", 17, 2600L)

    /** One wide eye, one scrunched, rocking side to side. */
    public object Silly : BotState("silly", 18, 900L)

    /** Drooping slanted lids, eyes lowered, a small quiver. */
    public object Sad : BotState("sad", 19, 3200L)

    /** Lids sink shut, then jerk half open again. */
    public object Sleepy : BotState("sleepy", 20, 3200L)

    /** Steep lids toward the nose, narrowed, shaking. */
    public object Angry : BotState("angry", 21, 100L)

    /** Spinning spiral eyes and a wobble. */
    public object Dizzy : BotState("dizzy", 22, 1600L)

    // --- objects ---

    /** A beating heart. */
    public object Heart : BotState("heart", 23, 1100L)

    /** A twinkling star. */
    public object Star : BotState("star", 24, 2400L)

    /** A wobbling water droplet. */
    public object Droplet : BotState("droplet", 25, 1600L)

    /** A drifting rain cloud. */
    public object Cloud : BotState("cloud", 26, 4000L)

    /** A floating ghost with a rippling hem. */
    public object Ghost : BotState("ghost", 27, 2000L)

    /** A speech bubble with typing dots, no face. */
    public object Bubble : BotState("bubble", 28, 2400L)

    /** A lightbulb that switches on: an idea. */
    public object Bulb : BotState("bulb", 29, 800L)

    /** A turning gear. */
    public object Gear : BotState("gear", 30, 873L)

    /** A sleeping crescent moon. */
    public object Moon : BotState("moon", 31, 3400L)

    /** A flickering flame. */
    public object Flame : BotState("flame", 32, 400L)

    /** A crackling lightning bolt, no face. */
    public object Bolt : BotState("bolt", 33, 625L)

    /** A sparkling gem. */
    public object Diamond : BotState("diamond", 34, 2200L)

    /** A ringing bell. */
    public object Bell : BotState("bell", 35, 500L)

    /** A check mark that pops in: done. No face. */
    public object Check : BotState("check", 36, 2400L)

    /** A cross that shakes: failed. No face. */
    public object Cross : BotState("cross", 37, 2400L)

    /** A magnifier circling as it searches, no face. */
    public object Magnifier : BotState("magnifier", 38, 2856L)

    /** An hourglass that flips over, no face. */
    public object Hourglass : BotState("hourglass", 39, 4800L)

    /** The ball with cat ears. */
    public object Cat : BotState("cat", 40, 3400L)

    // --- the original shape morphs ---

    /** Egg-shaped body, rocking. */
    public object Egg : BotState("egg", 41, 1400L)

    /** Hexagonal body with rounded corners. */
    public object Hexagon : BotState("hexagon", 42, 3000L)

    /** Rounded "play" triangle. */
    public object Play : BotState("play", 43, 1200L)

    /** Upright "!" glyph, hopping. No face. */
    public object Exclaim : BotState("exclaim", 44, 1600L)

    /** Spins down to a pebble, then spins back out. */
    public object Burst : BotState("burst", 45, 2600L)

    /** Shrinks to a comet dot with an orbiting trail. */
    public object Comet : BotState("comet", 46, 2400L)

    /** Triangle tumbles once while rings bloom, then settles into the ball. */
    public object Orbit : BotState("orbit", 47, 3400L)

    /** Rings flourishing around the resting ball. */
    public object Swirl : BotState("swirl", 48, 1800L)

    /**
     * Strolls between random spots, looking where it is heading, then stops for a
     * curious look around. The default state. Its id is last so older ids keep their numbers.
     */
    public object Wander : BotState("wander", 49, 12800L)

    public companion object {
        // Lazy so the registry never builds during the sealed class's own
        // initialization window.
        /** Every state, in the core's order: emotions, objects, shape morphs. */
        public val all: List<BotState> by lazy {
            listOf(
                Idle, Listening, Thinking, Working, Responding, Narrating, Reading, Alert,
                Notify, Happy, Smile, Wink, Laugh, Excited, Love, Proud, Greet, Confused,
                Silly, Sad, Sleepy, Angry, Dizzy,
                Heart, Star, Droplet, Cloud, Ghost, Bubble, Bulb, Gear, Moon, Flame, Bolt,
                Diamond, Bell, Check, Cross, Magnifier, Hourglass, Cat,
                Egg, Hexagon, Play, Exclaim, Burst, Comet, Orbit, Swirl, Wander
            )
        }

        /**
         * Finds a [BotState] by name (case-insensitive).
         * Returns [Idle] if not found.
         */
        public fun fromName(name: String): BotState =
            all.find { it.name.equals(name, ignoreCase = true) } ?: Idle
    }
}

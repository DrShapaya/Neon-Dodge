# C1: Classic first-run practice

First-time players in Classic see one action at a time: drag the sphere between two rings, then use a new gesture to dodge one falling asteroid. A far tap, small movements or the old pointer from the drag cannot complete the exercise. The first step also checks the actual simulated sphere, not only finger position. A collision in practice repeats the dodge with no damage; only a passed asteroid and actual lateral movement complete it.

**Skip practice** and a 20-second active-time limit both enter normal Classic immediately. The timer and obstacle stop on pause; an old held pointer is discarded and must not complete the next action. Return through the normal pause/menu confirmation. Returning before completion leaves practice available; go to Settings → Replay Classic practice to restore it after skipping or finishing. Existing profiles with a recorded run or the old completed hint retain their normal start unless replay is explicitly selected; Hardcore and Zen run normally and do not consume pending practice.

Practice has no score, rewards, lives lost or progression entries. Once it ends, Classic starts at its regular initial position and timers and records exactly one normal start.

## Later integration

B3/V8 should preserve the pointer boundary and real-sphere completion gate. The deliberately constrained onboarding drag uses only X and shares the normal exponential follow rate; after onboarding B3 owns full two-axis screen/player mapping and V8 owns the separate settings preview. The practice asteroid uses a local nominal body radius, so it must never enter the A1 dispatcher or B1 admission/wave scheduler. Keep the practice update before the normal gameplay update and keep warm-up outside the scored clocks.

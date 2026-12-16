# Workshop starter choices

The workshop now leads with the cheaper close-fly-by upgrade and distinguishes it from a survival purchase. Nano Shield is not a starting pickup: each purchase adds 0.30 s of protection **after a block**, and only level 5 changes its capacity from one to two charges. Existing effects, upgrade costs, ranks and save data are unchanged.

## Scripted comparison (not telemetry)

Fixture: Classic, 64 paired Java Random seeds (0–63), four profiles at 10 Hz: no workshop upgrades, Neon Start 1, Nano Shield 1, or Neon Manoeuvre 1. Scripts replay four independent draws in the same order each tick: fly-by (4.0%), star (1.6%), shield pickup (1.8%) and contact (2.3%, thinned by half in the final 10% of the run). They apply the Classic difficulty ramp, production score/Neon multiplier and cap, shield blocking and multiplier loss. Unblocked hits are counted but do not kill the fixture: the aim is a fixed-duration comparison on identical inputs, not a survival or earning forecast. Values below are means.

| Duration | Upgrade | Score | Neon | Unblocked hits |
|---|---|---:|---:|---:|
| 30 s | none | 4,782 | 4,743 | 2.36 |
| 30 s | Neon Start | 5,738 | 5,606 | 2.36 |
| 30 s | Nano Shield | 4,866 | 4,826 | 2.22 |
| 30 s | Neon Manoeuvre | 5,081 | 5,003 | 2.36 |
| 60 s | none | 14,185 | 13,512 | 4.61 |
| 60 s | Neon Start | 17,021 | 15,551 | 4.61 |
| 60 s | Nano Shield | 14,551 | 13,748 | 4.31 |
| 60 s | Neon Manoeuvre | 15,373 | 14,273 | 4.61 |
| 120 s | none | 41,961 | 38,297 | 8.89 |
| 120 s | Neon Start | 50,353 | 43,329 | 8.89 |
| 120 s | Nano Shield | 43,457 | 39,214 | 8.33 |
| 120 s | Neon Manoeuvre | 45,984 | 40,378 | 8.89 |

Neon Start's first level gives +20% score on each matched script and less than +20% Neon as the cap starts to bind. Nano Shield reduced contacts without requiring fly-bys; the score effect depends on keeping multipliers after avoided hits. These scenarios support making the two routes visible. They do not justify repricing purchases or retroactively weakening the starting multiplier.

When combining with V7, preserve V7's current/next values, price and unlock layout. Use the risk/survival descriptions as the starter navigation copy; carry the shield milestone into its own card row or explanatory block, and keep the second-charge toast exclusive to level 5.

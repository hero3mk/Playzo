# Concept C — build handoff

Everything needed to draw the approved Ludo screen and play its motion exactly as rendered.
Units are dp on a 360 x 780 dp phone, y down, origin top-left. The reference render is
`frame-board-fix-0.20.png` (1080 x 2340, i.e. 3 px per dp).

Two layers, kept separate: the **art layer** (this document, all numbers below) and the **rule
layer** (`LudoLogic.kt`, untouched). The art never writes to the room.

---

## 1. Canvas and type

| item | value |
| --- | --- |
| design size | 360 x 780 dp |
| board grid | 15 x 15 cells, cell = 23.2 dp |
| board origin | x 6, y 150 (so the grid spans 6..354 x, 150..498 y) |
| font | Nunito, variable. Weights used: Black, ExtraBold, Bold, SemiBold |
| text colour | `#EFECF8`; muted `#807CA0` |

---

## 2. Palette

Player colours are fixed to these four. Violet and cyan belong to the chrome only, never to a
player.

| name | hex | alpha | used for |
| --- | --- | --- | --- |
| bg base | `#06050E` | 255 | screen behind the radial wash |
| slab top | `#100E1E` | 255 | board slab gradient start |
| slab bottom | `#080612` | 255 | board slab gradient end |
| ribbon | `#272B47` | 255 | the continuous band under the route |
| ribbon rim | `#8086C2` | 120 | 1.6 dp halo on the outer edge of the band |
| tile top | `#4E5285` | 255 | track cell gradient start |
| tile bottom | `#383C66` | 255 | track cell gradient end |
| tile rim | `#A8AEE4` | 92 | track cell outline |
| tile highlight | `#D4DAFF` | 90 | 0.6 dp gloss line on a track cell |
| safe top | `#F4F0FF` | 255 | safe cell gradient start |
| safe bottom | `#D5CEEE` | 255 | safe cell gradient end |
| safe star | `#191536` | 255 | the 4-point star |
| yard base | `#0C0A17` | 255 | yard fill before the player tint |
| yard socket | `#06050C` | 190 | the four sockets |
| centre base | `#06050C` | 255 | centre plate |
| centre diamond | `#0B0A18` | 255 | centre rhombus |
| chrome violet | `#A855F7` | 255 | slab outline, centre outline |
| chrome cyan | `#22D3EE` | 255 | centre dot, unread dot, READY accents |
| deck top | `#131126` | 255 | bottom card gradient start |
| deck bottom | `#0B0918` | 255 | bottom card gradient end |
| deck rim | `#292541` | 255 | bottom card outline |
| well top | `#0A0816` | 255 | die well gradient start |
| well bottom | `#070610` | 255 | die well gradient end |
| well rim | `#2E2A49` | 255 | die well outline |
| roll a | `#9B5CF8` | 255 | roll control gradient 0 % |
| roll b | `#8547F0` | 255 | roll control gradient 55 % |
| roll c | `#6D34DF` | 255 | roll control gradient 100 % |
| roll glow | `#7C3AED` | 255 | soft shadow under the roll control |
| seat top | `#16142A` | 255 | seat card gradient start |
| seat bottom | `#0E0C1C` | 255 | seat card gradient end |
| chip fill | `#141227` | 255 | top bar chips |
| chip rim | `#2B2844` | 255 | top bar chips |
| icon ink | `#CFC9EE` | 255 | bottom bar icons |
| die front | `#EFEBF9` | 255 | die front face |
| die top | `#FDFBFF` | 255 | die top face |
| die side | `#B5AECB` | 255 | die side face |
| die pip | `#191532` | 255 | pips |
| blue | `#3B76F6` | 255 | player 2, Omar |
| green | `#22CE72` | 255 | player 3, Nada |
| red | `#FF4458` | 255 | player 1, You |
| yellow | `#FFC32E` | 255 | player 4, Karim |

Tints are computed, not stored: `mix(a, b, t)` is a straight per-channel lerp including alpha.

---

## 3. Layout

| part | x | y | w | h | radius |
| --- | --- | --- | --- | --- | --- |
| status bar text | 18 | 13 | - | - | - |
| back chip | 12 | 30 | 40 | 38 | 13 |
| title `LUDO` | centred at 180 | 49 | - | - | - |
| settings chip | 308 | 30 | 40 | 38 | 13 |
| seat top left | 12 | 78 | 162 | 58 | 18 |
| seat top right | 186 | 78 | 162 | 58 | 18 |
| board grid | 6 | 150 | 348 | 348 | - |
| board slab | 1.5 | 145.5 | 357 | 357 | 16 |
| seat bottom left | 12 | 512 | 162 | 58 | 18 |
| seat bottom right | 186 | 512 | 162 | 58 | 18 |
| bottom card | 12 | 584 | 336 | 146 | 26 |
| die well | 24 | 594 | 72 | 72 | 20 |
| roll control | 108 | 600 | 228 | 60 | 20 |
| die centre | 60 | 630 | 33 edge | - | - |
| bottom icons | 54, 138, 222, 306 | 698 | r 19 | - | - |
| unread dot | 54 | 722 | r 1.9 | - | - |
| home indicator | 130 | 748 | 100 | 3.4 | 1.7 |

Seat order: top row Omar (blue) then Nada (green); bottom row You (red) then Karim (yellow).
The active player's seat card is the only lit one.

---

## 4. Board

Draw order: slab, ribbon, track cells, home columns, yards, centre, start cells, safe cells,
pieces. There is **no rail and no line of any kind along the route**. The path is carried by the
separate cells, the band under them, and the distinct silhouettes.

### 4.1 Slab

- Outer glow: rounded rect at (x-3, y-2, w+6, w+10), r 20, `#A855F7`, blur 10, opacity 0.16.
- Drop shadow: (x, y+4, w, w), r 16, black, blur 8, opacity 0.55.
- Fill: (x, y, w, w), r 16, vertical gradient `#100E1E` to `#080612`.
- Outline: same rect, `#A855F7` at alpha 92, 1 dp.

### 4.2 The band under the route

Two passes over the 52 track cells, in this order:

1. Every track cell gets a square at (cx - 1.6, cy - 1.6, 26.4, 26.4) filled `#8086C2` at alpha 120.
   This is what joins neighbouring cells, and it is unbroken through the four diagonal corner
   steps of the loop.
2. Every track cell gets a square at (cx, cy, 23.2, 23.2) filled `#272B47`.

### 4.3 A track cell

- Gradient rounded rect, inset 1.9 from the cell, r 5.0, vertical `#4E5285` to `#383C66`.
- Outline on the same rect, `#A8AEE4` at alpha 92, 0.7 dp.
- Gloss line: from (x + 6.5, y + 3.0) to (x + 16.7, y + 3.0), i.e. inset 4.6 from both ends and
  1.1 from the top of the inset rect, `#D4DAFF` at alpha 90, 0.6 dp.

Gap between neighbouring track cells is therefore 3.8 dp of band, all the way round.

### 4.4 Safe cell

At (2,8), (6,2), (12,6), (8,12):

- Glow: rounded rect (x-1.2, y-1.2, 25.6, 25.6), r 7, `#E4DEFF`, blur 3.2, opacity 0.34.
- Tile: same inset 1.9, r 5.0, vertical `#F4F0FF` to `#D5CEEE`, outline white at alpha 245, 1.0 dp.
- Star: 4-point star, outer radius 7.6, inner radius 0.30 of that, centred at the cell centre.
  A black outline copy sits at +0.6 y (alpha 45), the filled `#191536` star sits on the centre.

### 4.5 Start cell

At blue (1,6), green (8,1), red (6,13), yellow (13,8):

- Glow: (x-2.8, y-2.8, 28.8, 28.8), r 9, the player colour, blur 3.8, opacity 0.36 when that
  player is active, 0.20 otherwise.
- Tile: gradient rect inset 1.4, r 5.6, vertical from `mix(colour, white, 0.26)` to
  `mix(colour, black, 0.14)`.
- Outline: inset 1.6, r 5.4, white at alpha 225, 1.7 dp.
- Arrow: one filled white triangle (alpha 245), **centred on the cell**, identical in all four.
  Apex 5.4 dp from the centre along the direction the pawn leaves the cell; base 2.7 dp behind
  the centre; half-width 3.9 dp. Directions, from the loop itself: blue right, green down,
  red up, yellow left.

### 4.6 Home column

Five cells per player, drawn as one bar, not five tiles:

| player | cells | orientation |
| --- | --- | --- |
| blue | (1..5, 7) | horizontal |
| green | (7, 1..5) | vertical |
| red | (7, 9..13) | vertical |
| yellow | (9..13, 7) | horizontal |

- Glow when active: (x-2.4, y-2.4, w+4.8, h+4.8), r 9, player colour, blur 5.2, opacity 0.38.
- Fill: r 6.4, gradient along the run, from `mix(colour, white, 0.18)` (active) or 0.04 (idle) to
  `mix(colour, #0B0A16, 0.18)` (active) or 0.34 (idle).
- Outline: player colour at alpha 230 active / 170 idle, 1.1 dp.
- Dividers: at each of the 4 internal cell boundaries, black at alpha 95, 0.8 dp, set in 2.6 dp
  from the long edges.
- **No marker at the end of the run.** The run simply stops on its last cell.

### 4.7 Yard

Six by six cells in each corner: blue TL, green TR, red BL, yellow BR.

- Glow when active: (x-2, y-2, w+4, h+4), r 18, player colour, blur 7, opacity 0.20.
- Fill: inset 1.1, r 7.0, `mix(#0C0A17, colour, 0.24)` active or 0.19 idle.
- Outline: same rect, player colour at alpha 175 active / 118 idle, 1.2 dp.
- Sockets: four, in a 2 x 2 cluster centred in the yard. Socket radius 15.4, gap between socket
  edges 9.0, so the cluster spans 70.6 and sits 34.3 in from the yard edge on each side.
  Each socket is a circle r 15.4, fill `#06050C` at alpha 190, outline player colour at alpha
  115 active / 78 idle, 0.9 dp.

### 4.8 Centre

A 3 x 3 cell box at cell (6,6), so (145.2, 289.2) sized 69.6.

- Plate: r 5, `#06050C`.
- Four wedges, each from one edge of the box to the box centre, filled `mix(colour, #0B0A16, 0.15)`:
  green on top, yellow on the right, red on the bottom, blue on the left. Each wedge is then
  outlined in `mix(colour, white, 0.40)` at alpha 225, 0.9 dp.
- Box outline: r 5, `#A855F7` at alpha 100, 1.0 dp.
- Centre rhombus: half-diagonal 10.4, fill `#0B0A18`, outline `#22D3EE` at alpha 210, 1.2 dp.
- Centre dot: r 2.2, `#22D3EE` at alpha 245.

### 4.9 Route data (must equal the app's own loop)

Track loop, 52 cells in playing order, (col, row) from the top-left of the grid:

```
(1,6) (2,6) (3,6) (4,6) (5,6) (6,5) (6,4) (6,3) (6,2) (6,1) (6,0) (7,0) (8,0)
(8,1) (8,2) (8,3) (8,4) (8,5) (9,6) (10,6) (11,6) (12,6) (13,6) (14,6) (14,7)
(14,8) (13,8) (12,8) (11,8) (10,8) (9,8) (8,9) (8,10) (8,11) (8,12) (8,13)
(8,14) (7,14) (6,14) (6,13) (6,12) (6,11) (6,10) (6,9) (5,8) (4,8) (3,8) (2,8)
(1,8) (0,8) (0,7) (0,6)
```

The loop steps diagonally at four places, between (5,6) and (6,5), (8,5) and (9,6), (9,8) and
(8,9), (6,9) and (5,8). The band must stay continuous across those four steps.

---

## 5. Chrome

### 5.1 Status bar and top bar

- Time `9:41`, 9.4 dp SemiBold, white at alpha 215, at (18, 13).
- Signal: four bars, widths 3.1, at x 288 + i * 4.6, heights 3.2, 4.6, 6.0, 7.4, white at 175.
- Wifi: three arcs r 2.9, 5.2, 7.4 about (317, 16.4) from -140 to -40 degrees, white at 175, plus
  a dot r 0.95 at (317, 14.9) at 195.
- Battery: rounded rect (330, 9, 15, 8) r 2.4, outline white 150, 0.8 dp; fill (331.6, 10.6, 9.4,
  4.8) r 1.4 at 190.
- Back chip: (12, 30, 40, 38) r 13, `#141227`, outline `#2B2844` 1.0 dp; chevron at (31.5, 49),
  half-height 5.5, half-width 3.7, `#E8E4FF`, 1.9 dp.
- Title `LUDO`, 21 dp Black, tracking 3.6, centred at (180, 49).
- Settings chip: (308, 30, 40, 38) r 13, same fill and outline; cog centred (328, 49), outer
  radius 8.6, eight teeth, `#C9C2FF`, hole `#141227`.

### 5.2 Seat card

- Glow when lit: (x-2, y-2, w+4, h+4), r 19, player colour, blur 5, opacity 0.30.
- Fill: r 18, vertical `#16142A` to `#0E0C1C`.
- Outline: player colour at alpha 225 lit / 58 idle, 1.6 / 1.0 dp.
- Avatar: disc r 19 at (x+29, centre), fill `#0C0A18`, ring player colour at alpha 215 lit / 120
  idle, 1.3 dp, glyph inside.
- Name: 13.6 dp ExtraBold at (x+55, centre-8), `#EFECF8` when lit else white at 235.
- Tag `P1`..`P4`: 7.8 dp Bold, immediately after the name plus 5 dp, player colour at alpha 195.
- Pips: four, spacing 13.6, from (x+57.5, centre+12). A pawn still in the yard is a 11.6 dp pawn
  drawn with its base at pip y + 5.6; a pawn out is a circle r 3.2, player colour at alpha 26 fill
  and 95 outline, 0.9 dp.
- `TURN` chip when lit: (x+w-52, y+7, 42, 15) r 7.5, fill player colour, label 7.3 dp Black
  `#120F1E`, tracking 0.5.

### 5.3 Bottom card

- Drop shadow: (x+1, y+4, w-2, h), r 26, black, blur 8, opacity 0.45.
- Fill: r 26, vertical `#131126` to `#0B0918`.
- Outline: `#292541`, 1.0 dp.
- Top hairline: white at alpha 18, 1.0 dp, from x+34 to x+w-34 at y+1.2.

Die well (24, 594, 72, 72) r 20:

- Fill: vertical `#0A0816` to `#070610`.
- Outline: `#2E2A49`, 1.0 dp.
- Inner top shadow: black at alpha 130, 1.0 dp, from x+9 to x+63 at y+1.

Roll control (108, 600, 228, 60) r 20:

- Glow: (x+2, y+6, w-4, h-2), r 20, `#7C3AED`, blur 7, opacity 0.42.
- Fill: vertical gradient, `#9B5CF8` at 0, `#8547F0` at 0.55, `#6D34DF` at 1.
- Outline: white at alpha 46, 1.0 dp.
- Top hairline: white at alpha 120, 1.0 dp, from x+22 to x+w-22 at y+1.3.
- `ROLL DICE`: 17 dp Black, white, tracking 1.1, centred at (x+w/2, y+22).
- `Your turn · 12s`: 9.2 dp Bold, white at alpha 205, centred at (x+w/2, y+43).
- Disabled state: overlay the same rounded rect in `#0A0814` at alpha 118. Use it while a roll is
  resolving and while a move plays.

Bottom icons, centred at y 698, radius 19, stroke 1.6, `#CFC9EE`: chat at x 54, smile at 138,
speaker at 222, trophy at 306. The unread dot (r 1.9, `#22D3EE` at 210) sits at (54, 722).

Home indicator: (130, 748, 100, 3.4) r 1.7, white at alpha 58.

---

## 6. The die

Size: front-face edge **33 dp**. Drawn as three planes, not a rounded square.

| part | geometry | colour |
| --- | --- | --- |
| depth | d = 0.36 * 33 = 11.88 | - |
| offset | tx = 0.62 d = 7.37, ty = -d = -11.88 | - |
| front face | rounded rect (x, y+d, 33, 33), r 3.3 | `#EFEBF9` |
| side face | polygon (x+33, y+d) (x+33+tx, y+d+ty) (x+33+tx, y+d+ty+33) (x+33, y+d+33) | `#B5AECB` |
| top face | polygon (x, y+d) (x+tx, y+d+ty) (x+33+tx, y+d+ty) (x+33, y+d) | `#FDFBFF` |
| front shading | (12,6,30) alpha 0 to 30 over the lower 55 %; black alpha 34 to 0 over the top 16 % | - |
| gloss | white 210 line at y+d+1 from 0.17 to 0.83 of the edge; white 150 line at x+1.1 from 0.17 to 0.83 | - |

Pips sit on the front face only, on a 3 x 3 grid with margin m = 0.28 * 33 = 9.24 and step
(33 - 2m) / 2 = 7.26. Pip radius 3.23, `#191532`, plus a white glint of radius 0.32 of the pip at
-0.26, -0.30 offset, alpha 80.

| face | grid points (col, row) |
| --- | --- |
| 1 | (1,1) |
| 2 | (0,0) (2,2) |
| 3 | (0,0) (1,1) (2,2) |
| 4 | (0,0) (2,0) (0,2) (2,2) |
| 5 | (0,0) (2,0) (1,1) (0,2) (2,2) |
| 6 | (0,0) (0,1) (0,2) (2,0) (2,1) (2,2) |

Contact shadow: ellipse under the base, radii (0.40 s, 0.115 s), black, blur 1.8, opacity 0.55.
The die is centred at (60, 630), so the well is 19.5 dp wider than the die on each side and the
die's own silhouette clears the well through a full turn.

**Roll motion:** one 360 degree turn about the die's own ink centre, 400 ms, no travel, no scale
change, no lift, no ghost copies. Rotation is 360 * easeOutCubic(p). Faces step through
1, 4, 2, 6, 5, 3 at p * 6 and switch to the landed face at p = 0.78, so the face is settled before
the die stops. The stop is dead: nothing bounces, nothing overshoots.

The value that moves a pawn is always the room's, through `LudoLogic.dieValue`. The faces above are
decoration.

---

## 7. The pawn

Ball head, pinched neck, gumdrop bell, dark self-coloured outline, no base disc. Everything is a
fraction of the piece height H.

| ratio | value | meaning |
| --- | --- | --- |
| head radius | 0.184 H | outer edge, circle centred 0.184 H below the top |
| body top | 0.300 H | where the bell starts |
| body bottom (fill) | 0.966 H | outer silhouette reaches 1.0 H |
| body half-width | 0.280 H | at the base |
| outline thickness | 0.038 H | the same two masks shrunk by this |

Bell profile, v = height below the top of the piece:

```
s  = clamp((v - 0.300) / 0.48, 0, 1)
hw = 0.280 * (0.50 + 0.50 * s^0.75)
k  = clamp((v - 0.86) / 0.14, 0, 1)
hw = hw * sqrt(1 - 0.28 * k^2)
```

That gives the gentle pinch at the neck and the full gumdrop at the base.

Outline colour: `base * (0.34, 0.27, 0.16) + (8, 3, 3)` per channel. It is a much darker shade of
the piece's own colour, never black.

Shading, light direction L = (0.46, -0.50, 0.73) normalised, H = normalise(L + (0,0,1)):

- Head, as a sphere: `shade = 0.30 + 0.80 * max(0, n·L)`, plus a glint
  `0.80 * max(0, n·H)^22`.
- Bell: `band = exp(-((t + 0.05)/0.55)^2)`, times `1 - 0.24*max(0,-t)` on the left edge, times
  `1 - 0.32*clamp((v-0.50)/0.50)` toward the base, plus `0.10*max(0,t)^3` as a rim on the right,
  where t = x / half-width in -1..1. Then `shade = 0.30 + 0.72 * band`.
- Colour: `rgb = base * shade`, then lifted toward white by `0.32 * shade^2`.

Shadow: ellipse on the ground, half-width 0.255 H, from -0.028 H to +0.050 H about the base line,
black at alpha 205 * strength (strength 0.62 at rest), blurred 0.028 H.

Lit glow: ellipse half-width 0.34 H, from -0.42 H to +0.06 H about the base, filled with the piece
colour at alpha 210 * lit, blurred 0.09 H. Use lit 0.34 for the active player's pieces on the
board, 0.06 for everyone else, and 0.7 of those values for pieces still in the yard.

Sizes and placement:

| piece | height | base sits at |
| --- | --- | --- |
| on the board | 18.2 dp | cell centre + 8.9 dp down |
| in a yard socket | 17.0 dp | socket centre + 8.3 dp down |
| seat pip | 11.6 dp | pip y + 5.6 dp down |

Sprite box is 1.30 H wide and 1.42 H tall, with the piece's base 0.37 H above the bottom of the
box, so the shadow and glow have room.

---

## 8. Motion

One vocabulary. No second set of springs.

| curve | formula |
| --- | --- |
| easeInOut | `t^2 * (3 - 2t)` |
| easeOutCubic | `1 - (1 - t)^3` |
| easeInCubic | `t^3` |
| backOut (s = 1.9) | `1 + (s+1)(t-1)^3 + s(t-1)^2` |
| hop arc | `lift = arc * sin(pi * f)^0.85` over each leg |
| landing squash | for `f > 0.86`, `scaleY = 1 - 0.13 * sin(pi * (f - 0.86) / 0.14)`, `scaleX` takes the width back |

### 8.1 In-game beats

| beat | timing | detail |
| --- | --- | --- |
| die roll | 400 ms | as in section 6; roll control disabled while it runs and while the move plays |
| pawn leaves the yard | 600 ms | one arc out of the socket, lift 0.62 cell, squash 0.12 over the last 12 % |
| hop, per cell | 300 ms | arc 0.43 cell, squash on landing, a landing flash on the cell it lands on |
| landing flash | 220 ms | soft rounded rect on the landed cell, mover's colour, alpha 0.55 to 0, drawn under the pawn |
| capture | 270 ms + 330 ms per leg | victim scales to 0.65 and fades to 0.25, rings at 0.08..0.42 cell in the mover's colour and 0.06..0.30 cell in white, then the legs |
| home column | same as a hop | each column cell flashes as the pawn passes it, plus a gold ring on arrival |
| legal-move marker | pops in over 280 ms with backOut, then breathes on a 1.35 s period | a white dot of radius 3.5 at the pawn's foot, dark hairline outline, no glow, no ring |
| auto-move, one legal pawn | 800 ms after the dot appears | the move plays with no tap |
| turn hand-over | 200 ms cross-fade | seat card and board emphasis together |

Every timer is a wall-clock start, so a backgrounded phone resumes at the right frame instead of
replaying.

### 8.2 Win sequence

Trigger is `state.winner >= 0`. The board keeps drawing until the sequence ends, then the card
takes over (`showResult` after 4640 ms).

| ms | beat |
| --- | --- |
| 0 | the five home column cells light in sequence: 110 ms stagger, 350 ms each, ease out |
| 340 | two rings out of the landing cell, 0.4 to 1.8 cell, 440 ms |
| 340 | centre rings: winner colour 4.9 cell, violet 3.6 cell, ease out cubic, 1400 ms, fade `(1-u)^1.4` |
| 340 | motes: 16 in the winner's yard, rise 1.75 cell, sin fade, 1060 ms, seeded `Random(5)` |
| 300 | the four finished pawns bounce 0.27 cell, 300 ms each, 90 ms stagger |
| 1090 | board scrim, 0 to 96 of 255, over 500 ms |
| 1090 | the card rises with the existing enter spring, 1150 ms |
| 2240 | card at rest, the play-again glow breathes on a 1960 ms period |
| 4640 | result is live |

The fourth pawn lands in the centre cell, which is where the rule puts it (`HOME`), and the column
lighting stays as the path it walked. The four finished pawns fan in the centre with the stack
offset the board already draws: 0.14 cell step, 0.16 shrink.

### 8.3 The result card

Fractions of screen width unless noted.

| part | value |
| --- | --- |
| card | width 0.89, height 0.428 of screen height, centred, top at 0.549 |
| radius | 0.072, 1.2 stroke of `#A855F7` at 43 % |
| title | `GAME OVER`, 0.024, tracking 2.6 |
| trophy | 0.042, winner colour |
| headline | `YOU WIN`, 0.094, tracking 1.6 |
| subtitle | `All four pawns home`, 0.028 |
| rows | 4 at 0.081 spacing: rank, colour disc, name, score |
| CTA | 0.128 tall, the roll control's violet gradient, label 0.041 |

---

## 9. What must not change

1. `LudoLogic.kt` in full: geometry, `legalFor`, `blocked`, `captured`, `move`, `replay`, `merge`,
   `encode`, `decode`, `ranking`, `points`.
2. The move log format and the stamp rule. No new field, no new node.
3. The die's authority: the value that moves a pawn is `room.dieV` through `LudoLogic.dieValue`.
4. The `submitting` guard on the play path and the pass rule. Animation never holds a write back.
5. Seats not in the match stay empty; two and three player rooms must look right.
6. Board rotation: every position goes through `turned()`. Rings, motes and flashes are drawn in
   board space so they turn with it.
7. One Canvas. The hop loop already recomposes at 16 ms; the celebration adds to the same draw
   call, no composable per frame.
8. Rejoining mid game does not animate the backlog, and a phone that slept through the win lands
   on the end state instead of replaying 4.6 s.

## 10. Where it hooks

| file | what |
| --- | --- |
| `games/ludo/LudoGame.kt` `Board()` (281) | board art and the hop engine, per-cell beat, flashes, capture pre-beat |
| `games/ludo/LudoGame.kt` `Die()` (754) | the axonometric die and the 400 ms roll; move the tumble inside so `Screen` and `Solo` cannot drift |
| `games/ludo/LudoGame.kt` `Screen()` (834) | turn flow, and the result branch at 950 becomes the card after the sequence |
| `games/ludo/LudoGame.kt` `Solo()` (1059) | same `Board` and `Die`, inherits everything |
| `ui/Motion.kt` | reuse `Springs`, haptics, punch and stagger |
| `ui/Victory.kt` | untouched; Ludo stops calling `Victory("tokens")` |
| `Txt.kt` | `game_over`, `you_win`, `all_home`, `play_again`, both languages, mirrored for Arabic |

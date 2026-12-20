\# Nokia Snake Game (Java Swing)



A retro-inspired \*\*Nokia Snake\*\* desktop mini game built with \*\*Java Swing\*\* in \*\*Eclipse IDE\*\*. Features classic grid movement, multiple switchable color themes, persistent high scores, pulsing food animations, and particle effects.



\## Features



\- \*\*4 Switchable Color Themes\*\* (`C` key): Classic Olive, Midnight Neon, Amber Retro, and Ice Blue

\- \*\*Persistent High Score \& Theme\*\*: Automatically saved using Java `Preferences`

\- \*\*4 Speed Levels\*\* (`1`–`4` keys) with score multipliers

\- \*\*Input Queuing\*\*: Prevents accidental 180° self-collisions on rapid key presses

\- \*\*Polish \& Effects\*\*: Pulsing food animation, burst particles on eating, and clean overlay cards for Start, Pause, and Game Over

\- \*\*Sound Toggle\*\*: Mute/unmute retro system beep feedback (`M` key)



\## Controls



| Key | Action |

| :--- | :--- |

| `Arrow Keys` / `WASD` | Move Snake |

| `Space` / `P` | Start / Pause / Resume |

| `C` | Cycle Color Themes (Olive, Neon, Amber, Ice) |

| `1` – `4` | Change Speed Level |

| `M` | Mute / Unmute Sound |

| `R` | Restart Game |



\## Project Structure



```text

NokiaSnake/

├── src/

│   └── nokiasnake/

│       ├── Main.java         # Application entry point \& JFrame window setup

│       └── SnakePanel.java   # Game loop, input handling, rendering \& state

└── README.md


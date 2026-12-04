# Bitboard Othello Engine & AI

A high-performance (?) **Othello (Reversi)** game engine, tournament-ready AI player, and interactive **JavaFX GUI** built in **Java 21**.

The engine represents the 8×8 board using **64-bit bitboards** for $O(1)$ bitwise move generation and stone flipping, paired with an **Iterative Deepening Negamax** search engine optimized for strict per-move time budgets.
## Academic Integrity & License!!!!!

This project was developed as part of the **Programmierpraktikum** course at **Ludwig-Maximilians-Universität München (LMU)** during the Winter Semester 2026/27.

**All Rights Reserved.** This repository is published strictly for portfolio and educational showcase purposes. If you are currently taking this course, please adhere to your university's academic integrity guidelines and do not copy or submit any part of this code as your own work:))

---

## Key Features

### Bitboard Game Engine (`Bitboards`, `BitboardOthello`)
- **64-Bit Board Representation:** Encodes black and white stone positions as `long` bitmasks, enabling fast bitwise operations instead of array iteration.
- **Bitwise Move Generation & Flipping:** Computes legal moves across all 8 directions simultaneously using bit-shifts and edge masks (`NOT_A_FILE`, `NOT_H_FILE`).
- **Fast Rollouts:** Lightweight board copying (`BitboardOthello`) with zero object overhead during deep tree traversal.

### Game AI (`MinimaxOthelloPlayer`, `Search`, `TranspositionTable`, `Evaluator`)
- **Iterative Deepening with Strict Time Management:** Progressively deepens search under nanosecond timeout checks (`System.nanoTime()`), guaranteeing a valid best move before the move clock expires.
- **Negamax with Alpha-Beta Pruning & Principal Variation Search (PVS):** Eliminates suboptimal branches early and uses zero-window searches on non-PV nodes to maximize cutoffs.
- **Custom Transposition Table (`TranspositionTable`):** Fixed-size hash table using Fibonacci/Murmur-style 64-bit mixing to store exact scores, lower/upper bounds (`EXACT`, `LOWER_BOUND`, `UPPER_BOUND`), search depth, and best moves.
- **Multi-Stage Move Ordering:** Prioritizes TT hash moves, corner captures, positional square weights, and avoids X-squares/C-squares adjacent to empty corners.
- **Phase-Aware Heuristic Evaluation (`Evaluator`):** Combines static positional weights, mobility (legal move differential), corner/edge stability, frontier stone penalties, and parity/disc-count scaling in the endgame.

### Interactive JavaFX GUI (`OthelloGUI`, `AppLauncher`)
- **Human vs. AI Gameplay:** Play directly against the `MinimaxOthelloPlayer` with instant visual feedback.
- **Move Hints & Live Score Tracking:** Optional toggle to highlight legal moves on the board alongside real-time disc counts and game-over summaries.

---
---

## Project Structure

```text
src/main/java/de/lmu/bio/ifi/
├── Bitboards.java             # 64-bit bitwise move generation, flipping & popcount helpers
├── BitboardOthello.java       # Lightweight bitboard state & game rules implementation
├── Evaluator.java             # Phase-dependent positional, mobility & stability heuristics
├── Transpositionable.java     # Hash table caching & best-move hints for search states
├── Search.java                # Iterative deepening Negamax, Alpha-Beta, PVS & move ordering
├── MinimaxOthelloPlayer.java  # Tournament AI player interface & time-budget controller
├── OthelloGame.java           # Standard game model & state management
├── Game.java                  # Core game interface & rule definitions
├── Disc.java                  # Board piece & player color representation
├── GameStatus.java            # Match state & win/draw status tracking
├── GameController.java        # Turn flow, move validation & AI/human game loop coordination
├── OthelloGUI.java            # Interactive JavaFX user interface
├── Arena.java                 # Automated head-to-head AI evaluation & benchmarking harness
├── Runner.java                # CLI match runner & simulation entry point (removed)
└── AppLauncher.java           # JavaFX GUI application entry point

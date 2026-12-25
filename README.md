# TRONKONG LIMBO DEMO

An offline Android Limbo simulator. It does not open TronKong or any other website and does not place real-money bets.

## Features

- Local, randomly generated demo seed with a SHA-256 commitment; results are derived from HMAC-SHA256 and the global bet nonce.
- $100 demo bankroll, recharged to $100 if depleted.
- Ten-stage strategy: `1, 1, 1, 1, 2, 2, 4, 4, 8, 8`; the base stake is 0.5% of the balance at the start of each cycle.
- Optional take-profit and stop-loss balance thresholds. A bet is skipped when losing its full stake would cross the stop-loss.
- Automatic demo betting can be stopped at any time. It only operates on the app's simulated balance.
- Persistent bet history with nonce, stage, timestamp, wager, target, result, profit/loss, and resulting balance.
- Line and candlestick balance charts, selectable windows (`1`, `5`, `15`, `50`, `100`, `500`, `1500`, `3000`, `All`) and horizontal dragging to inspect earlier bets.
- Persian/English labels and dark/light themes.
- Five-second MECANOLIK animated splash, right-side slide-out navigation, and settings screen.
- User-configurable strategy length (1-50 stages) with per-stage stake percentages based on the cycle base stake.

## Build on GitHub Actions

The workflow is in `.github/workflows/build.yml`. Upload the project files to the repository, open **Actions**, run **Build TronKongBot APK**, then download the `TronKongBot-APK` artifact from the completed run.

The application ID remains `com.tronkong.bot`. An APK signed with a different key from an installed copy cannot update that installation in place.

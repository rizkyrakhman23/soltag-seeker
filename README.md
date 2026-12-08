# SolTag — Real-World Price-Tag OCR, GPS NFC Split-Pay & On-Chain X-Ray for Solana Seeker

[![Download APK](https://img.shields.io/badge/Download_APK-GitHub_Releases-14F195?style=for-the-badge)](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
[![Data by CoinGecko API](https://img.shields.io/badge/Data_by-CoinGecko_API-8DC63F?style=for-the-badge)](https://www.coingecko.com/en/api)
[![Solana Mobile Seeker](https://img.shields.io/badge/Solana_Mobile-Seeker_Connect_0.2.0-9945FF?style=for-the-badge)](https://docs.solanamobile.com/)

> Built from scratch on the official **`npx solana-mobile@latest create -t kotlin-compose-minimal`** template (`com.soltag_seeker`, **Seeker Connect 0.2.0**) for **The "Long Tail" Hackathon (Superteam Earn × CoinGecko API — Track: Seeker Mobile Apps)**.

- **Installable Universal Android APK (API 26–37, ARM64 / ARMv7 / x86_64):** [Download Latest `SolTag-v1.0.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
- **Attribution:** **Data by CoinGecko API** — visible on every screen, widget, and signed receipt.
- **Zero Leaked Keys:** Works immediately out-of-the-box via public CoinGecko & GeckoTerminal endpoints; optional BYO proxy/Analyst key stays strictly in local `SharedPreferences` (see `proxy/cloudflare-worker.js`).

---

## Why SolTag Only Makes Sense on a Phone (5 Hardware Capabilities Combined)

1. **📸 Live Camera Price-Tag & Receipt OCR (`TagLens` — CameraX + On-Device ML Kit Text Recognition):**
   - Point your Seeker camera at **any physical price tag, cafe menu, or supermarket receipt** (`Rp 45.000`, `$120.50`, `¥1,800`, `€14,50`, `S$9.50`).
   - On-device ML Kit OCR reads the fiat price in real time and translates it via **live CoinGecko multi-fiat rates** into **`SOL`**, **`USDC`**, **`JUP`**, AND **Solana Tokenized Stocks (`NVDAx` NVIDIA xStock & `TSLAx` Tesla xStock)** — e.g., seeing instantly how many shares of NVIDIA your coffee costs!
   - Simultaneously detects **Solana QR codes** to jump directly into On-Chain X-Ray.
2. **📍 GPS Auto-Currency + Multi-Friend NFC Split-Pay (`NFC Split` — Location + Geocoder + NFC NDEF + ZXing):**
   - Automatically detects your country currency (`IDR`, `USD`, `SGD`, `JPY`, `EUR`, `GBP`) via **Android Location / Geocoder** (with clean Device Locale fallback).
   - Splits the scanned receipt across **`1x`–`5x` friends**, generates a crisp **Solana Pay QR**, arms real **Android NFC NDEF Write & Read**, and signs a verifiable split receipt via **Seeker Connect (`signMessages`)**.
3. **🛡️ On-Chain Mint/Freeze Authority X-Ray + 24h OHLCV Sparkline + Android Share Sheet (`X-Ray`):**
   - Queries **Solana Mainnet RPC (`getAccountInfo` jsonParsed)** to verify whether **Mint Authority** and **Freeze Authority** are `Revoked (Safe)` or `ACTIVE`, paired with live **24h hourly OHLCV Sparklines** from GeckoTerminal and **Android Heads-Up Push Alerts**.
   - Registered as a native **Android Share Sheet (`ACTION_SEND` `text/plain`)** target — tap **Share → SolTag** on any Solscan/DexScreener link in X, Telegram, or WhatsApp for instant X-Ray.
4. **🧩 Native 4×2 Android Home-Screen Widget (`SolTagWidgetProvider`):**
   - Shows live CoinGecko **`SOL`**, **`NVDAx`**, and **`JUP`** prices right on your Seeker home screen with 1-tap **Scan Tag** and **NFC Split** launchers.
5. **🔐 Seeker Connect 0.2.0 + `SKR` / `SGT` Holder Perks (`Wallet`):**
   - Built on the official `kotlin-compose-minimal` `SeekerConnect` stack (`SeekerConnectButton`, `SeekerConnectDialogs`, `MwaSeekerLink`), with Devnet SOL balance, cryptographic Base58 proof signing, and Mainnet `SKR` / `SGT` perk detection.

---

## How CoinGecko API is used

- **Multi-Fiat Spot Prices (`IDR`, `USD`, `SGD`, `JPY`, `EUR`, `GBP`):** `https://api.coingecko.com/api/v3/simple/price?ids=solana,usd-coin,jupiter-exchange-solana,bonk,dogwifcoin&vs_currencies=usd,idr,sgd,jpy,eur,gbp&include_24hr_change=true`
- **Tokenized Stocks (`NVDAx`, `TSLAx`) On-Chain Prices:** `https://api.geckoterminal.com/api/v2/simple/networks/solana/token_price/{mints}`
- **Token Security & Top Pools:** `https://api.geckoterminal.com/api/v2/networks/solana/tokens/{mint}?include=top_pools`
- **24h Hourly OHLCV Sparkline:** `https://api.geckoterminal.com/api/v2/networks/solana/pools/{pool}/ohlcv/hour?aggregate=1&limit=24`
- **Trending Long-Tail Pools:** `https://api.geckoterminal.com/api/v2/networks/solana/trending_pools?page=1`

---

## How Solana Mobile is used

- Scaffolded directly from **`npx solana-mobile@latest create soltag-seeker -t kotlin-compose-minimal`** (Commit #1 `81a9217`), preserving **Seeker Connect 0.2.0**, Gradle 9.7.1, AGP 9.3.2, Kotlin 2.4.10, and JDK 21.
- Supports real `connect`, `signMessages`, `disconnect`, and session `restore` with **Seeker Connect**, **Phantom Android**, and **Solana Fake Wallet**, plus Mainnet RPC `getAccountInfo` (Mint/Freeze Authority), `getTokenAccountsByOwner` (`SKR` / `SGT`), and `publishing/dapp-store-config.example.yaml`.

---

## Build & Unit Tests

```bash
git clone https://github.com/rizkyrakhman23/soltag-seeker.git
cd soltag-seeker
./gradlew testDebugUnitTest assembleDebug
```

Runs deterministic JUnit 4 tests (`SolTagEngineTest.kt`) covering multi-currency OCR extraction (`IDR`, `USD`, `JPY`, `EUR`, `SGD`), live CoinGecko purchasing power & split math (`SOL` + `NVDAx`), Share-Sheet URL mint parsing, on-chain Mint/Freeze Authority penalties, and Solana Pay URI round-trips.

## Privacy
SolTag processes camera OCR frames strictly on-device via ML Kit and never transmits images or private keys to any server.

## License
MIT — Copyright (c) 2026 Rizky Suhamdi Rakhman. See [LICENSE](LICENSE).

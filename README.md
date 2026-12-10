# SolTag — Every Price. Every Rail. One Tap.

[![Download APK](https://img.shields.io/badge/Download_APK-SolTag_v3.1-14F195?style=for-the-badge)](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
[![Live Proxy](https://img.shields.io/badge/Analyst_Proxy-LIVE_%2Fhealth-38BDF8?style=for-the-badge)](https://soltag-proxy.indo-otoai.workers.dev/health)
[![Data by CoinGecko API](https://img.shields.io/badge/Data_by-CoinGecko_API-8DC63F?style=for-the-badge)](https://www.coingecko.com/en/api)
[![Solana Mobile Seeker](https://img.shields.io/badge/Solana_Mobile-Seeker_Connect_0.2.0-9945FF?style=for-the-badge)](https://docs.solanamobile.com/)

> **End-to-End Long-Tail Execution Guard for Real-World Solana Payments.**  
> Native Android Kotlin + Jetpack Compose app scaffolded from **`npx solana-mobile@latest create -t kotlin-compose-minimal`** (`com.soltag_seeker`, **Seeker Connect 0.2.0 / MWA 2.0**) for **The "Long Tail" Hackathon (Superteam Earn × CoinGecko API — Track: Seeker Mobile Apps)**.

- **Universal Installable APK (API 26–37 • ARM64 / ARMv7 / x86_64):** [Download Latest `SolTag-v3.1.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
- **Verified End-to-End Wallet Flow:** Tested live with Solana **Fake Wallet** on **both** a physical Android 11 ARM phone (*Infinix Hot 11 NFC*) and an Android 12 x86_64 emulator (*MuMu Player*).
- **Zero API Keys in APK or Git:** All CoinGecko Analyst Pro endpoints route through our stateless Cloudflare Worker proxy ([`https://soltag-proxy.indo-otoai.workers.dev/health`](https://soltag-proxy.indo-otoai.workers.dev/health)) with automatic 4-second circuit-breaker fallback (`"keyExposedToClient": false`).
- **Attribution:** **Data by CoinGecko API** — clickable attribution pill across every tab, Token X-Ray sheet, 4×2 Home-Screen Widget, and signed receipt.
- **Privacy & dApp Store Ready:** Zero seed phrases, zero external Web2 store ads, 100% on-device OCR/QR/NFC, full [Privacy Policy (`PRIVACY.md`)](PRIVACY.md), and [`publishing/dapp-store-config.example.yaml`](publishing/dapp-store-config.example.yaml).

---

## Core Loop: Scan → Guard (CoinGecko Pro + Jupiter DEX) → Execute On-Chain

1. **SCAN (`TagLens` — CameraX + On-Device ML Kit OCR & QR):**
   - Point your phone at any physical receipt, price tag, **Solana Pay QR (SOL or SPL Token, Exact or Open Amount)**, or **Solana Token Mint QR** (or pick any price screenshot locally).
   - Instantly converts the fiat price across **26 CoinGecko-verified currencies + Gold (`XAU`)** into **`SOL`**, **`USDC`**, **`JUP`**, **`BONK`**, **Solana Tokenized Stocks (`NVDAx`, `TSLAx`)**, or **ANY audited Long-Tail Solana token**.
2. **GUARD (`X-Ray` + Active Pre-Sign Execution Guard):**
   - Audit ANY of CoinGecko's **51M+ Solana on-chain tokens** for **GT Trust Score (`/100`)**, **Total Holders**, **Top-10 Holder Concentration (`%`)**, **Honeypot Signal**, **24h Hourly OHLCV Sparkline**, and **Mainnet RPC Mint & Freeze Authorities**.
   - In **`Pay / QR`**, SolTag compares **CoinGecko's fair market spot value against a live Jupiter DEX quote (`lite-api.jup.ag/swap/v1/quote`)** and runs an **Active Execution Guard**: if a Long-Tail token is flagged as a honeypot, has low safety score, thin liquidity, or >3% Jupiter price impact, signing is **gated behind an explicit high-risk acknowledgment** before MWA opens!
3. **EXECUTE (`Pay / QR`, `Lend` & `Wallet` — MWA 2.0 / Seeker Connect):**
   - **Real SPL Token / Token-2022 Transfers (`CreateIdempotent` ATA + `TransferChecked`):** Pure-math Ed25519 off-curve PDA derivation (verified byte-exact on live Solana Mainnet) builds real SPL transfers for `USDC`, `JUP`, `BONK`, `NVDAx`, or ANY audited Long-Tail mint — plus **Atomic 2-Leg SOL Transfer** (`Bill -> Merchant` + `Tip -> Server`) and self-custodial RFC-8032 Ed25519 **Digital Cash Tip Pass / Pay Pass QR**.
   - **Live Long-Tail SPL Portfolio (`Wallet`):** Reads real SPL & Token-2022 token accounts (`getTokenAccountsByOwner`) and values up to 30 holdings in one batch via **CoinGecko Onchain Pro `/tokens/multi/{mints}`** — tap **`X-Ray`** or **`Pay`** on any holding (includes 1-tap Read-Only Mainnet Watch for instant judge verification).
   - **CoinGecko Oracle P2P Lending (`Lend`):** P2P installment agreements (`SOLTAG-LOAN` QR) track live **FX Drift (`%`)** since contract creation with toggleable **`CoinGecko Fiat-Peg`** vs **`Fixed Entry SOL`** repayment modes and 1-tap full payoff (`LUNAS`).
   - **Persistent On-Device Transaction History (`Recent Activity`):** Logs every SPL transfer, SOL transfer, funded pass, loan payment, and signed receipt locally with Privacy Eye masking (`••••••`) and 1-tap **Solscan Devnet ↗** verification.
   - **Optional 2-Layer 6-Digit PIN (Default `OFF`) & Native 4×2 Home Widget:** Zero friction and zero nag popups on launch; opt-in salted SHA-256 Step-Up PIN in Settings, Dark/Light/Auto theme, and 16 languages (incl. native RTL Arabic).

---

## For Judges — Try SolTag in 30 Seconds

Install [`SolTag-v3.1.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest) alongside [Solana Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases) (or Phantom / Solflare / Seeker Seed Vault), then point the **TagLens** camera at any real Solana QR or neutral sample receipt below:

1. **Scan Card #1 or #2 (`Solana Pay SOL` or `10 USDC SPL QR`):** Jumps directly to `Pay / QR`, auto-loads the scanned recipient + exact SPL token & amount via CoinGecko Onchain Pro + live **CoinGecko Spot vs Jupiter DEX** spread + **Active Execution Guard**.
2. **Scan Card #3 or #4 (`JUP` or `NVDAx` Mainnet Mint):** Opens **CoinGecko Analyst X-Ray** (`GT Score`, `Holders`, `Top-10%`, `Mint/Freeze`, `24h OHLCV`) → tap **`Use in Pay / QR`** to execute a real **`SPL TransferChecked`** or generate a Long-Tail Solana Pay QR!
3. **Inspect Live Long-Tail SPL Portfolio (`Wallet`):** Connect Fake Wallet (or tap **`Mainnet`** read-only watch) to see real RPC `getTokenAccountsByOwner` + batch CoinGecko Onchain Pro valuation with 1-tap `X-Ray` & `Pay`.
4. **Hardware Easter Eggs:** Shake your phone on `TagLens` for the **Long Tail Reality Check** + `1080×1350` Share Card, tilt your phone on `Wallet` for the **Holographic Titanium Metal Card**, or **Long-Press `Data by CoinGecko API`** to run a live zero-key proxy health check!

![SolTag — For Judges: 30-Second Real Solana Test Sheet](docs/judge-test-sheet.png)

---

## How CoinGecko API is Used

All market and on-chain endpoints route through our stateless **Cloudflare Worker Proxy** (`https://soltag-proxy.indo-otoai.workers.dev`, source in [`proxy/cloudflare-worker.js`](proxy/cloudflare-worker.js)) using our **CoinGecko Analyst Pro** key stored strictly as an encrypted Cloudflare Secret (`CG_PRO_API_KEY`), with a fast 4-second circuit-breaker fallback to public endpoints if a mobile ISP restricts `workers.dev`:

| Feature in SolTag | Proxy Route → CoinGecko Pro Upstream Endpoint | Data Powering the UI |
| :--- | :--- | :--- |
| **26 Currencies + Gold `XAU` Spot Rates** | `/simple/price` → `pro-api.coingecko.com/api/v3/simple/price` | Live multi-fiat conversion + Gold `XAU` parity + 24h changes for `SOL, USDC, JUP, BONK, WIF` |
| **Tokenized Stocks (`xStocks`)** | `/onchain/simple/networks/solana/token_price/{mints}` | Live Solana `NVDAx` & `TSLAx` pricing in TagLens, Pay/QR, & 4×2 Home Widget |
| **Token Audit & Top DEX Pools** | `/onchain/networks/solana/tokens/{mint}?include=top_pools` | Live price, pool liquidity, 24h volume, 24h change & top Raydium/Orca/Meteora pools |
| **Exclusive Analyst Security & Holders** | `/onchain/networks/solana/tokens/{mint}/info` | **GT Trust Score (`/100`)**, **Total Holders**, **Top-10 Concentration (`%`)**, **Honeypot Signal**, & **Verified** badge |
| **Batch Long-Tail SPL Portfolio** | `/onchain/networks/solana/tokens/multi/{mints}` | 1-request valuation & liquidity check across up to 30 real wallet SPL & Token-2022 holdings |
| **24h Hourly OHLCV & Trending Pools** | `/onchain/networks/solana/pools/{pool}/ohlcv/hour` & `/onchain/networks/solana/trending_pools` | 24-hour candlestick sparkline chart + live long-tail Solana radar & push alerts |

- **Verify Proxy Health Live:** [`https://soltag-proxy.indo-otoai.workers.dev/health`](https://soltag-proxy.indo-otoai.workers.dev/health) → `"upstream": "coingecko-analyst-pro"`, `"keyExposedToClient": false`.
- **Attribution:** Clickable **`Data by CoinGecko API`** badge across every screen, X-Ray sheet, Home Widget, and share card.

---

## How Solana Mobile is Used

- **Official Template Foundation:** Scaffolded directly from **`npx solana-mobile@latest create soltag-seeker -t kotlin-compose-minimal`** (Commit #1 `81a9217`), preserving **Seeker Connect 0.2.0**, Gradle 9.7.1, AGP 9.3.2, Kotlin 2.4.10, and JDK 21.
- **MWA 2.0 / Seeker Connect:** Full `connect`, `restore`, `signMessages`, `signAndSendTransactions`, and `disconnect` flow verified with **Solana Fake Wallet** on Android 11 ARM & Android 12 x86_64 Emulator.
- **Native Hardware Stack:** CameraX + ML Kit OCR/Barcode, NFC `ReaderMode` (NDEF Read/Write), Location/Telephony currency detection, Accelerometer (Shake & Tilt), Haptics, Android Share Sheet, Push Notifications, and 4×2 Home-Screen Widget.
- **Seeker Perks & dApp Store Readiness:** Mainnet `SKR` & **Seeker Genesis Token (`SGT`)** checks, [`PRIVACY.md`](PRIVACY.md), and [`publishing/dapp-store-config.example.yaml`](publishing/dapp-store-config.example.yaml).

---

## Screenshots & Demo Video

- **Demo Video (< 3 minutes):** *(To be attached prior to submission)*
- **Screenshots:** *(4 clean device screenshots to be attached prior to submission)*

---

## Setup, `.env.example` & 19 Deterministic Unit Tests

See [`.env.example`](.env.example). **Never commit real keys or bundle API keys into the APK.**

```bash
git clone https://github.com/rizkyrakhman23/soltag-seeker.git
cd soltag-seeker
./gradlew testDebugUnitTest assembleDebug
```

[`SolTagEngineTest.kt`](app/src/test/java/com/soltag_seeker/SolTagEngineTest.kt) runs **19 deterministic JUnit 4 test suites** covering OCR extraction, 16 languages (incl. RTL Arabic), 26 currencies + Gold `XAU`, anti-double-tax math, **Mainnet-verified Solana ATA PDA derivation & SPL `TransferChecked` wire serialization**, **Active Long-Tail Execution Guard**, RFC-8032 Ed25519 Test Vector #1, Atomic 2-Leg Solana wire serialization, P2P Social Lending + **CoinGecko Oracle Live FX Drift**, Dark/Light/Auto themes, CoinGecko Analyst `/info`, `/tokens/multi`, & Proxy `/health` JSON parsers, salted SHA-256 6-Digit PIN, Transaction History persistence, Exact & Open-Amount Long-Tail SPL Solana Pay URIs, and **Live Jupiter DEX Quote vs CoinGecko Spread** calculations.

---

## Privacy & License

- **Privacy Policy:** [`PRIVACY.md`](PRIVACY.md)
- **License:** MIT — Copyright (c) 2026 Rizky Suhamdi Rakhman. See [`LICENSE`](LICENSE).

# SolTag — Every Price. Every Rail. One Tap.

[![Download APK](https://img.shields.io/badge/Download_APK-SolTag_v3.3-14F195?style=for-the-badge)](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
[![Watch Demo](https://img.shields.io/badge/Watch_Demo-1m_59s_1080p-FB7185?style=for-the-badge&logo=youtube&logoColor=white)](https://youtu.be/2N8_2CB9nv4)
[![Live Proxy](https://img.shields.io/badge/Analyst_Proxy-LIVE_%2Fhealth-38BDF8?style=for-the-badge)](https://soltag-proxy.indo-otoai.workers.dev/health)
[![Data by CoinGecko API](https://img.shields.io/badge/Data_by-CoinGecko_API-8DC63F?style=for-the-badge)](https://www.coingecko.com/en/api)
[![Solana Mobile Seeker](https://img.shields.io/badge/Solana_Mobile-Seeker_Connect_0.2.0-9945FF?style=for-the-badge)](https://docs.solanamobile.com/)

> **The Daily Money Super-App for Solana Seeker — One Native Kotlin App Replacing 5 Single-Use Utilities.**  
> Built natively in **Kotlin + Jetpack Compose** from **`npx solana-mobile@latest create -t kotlin-compose-minimal`** (`com.soltag_seeker`, **Seeker Connect 0.2.0 / MWA 2.0**) for **The "Long Tail" Hackathon (Superteam Earn × CoinGecko API — Track: Seeker Mobile Apps)**.

- **Universal Installable APK (API 26–37 • ARM64 / ARMv7 / x86_64):** [Download Latest `SolTag-v3.3.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
- **Verified End-to-End Wallet Flow:** Tested live with Solana **Fake Wallet** on **both** a physical Android 11 ARM device (*Infinix Hot 11 NFC*) and an Android 12 x86_64 emulator (*MuMu Player*).
- **Zero API Keys in APK or Git:** All 6 CoinGecko Analyst Pro endpoint families route through our stateless Cloudflare Worker proxy ([`https://soltag-proxy.indo-otoai.workers.dev/health`](https://soltag-proxy.indo-otoai.workers.dev/health)) with automatic 4-second circuit-breaker fallback (`"keyExposedToClient": false`).
- **Full Attribution & Traffic Bridges:** Clickable **`Data by CoinGecko API`** badge across every screen, direct **`GeckoTerminal`** live chart launch per token, and safety-gated **`Swap on Jupiter`** links.
- **Privacy & dApp Store Ready:** Zero seed phrases, zero third-party Web2 store ads, 100% on-device OCR/QR/NFC, full [Privacy Policy (`PRIVACY.md`)](PRIVACY.md), and [`publishing/dapp-store-config.example.yaml`](publishing/dapp-store-config.example.yaml).

---

## Real On-Device Screenshots (`SolTag v3.2 / v3.3`)

| 1. TagLens Live OCR & Spot Pulse | 2. Pay/QR + Mid-Market FX Guard | 3. Active Execution Guard (LOCKED) | 4. Mainnet 25-SPL Batch Portfolio |
| :---: | :---: | :---: | :---: |
| ![TagLens Live OCR](docs/screenshots/01_taglens_live_pulse.jpg) | ![Pay QR & Seeker Connect](docs/screenshots/02_pay_qr_split_tip.jpg) | ![X-Ray Honeypot Locked](docs/screenshots/03_xray_guard_locked.jpg) | ![Mainnet 25-SPL Batch Portfolio](docs/screenshots/04_mainnet_spl_portfolio.png) |

---

## Why Direct-to-Trading Apps Fail — SolTag's 4-Stage Everyday Funnel

Most crypto mobile apps pitch *"trade 51 million memecoins"* on screen one — and **95% of mainstream users reject or uninstall them within a week**. Real consumer fintech giants (Revolut, Grab, Alipay) win by solving **everyday money friction first**, then gently converting daily users into safe on-chain finance:

```text
Stage 1 — Everyday Money Utility (Zero Crypto Intimidation)
  Point TagLens at any receipt/price tag (26 global currencies + Gold XAU),
  split dinner with local tipping etiquette, tip servers directly (0% cut),
  or set up a clean P2P installment loan with friends via QR.
        │
        ▼
Stage 2 — Passive Asset Literacy (Powered by CoinGecko Spot & RWA)
  Right underneath a Rp 75,000 coffee or $24 bill, users naturally see live
  CoinGecko parity in SOL, USDC, JUP, NVIDIA xStock (NVDAx), Tesla (TSLAx),
  and Gold (XAU) — making Solana assets tangible in everyday life.
        │
        ▼
Stage 3 — Safe First On-Chain Action (Active Execution Guard + Jupiter + GeckoTerminal)
  Before signing or swapping any of Solana's 51M+ Long-Tail tokens, SolTag checks
  CoinGecko Spot vs Jupiter DEX spread, GT Trust Score, Top-10 holders, Mainnet
  Mint/Freeze authorities & Honeypot flags — locking signing & swaps automatically
  on traps, while offering 1-tap "Swap on Jupiter" & "GeckoTerminal" on safe assets.
        │
        ▼
Stage 4 — Daily Retention & Full Portfolio (Both Sponsors Win Long-Term)
  One-tap MWA 2.0 wallet sync values real SPL & Token-2022 holdings in 1 batch
  CoinGecko Pro call, paired with Solscan receipts, SKR/SGT perks, Dark/Pearl Light
  mode, 16 languages (incl. RTL Arabic), and a 4×2 Home-Screen Widget.
```

### Dual-Sponsor Business Alignment

| Ecosystem Partner | Core Business Goal | How SolTag Drives Measurable Conversion |
| :--- | :--- | :--- |
| **Solana Mobile (Seeker)** | Grow Seeker from a niche trading device into a **primary daily phone** with recurring MWA 2.0 / Seed Vault & dApp Store retention. | Acquires mainstream users via daily payments, OCR, tipping & P2P lending → converts 0-SOL beginners via gentle *"Start Safely on Solana"* (`SOL · USDC · NVDAx · SKR`) → real `SPL TransferChecked`, Jupiter swaps, and `SKR/SGT` 10s live-refresh perks. |
| **CoinGecko & GeckoTerminal** | Expand **CoinGecko Analyst Pro API** and **GeckoTerminal** beyond trading charts into everyday real-world commerce. | Fires **6 distinct CoinGecko Pro endpoint families** across the full user lifecycle + drives direct high-intent clicks to `coingecko.com/en/api` and `geckoterminal.com/solana/tokens/{mint}` from every audited token. |

---

## Core Architecture: Scan → Guard → Convert & Execute

1. **SCAN (`TagLens` + OS-Native Intents):**
   - CameraX + On-Device ML Kit OCR & QR reads receipts, price tags, **Solana Pay QR (SOL or SPL Token, Exact or Open Amount)**, and **Solana Token Mint QRs**.
   - **Android OS-Native Hooks:** NFC NDEF (`solana:`), `solana:` deep links, Android Share Sheet (`text/plain` & `image/*` screenshots), AND **`ACTION_PROCESS_TEXT` (`SolTag X-Ray`)** — highlight any Solana mint in Telegram, X, or WhatsApp and audit it straight from Android's text-selection menu!
2. **GUARD (`X-Ray` + Active Pre-Sign Execution Guard):**
   - Audits any of CoinGecko's **51M+ Solana tokens** for **GT Trust Score (`/100`)**, **Total Holders**, **Top-10 Concentration (`%`)**, **Honeypot Signal**, **24h Hourly OHLCV Sparkline**, and **Mainnet RPC Mint & Freeze Authorities**.
   - Compares **CoinGecko fair spot against a live Jupiter DEX quote (`lite-api.jup.ag/swap/v1/quote`)** and gates high-risk tokens (honeypot / `<40` score / thin liquidity / `≥3%` price impact) before MWA opens.
3. **CONVERT & EXECUTE (`Pay / QR`, `Lend`, `Wallet` & `X-Ray`):**
   - **Real SPL Token / Token-2022 Transfers (`CreateIdempotent` ATA + `TransferChecked`):** Pure-math Ed25519 off-curve PDA derivation (verified byte-exact on live Solana Mainnet) + **Atomic 2-Leg SOL Transfer** (`Bill -> Merchant` + `Tip -> Server`) + RFC-8032 Ed25519 **Digital Cash Tip Pass / Pay Pass QR**.
   - **Safety-Gated Conversion Bridges:** Verified safe tokens unlock 1-tap **`Use in Pay / QR`**, **`Swap on Jupiter`**, and **`GeckoTerminal`** live chart; `DANGER` tokens lock both Seeker signing and Jupiter swap automatically.
   - **Live Long-Tail SPL Portfolio (`Wallet`):** Reads real SPL & Token-2022 accounts (`getTokenAccountsByOwner`) and values up to 30 holdings in 1 batch call via **CoinGecko Onchain Pro `/tokens/multi/{mints}`** (includes 1-tap Read-Only Mainnet Watch + gentle 0-SOL beginner bridge + local activity history with Solscan links).
   - **CoinGecko Oracle P2P Lending (`Lend`):** P2P installment agreements (`SOLTAG-LOAN` QR) track live **FX Drift (`%`)** with toggleable **`CoinGecko Fiat-Peg`** vs **`Fixed Entry SOL`** repayment modes and 1-tap full payoff.
   - **Optional 2-Layer 6-Digit PIN (Default `OFF`) & 4×2 Home Widget:** Zero friction on launch; opt-in salted SHA-256 Step-Up PIN in Settings, Dark/Pearl Light/Auto Day-Night theme, and 16 languages (incl. RTL Arabic).

---

## For Judges — 60-Second Test Drive

Install [`SolTag-v3.3.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest) alongside [Solana Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases) (or Phantom / Solflare / Seeker Seed Vault), then run this 60-second checklist:

1. **Scan Card #1 or #2 (`Solana Pay SOL` or `10 USDC SPL QR`):** Jumps directly to `Pay / QR`, auto-loads recipient + exact SPL token & amount via CoinGecko Onchain Pro + live **CoinGecko Spot vs Jupiter DEX** spread + **Active Execution Guard**.
2. **Scan Card #3 or #4 (`JUP` or `NVDAx` Mainnet Mint) — or highlight any Solana CA in Chrome/Telegram → tap `SolTag X-Ray`:** Opens **CoinGecko Analyst X-Ray** (`GT Score`, `Holders`, `Top-10%`, `Mint/Freeze`, `24h OHLCV`) → test **`Use in Pay / QR`**, **`Swap on Jupiter`**, and **`GeckoTerminal`**.
3. **Test Active Execution Guard (Trap Lock):** Tap **`DANGER`** / risky token audit → observe **`Seeker Sign — LOCKED`** and **`Swap Locked`** blocking blind execution automatically.
4. **Inspect Live 25-SPL Batch Portfolio (`Wallet`):** Connect Fake Wallet (or tap **`Mainnet`** read-only watch) to see real RPC `getTokenAccountsByOwner` + 1-call batch CoinGecko Pro valuation with 1-tap `X-Ray` & `Pay`.
5. **Hardware & Proxy Proof:** Shake on `TagLens` (*Long Tail Reality Check* + `1080×1350` Share Card), tilt on `Wallet` (*Holographic Titanium Metal Card*), or **Long-Press `Data by CoinGecko API`** to run a live zero-key proxy health check!

![SolTag — For Judges: 30-Second Real Solana Test Sheet](docs/judge-test-sheet.png)

---

## How CoinGecko API is Used (6 Analyst Pro Endpoint Families)

All endpoints route through our stateless **Cloudflare Worker Proxy** (`https://soltag-proxy.indo-otoai.workers.dev`, source in [`proxy/cloudflare-worker.js`](proxy/cloudflare-worker.js)) using our **CoinGecko Analyst Pro** key stored strictly as an encrypted Cloudflare Secret (`CG_PRO_API_KEY`), with a fast 4-second circuit-breaker fallback:

| Feature in SolTag | Proxy Route → CoinGecko Pro Upstream Endpoint | Data Powering the UI |
| :--- | :--- | :--- |
| **26 Currencies + Gold `XAU` Spot Rates** | `/simple/price` → `pro-api.coingecko.com/api/v3/simple/price` | Live multi-fiat conversion + Gold `XAU` parity + 24h changes for `SOL, USDC, JUP, BONK, WIF` |
| **Tokenized Stocks (`xStocks`)** | `/onchain/simple/networks/solana/token_price/{mints}` | Live Solana `NVDAx` & `TSLAx` pricing in TagLens, Pay/QR, & 4×2 Home Widget |
| **Token Audit & Top DEX Pools** | `/onchain/networks/solana/tokens/{mint}?include=top_pools` | Live price, pool liquidity, 24h volume, 24h change & top Raydium/Orca/Meteora pools |
| **Exclusive Analyst Security & Holders** | `/onchain/networks/solana/tokens/{mint}/info` | **GT Trust Score (`/100`)**, **Total Holders**, **Top-10 Concentration (`%`)**, **Honeypot Signal**, & **Verified** badge |
| **Batch Long-Tail SPL Portfolio** | `/onchain/networks/solana/tokens/multi/{mints}` | 1-request valuation & liquidity check across up to 30 real wallet SPL & Token-2022 holdings |
| **24h Hourly OHLCV & Trending Pools** | `/onchain/networks/solana/pools/{pool}/ohlcv/hour` & `/onchain/networks/solana/trending_pools` | 24-hour candlestick sparkline chart + live long-tail Solana radar & push alerts |

- **Verify Proxy Health Live:** [`https://soltag-proxy.indo-otoai.workers.dev/health`](https://soltag-proxy.indo-otoai.workers.dev/health) → `"upstream": "coingecko-analyst-pro"`, `"keyExposedToClient": false`.

---

## How Solana Mobile is Used

- **Official Template Foundation:** Scaffolded directly from **`npx solana-mobile@latest create soltag-seeker -t kotlin-compose-minimal`** (Commit #1 `81a9217`), preserving **Seeker Connect 0.2.0**, Gradle 9.7.1, AGP 9.3.2, Kotlin 2.4.10, and JDK 21.
- **MWA 2.0 / Seeker Connect:** Full `connect`, `restore`, `signMessages`, `signAndSendTransactions`, and `disconnect` flow verified with **Solana Fake Wallet** on Android 11 ARM & Android 12 x86_64 Emulator.
- **Native Hardware & Android OS Stack:** CameraX + ML Kit OCR/Barcode, NFC `ReaderMode` (NDEF Read/Write), Location/Telephony currency detection, Accelerometer (Shake & Tilt), Haptics, Android Share Sheet (`text/plain`, `image/*`), **`ACTION_PROCESS_TEXT` (`SolTag X-Ray`)**, Push Notifications, and 4×2 Home-Screen Widget.
- **Seeker Perks & dApp Store Readiness:** Mainnet `SKR` & **Seeker Genesis Token (`SGT`)** checks, [`PRIVACY.md`](PRIVACY.md), and [`publishing/dapp-store-config.example.yaml`](publishing/dapp-store-config.example.yaml).

---

## Demo Video

- **Launch Commercial Demo (`1m 59s`, `1080p 30fps`):** [Watch on YouTube — `https://youtu.be/2N8_2CB9nv4`](https://youtu.be/2N8_2CB9nv4)

[![Watch SolTag Launch Commercial on YouTube](https://img.youtube.com/vi/2N8_2CB9nv4/maxresdefault.jpg)](https://youtu.be/2N8_2CB9nv4)

---

## Setup, `.env.example` & 20 Deterministic Unit Tests

See [`.env.example`](.env.example). **Never commit real keys or bundle API keys into the APK.**

```bash
git clone https://github.com/rizkyrakhman23/soltag-seeker.git
cd soltag-seeker
./gradlew testDebugUnitTest assembleDebug
```

[`SolTagEngineTest.kt`](app/src/test/java/com/soltag_seeker/SolTagEngineTest.kt) runs **20 deterministic JUnit 4 test suites** covering OCR extraction, 16 languages (incl. RTL Arabic), 26 currencies + Gold `XAU`, anti-double-tax math, **Mainnet-verified Solana ATA PDA derivation & SPL `TransferChecked` wire serialization**, **Active Long-Tail Execution Guard**, RFC-8032 Ed25519 Test Vector #1, Atomic 2-Leg Solana wire serialization, P2P Social Lending + **CoinGecko Oracle Live FX Drift**, Dark/Light/Auto themes, CoinGecko Analyst `/info`, `/tokens/multi`, & Proxy `/health` JSON parsers, salted SHA-256 6-Digit PIN, Transaction History persistence, Exact & Open-Amount Long-Tail SPL Solana Pay URIs, **Live Jupiter DEX Quote vs CoinGecko Spread**, and **Jupiter Swap / GeckoTerminal Conversion Deep-Links**.

---

## Privacy & License

- **Privacy Policy:** [`PRIVACY.md`](PRIVACY.md)
- **License:** MIT — Copyright (c) 2026 Rizky Suhamdi Rakhman. See [`LICENSE`](LICENSE).

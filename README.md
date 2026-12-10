# SolTag — Every Price. Every Rail. One Tap.

[![Download APK](https://img.shields.io/badge/Download_APK-SolTag_v2.9-14F195?style=for-the-badge)](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
[![Live Proxy](https://img.shields.io/badge/Analyst_Proxy-LIVE_%2Fhealth-38BDF8?style=for-the-badge)](https://soltag-proxy.indo-otoai.workers.dev/health)
[![Data by CoinGecko API](https://img.shields.io/badge/Data_by-CoinGecko_API-8DC63F?style=for-the-badge)](https://www.coingecko.com/en/api)
[![Solana Mobile Seeker](https://img.shields.io/badge/Solana_Mobile-Seeker_Connect_0.2.0-9945FF?style=for-the-badge)](https://docs.solanamobile.com/)

> **Native Android Kotlin + Jetpack Compose app** built from scratch on the official **`npx solana-mobile@latest create -t kotlin-compose-minimal`** template (`com.soltag_seeker`, **Seeker Connect 0.2.0 / MWA 2.0**) for **The "Long Tail" Hackathon (Superteam Earn × CoinGecko API — Track: Seeker Mobile Apps)**.

- **Universal Installable APK (API 26–37 • ARM64 / ARMv7 / x86_64):** [Download Latest `SolTag-v2.9.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest)
- **Verified End-to-End Wallet Flow:** Tested live with Solana **Fake Wallet** on **both** a physical Android 11 ARM phone (*Infinix Hot 11 NFC*) and an Android 12 x86_64 emulator (*MuMu Player*).
- **Zero API Keys in APK or Git:** All CoinGecko Analyst Pro endpoints route through our stateless Cloudflare Worker proxy ([`https://soltag-proxy.indo-otoai.workers.dev/health`](https://soltag-proxy.indo-otoai.workers.dev/health)) where `CG_PRO_API_KEY` is stored strictly as an encrypted server-side secret (`"keyExposedToClient": false`).
- **Attribution:** **Data by CoinGecko API** — displayed across every tab, Token X-Ray sheet, 4×2 Home-Screen Widget, and signed on-chain receipt.
- **Privacy & dApp Store Readiness:** Zero seed phrases, 100% on-device OCR/QR/NFC, full [Privacy Policy (`PRIVACY.md`)](PRIVACY.md), and [`publishing/dapp-store-config.example.yaml`](publishing/dapp-store-config.example.yaml).

---

## For Judges — Try SolTag in 30 Seconds

No physical receipt or international QR code on your desk? Install [`SolTag-v2.6.apk`](https://github.com/rizkyrakhman23/soltag-seeker/releases/latest) alongside [Solana Fake Wallet](https://github.com/solana-mobile/mobile-wallet-adapter/releases) (or Phantom / Solflare / Seeker Seed Vault) and run this 4-step walkthrough:

1. **Instant Branded Launch (0s Friction):** Open **SolTag** — native launch bumper opens directly into the app (optional 6-Digit PIN starts **OFF** by default so you can evaluate immediately).
2. **Point TagLens Camera at Any Card Below (100% On-Device):** Scan **Indonesia QRIS**, **India UPI**, **Brazil Pix**, **Europe SEPA**, the **P2P Social Loan Contract QR**, or the **Printed Cafe Receipt** right off your monitor to see instant CoinGecko multi-fiat conversion (`SOL`, `USDC`, `JUP`, `NVDAx`, `TSLAx`, Gold `XAU`) + automatic cultural tax/tip detection.
3. **Connect & Sign via MWA 2.0 / Seeker Connect:** Tap the top **Global Balance Strip** (or **Wallet** tab) → **Connect** with Fake Wallet / Seed Vault → execute a **Devnet Atomic SOL Transfer**, fund a **Digital Cash Tip Pass**, or sign an **X-Ray Audit Receipt**.
4. **Inspect Live CoinGecko Analyst Security:** Open **X-Ray** → tap **`JUP`**, **`SKR (Seeker)`**, **`NVDAx`**, or **`TSLAx`** to see live **GT Trust Score (`/100`)**, **Total Holders**, **Top-10 Holder Concentration (`%`)**, **Honeypot Signal**, **24h Hourly OHLCV Sparkline**, and **Mainnet Mint/Freeze Authorities** — then tap **`Share X-Ray Card`** for an on-device 1080×1350 PNG card.
5. **Hidden Hardware Easter Eggs (Try Them! 👀):**
   - **Shake your phone on `TagLens`** *(Accelerometer)* → unlocks the **"Long Tail Reality Check"** card (Gold `XAU` grams + `NVDAx` + `TSLAx` + `BONK` + 1-tap `1080×1350` Viral Share Card!).
   - **Tilt your phone on `Wallet`** *(Accelerometer)* → glides a real-time holographic metallic sheen across the Titanium Metal Card (and **Long-Press** the card for the Genesis Seeker seal!).
   - **Long-Press `Data by CoinGecko API`** in the Top Bar (or tap **`Test Proxy`** in Settings) → live-pings our zero-key Cloudflare proxy (`200 OK • ms • coingecko-analyst-pro • keyExposed: false`).

![SolTag — For Judges: 30-Second Desk Test Sheet](docs/judge-test-sheet.png)

---

## Why SolTag Only Makes Sense on a Phone

SolTag turns the hardware in your pocket — **Camera, NFC, Location/Telephony, Haptics, Share Sheet, Push Notifications, and Home-Screen Widgets** — into a real-world global money super-app backed by CoinGecko and Solana:

1. **TagLens — Live Camera Price-Tag OCR, 11 Global QR Rails & 12+ Marketplaces (`Tab 1`):**
   - **On-Device ML Kit OCR:** Point the camera at any physical price tag, cafe menu, or supermarket receipt across **26 CoinGecko-verified currencies + Gold (`XAU`)** (`Rp 45.000`, `$120.50`, `¥1,800`, `€14,50`, `S$9.50`, `KD 12.750`, `₹450`, `R$ 125,50`, etc.).
   - **11 Global Payment QR Rails:** Decodes **9 EMVCo national QR standards** (`QRIS Indonesia`, `Pix Brazil`, `SGQR / PayNow`, `PromptPay Thailand`, `DuitNow Malaysia`, `FPS Hong Kong`, `JPQR Japan`, `VietQR Vietnam`, `QR Ph Philippines`), **India `UPI (upi://pay)`**, **Europe `SEPA EPC069-12`**, and **Solana Pay**.
   - **Online Marketplace Share Sheet (`ACTION_SEND` image & URL):** Share screenshots or product links from *Shopee, Tokopedia, TikTok Shop, Lazada, Amazon, eBay, Rakuten, Coupang, Flipkart, Mercado Libre, Apple App Store, Google Play,* and *Shopify* for on-device OCR price extraction (zero fabricated prices) + real crypto voucher rail (Bitrefill).
   - **Purchasing Power in Crypto & xStocks:** Translates any fiat tag into **`SOL`**, **`USDC`**, **`JUP`**, **`BONK`**, **`WIF`**, **Solana Tokenized Stocks (`NVDAx` NVIDIA xStock & `TSLAx` Tesla xStock)**, and **Gold (`XAU`) grams**.

2. **Pay / QR — Dual-Mode QR, 4-Tier Auto-Culture, Anti-Double-Tax & Direct-to-Server Tipping (`Tab 2`):**
   - **Dual-Mode QR:** Switch between **Receive QR** (Exact or Open Amount) and pull-safe **Pay / Transfer Pass QR** (pre-funded one-time RFC-8032 Ed25519 pass so a cashier/friend scans your phone to claim the exact amount while your primary wallet stays 100% isolated).
   - **4-Tier Regional Auto-Culture:** Automatically detects local currency via GPS → Cellular Tower (`networkCountryIso`) → SIM → Locale, strictly decoupled from **16 UI Languages (including native RTL Arabic)**.
   - **Anti-Double-Tax & Cultural Etiquette:** Printed receipts default to **Net Bill (`0%` extra tax)** so taxed receipts are never double-taxed, with optional presets (`Japan Tax-Free -10%`, `US Pre-Tax Menu`, `Germany/CH "Stimmt so" Round-Up`, flexible `%` or flat custom tips, and ~3.5% FX savings vs cards/PayPal).
   - **Atomic 2-Leg Direct-to-Server Tip & Digital Cash Tip Pass:** Routes bill + tip in **one atomic Solana Legacy transaction** (`Bill -> Merchant`, `Tip -> Server`), or mints a self-custodial **Digital Cash Tip Pass** (`net.i2p.crypto:eddsa`) for servers without a wallet yet.
   - **Hardware NFC Read & Write:** Full Android `NfcAdapter.enableReaderMode` for NDEF Solana Pay tags and contactless tap detection.

3. **Lend — P2P Social Lending & Installments (`Tab 3`):**
   - Create transparent friend/family loans as **Lender** or **Borrower** with custom interest (`0%` interest-free or custom `%`) and **Monthly / Weekly / Flexible (Anytime)** schedules.
   - **Bidirectional QR Handshake (`SOLTAG-LOAN|v1|...`):** Scanning a Lender's QR automatically mirrors the scanner as **Borrower** (and vice versa), tracks remaining installments, supports custom partial payments, **1-tap Full Payoff (`LUNAS`)**, on-chain Devnet settlement, and status-bar payment reminders.

4. **X-Ray — CoinGecko Analyst Pro Security & On-Chain Radar (`Tab 4`):**
   - Combines **exclusive CoinGecko Analyst Pro** token security telemetry (**GT Trust Score `/100`**, **Total Holders**, **Top-10 Holder Concentration `%`**, **Honeypot Signal**, **Verified Badge**, **Top Pools**, **24h Hourly OHLCV Sparkline**) with live **Solana Mainnet RPC Mint & Freeze Authority** verification (`getAccountInfo` `jsonParsed`).
   - Locks signing automatically on high-risk (`DANGER`) tokens with tactile danger haptics, plus live **Trending Solana Pools** and native **Android Heads-Up Push Alerts**.

5. **Fintech UX & Security Polish (`Tab 5` + Global Chrome):**
   - **True Dynamic Theme Engine:** **Dark** (*Matte Obsidian*), **Light** (*Pearl White Daylight*), and **Auto** (*Day/Night 06:00–18:00*) synced with Android system status/nav bar contrast.
   - **Global Live Balance Strip + Privacy Eye Toggle (`👁️ / 🙈`):** Always-accessible fiat + SOL balance across all 5 tabs, maskable to `••••••`.
   - **2-Layer 6-Digit Security PIN (Default `OFF`):** Opt-in local PIN hashed with **128-bit random salt + 10,000-round SHA-256** protecting app launch AND enforcing **Step-Up Authorization** before every crucial action (SOL transfers, pass funding, P2P loans, signing, disconnect), paired with a polite non-blocking 3-minute in-app security reminder and pre-transaction nudge.
   - **Native 4×2 Android Home-Screen Widget (`SolTagWidgetProvider`):** Live CoinGecko `SOL`, `NVDAx`, and `JUP` prices with 1-tap **Scan Tag** and **Pay/QR** launchers.

---

## How CoinGecko API is Used

All market and on-chain endpoints route through our stateless **Cloudflare Worker Proxy** (`https://soltag-proxy.indo-otoai.workers.dev`, source in [`proxy/cloudflare-worker.js`](proxy/cloudflare-worker.js)) using our **CoinGecko Analyst Pro** key stored strictly as an encrypted Cloudflare Secret (`CG_PRO_API_KEY`), with automatic fallback to public endpoints:

| Feature in SolTag | Proxy Route → CoinGecko Pro Upstream Endpoint | Data Powering the UI |
| :--- | :--- | :--- |
| **26 Currencies + Gold `XAU` Spot Rates** | `/simple/price` → `pro-api.coingecko.com/api/v3/simple/price` | Live multi-fiat conversion (`USD, KWD, BHD, GBP, CHF, EUR, AED, SAR, IDR, JPY, KRW, SGD, HKD, CNY, INR, THB, MYR, PHP, VND, AUD, BRL, CAD, MXN, NGN, TRY, RUB` + `xau`) + 24h changes for `SOL, USDC, JUP, BONK, WIF` |
| **Tokenized Stocks (`xStocks`)** | `/onchain/simple/networks/solana/token_price/{mints}` → `pro-api.coingecko.com/api/v3/onchain/...` | Live Solana `NVDAx` (NVIDIA xStock) & `TSLAx` (Tesla xStock) purchasing power in TagLens & Home Widget |
| **Token Audit & Top DEX Pools** | `/onchain/networks/solana/tokens/{mint}?include=top_pools` → `pro-api.coingecko.com/api/v3/onchain/...` | Real-time price, pool liquidity, 24h volume, 24h change, and top Raydium/Orca/Meteora pools |
| **Exclusive Analyst Security & Holders** | `/onchain/networks/solana/tokens/{mint}/info` → `pro-api.coingecko.com/api/v3/onchain/...` | **GT Trust Score (`/100`)**, **Total Holders**, **Top-10 Holder Concentration (`%`)**, **Honeypot Signal**, and **Verified** status |
| **24h Hourly OHLCV & Trending Pools** | `/onchain/networks/solana/pools/{pool}/ohlcv/hour` & `/onchain/networks/solana/trending_pools` | 24-hour candlestick sparkline chart + live long-tail Solana radar & push alerts |

- **Verify Proxy Health Live:** [`https://soltag-proxy.indo-otoai.workers.dev/health`](https://soltag-proxy.indo-otoai.workers.dev/health) → returns `"upstream": "coingecko-analyst-pro"` and `"keyExposedToClient": false`.
- **Attribution:** **Data by CoinGecko API** is displayed prominently on every screen, Token X-Ray bottom sheet, 4×2 Home-Screen Widget, and signed receipt.

---

## How Solana Mobile is Used

- **Official Template Foundation:** Scaffolded directly from **`npx solana-mobile@latest create soltag-seeker -t kotlin-compose-minimal`** (Commit #1 `81a9217`), preserving **Seeker Connect 0.2.0**, Gradle 9.7.1, AGP 9.3.2, Kotlin 2.4.10, and JDK 21.
- **Working MWA 2.0 / Seeker Connect Flow:** Uses official `SeekerConnect`, `MwaSeekerLink`, `SharedPreferencesAuthorizationCache`, `SeekerConnectButton`, and `SeekerConnectDialogs` for `connect`, `restore`, `signMessages`, `signAndSendTransactions`, and `disconnect` — compatible with **Solana Seeker Seed Vault**, **Phantom**, **Solflare**, **Backpack**, and **Solana Fake Wallet**.
- **Real On-Chain Transaction Serialization:** Builds spec-compliant Solana Legacy Wire Transactions (`GlobalCommerceAndSolanaEngine.buildSolTransferTransaction`) for both single-leg transfers (Pay/Pass Funding/P2P Loan Repayment) and **Atomic 2-Leg Dual-Recipient Transfers** (`Bill -> Merchant` + `Tip -> Server`).
- **Seeker Perks & dApp Store Readiness:** Checks Mainnet `SKR` & **Seeker Genesis Token (`SGT`)** balances (`getTokenAccountsByOwner`), unlocks 10-second live refresh for holders, and ships [`PRIVACY.md`](PRIVACY.md) + [`publishing/dapp-store-config.example.yaml`](publishing/dapp-store-config.example.yaml).

---

## Screenshots & Demo Video

- **Demo Video (< 3 minutes):** *(Link to be added upon final cut before submission)*
- **Screenshots:** *(4 clean device screenshots — TagLens, Pay/QR, P2P Lend, X-Ray Analyst / Metal Wallet — to be attached prior to submission)*

---

## Setup, `.env.example` & Build

### 1. Environment & Optional Self-Hosted Proxy
See [`.env.example`](.env.example). **Never commit real keys or bundle API keys in the APK.**

```bash
# Optional: deploy your own Cloudflare Worker proxy
cd proxy
wrangler secret put CG_PRO_API_KEY
wrangler deploy
```

### 2. Run 12 Deterministic Unit Test Suites & Build Universal APK
```bash
git clone https://github.com/rizkyrakhman23/soltag-seeker.git
cd soltag-seeker
./gradlew testDebugUnitTest assembleDebug
```

[`SolTagEngineTest.kt`](app/src/test/java/com/soltag_seeker/SolTagEngineTest.kt) verifies:
1. Multi-currency OCR price extraction & anti-double-tax net-receipt detection
2. Global strong & Asian currency OCR (`USD, JPY, EUR, SGD, KRW, KWD, INR, BRL`)
3. All **16 languages** + native **RTL Arabic**
4. **26 currencies**, Gold (`XAU`) parity, anti-double-tax default, custom traveler tips, Japan Tax-Free `-10%`, and Germany/CH round-up
5. All **11 global payment QR rails** (EMVCo QRIS/Pix/SGQR/PromptPay, India UPI, Europe SEPA, Solana Pay)
6. **12+ online marketplaces** with zero fabricated prices + Bitrefill rail
7. **RFC-8032 Ed25519 Test Vector #1** key derivation for Digital Cash Tip Passes & Pay Passes
8. Spec-compliant **Atomic 2-Leg Solana Legacy Wire Transaction** serialization
9. Purchasing power math & on-chain Mint/Freeze Authority risk scoring
10. **P2P Social Lending** interest, installments, bidirectional QR role mirroring & Full Payoff (`LUNAS`)
11. **Dark / Light / Auto Day-Night** theme resolution + **CoinGecko Analyst Pro `/info` JSON parser**
12. **6-Digit PIN Security Engine** (salted 10,000-round SHA-256, constant-time verify, Step-Up Transaction Gate & 3-minute reminder policy)

---

## Privacy & License

- **Privacy Policy:** See [`PRIVACY.md`](PRIVACY.md) (Zero seed phrase, 100% on-device OCR/QR/NFC, zero trackers, zero API keys in APK).
- **License:** MIT — Copyright (c) 2026 Rizky Suhamdi Rakhman. See [`LICENSE`](LICENSE).

# SolTag Privacy Policy

**Last Updated:** December 9, 2026  
**Application:** SolTag (`com.soltag_seeker`) — Native Android Seeker Application  
**Tagline:** *Every Price. Every Rail. One Tap.*

SolTag is built from the ground up on **non-custodial, privacy-first, on-device principles** for the Solana Mobile ecosystem and Solana dApp Store.

---

## 1. Zero Seed Phrases & Non-Custodial Wallet Security
- **SolTag NEVER asks for, accesses, stores, or transmits your wallet seed phrase or main private keys.**
- All primary wallet connections, message signatures, and on-chain Solana transactions are delegated strictly to your trusted wallet app (Solana Seeker Seed Vault, Phantom, Solflare, Backpack, or Fake Wallet) through the official **Mobile Wallet Adapter (MWA 2.0) / Seeker Connect** protocol.
- For optional one-time **Digital Cash Tip Passes** and pull-safe **Pay/Transfer Passes**, an isolated ephemeral RFC-8032 Ed25519 keypair is generated locally on-device solely for the exact pass amount you explicitly fund — keeping your primary wallet 100% isolated.

## 2. 100% On-Device Camera OCR, QR Scanning & NFC
- **Camera & Gallery OCR:** Price tags, printed receipts, marketplace screenshots, and payment QR codes (QRIS, Pix, UPI, SEPA, PayNow, PromptPay, Solana Pay, SolTag P2P Loan contracts) are processed **entirely on-device** using Google ML Kit & ZXing. **No camera frames, receipt photos, or screenshots ever leave your phone.**
- **NFC Hardware:** NFC tag reads/writes and contactless card tap recognition happen strictly on-device. SolTag does not transmit, log, or store payment card numbers (PAN) or sensitive cardholder data.

## 3. Location & Currency Detection
- Location (`ACCESS_COARSE_LOCATION`) and telephony/locale metadata are used **solely on-device** to auto-detect your active local currency and cultural tipping/tax profile (e.g., IDR, USD, EUR, JPY, INR).
- Your GPS coordinates or country codes are **never sent to any SolTag server or third-party analytics service**.

## 4. Network Requests & Zero-Key Server-Side Proxy
- Market prices (26 fiat currencies + Gold `XAU`), Solana tokenized stocks (`xStocks`), on-chain token security metrics, and trending DEX pools are fetched from **CoinGecko API** via a lightweight, stateless Cloudflare Worker proxy (`https://soltag-proxy.indo-otoai.workers.dev`) so that **zero API keys are ever bundled inside the APK**.
- The proxy caches public market responses for 25–60 seconds and does **not** log user wallet addresses, personal identities, or IP-linked browsing profiles.
- On-chain balance lookups, mint/freeze authority checks, and blockhash queries connect directly to public Solana RPC nodes (`api.devnet.solana.com` / `api.mainnet-beta.solana.com`).

## 5. Local Storage & Optional 6-Digit Security PIN
- User preferences (language, dark/light/auto theme, currency, privacy balance mask) and P2P Social Lending records are stored **exclusively on your device** in Android private `SharedPreferences`. Uninstalling the app permanently erases all local records.
- If you opt in to SolTag's **6-Digit Security PIN** (for app unlock and Step-Up authorization before transfers, pass funding, loan actions, and signing), your PIN is hashed locally using a **128-bit random salt + 10,000-round SHA-256**. No plaintext PIN is ever stored or transmitted.

## 6. No Ads, No Trackers, No Third-Party Analytics SDKs
- SolTag contains **zero advertising SDKs**, **zero behavioral trackers**, and **zero telemetry SDKs**.

## 7. Contact
For privacy or security inquiries, open an issue in the public SolTag GitHub repository (`github.com/rizkyrakhman23/soltag-seeker`).

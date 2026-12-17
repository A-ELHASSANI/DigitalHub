# Payment provider research — verified December 2026

Rule of this project: **never assume provider capabilities**. Every row below was
checked against the provider's own site or official docs during December 2026.
"Marketplace" = one buyer payment split between platform and multiple sellers +
seller payouts (what a multi-vendor marketplace actually needs).

| Provider | Marketplace split | Seller payouts | KYC onboarding | Morocco entity | Notes (verified) |
|---|---|---|---|---|---|
| **Aslan** (aslan.ma) | YES — collect / split / pay out | YES, automated per business rules | Built-in KYC/KYB | YES | Composable payment platform; API + hosted pages; pricing on quote only. **Primary MVP candidate for MAD marketplace flows.** |
| **ChariPay / Chari Money** (chari.ma) | Not offered (gateway only) | Not offered for sellers | Merchant onboarding | YES — BAM-licensed payment institution, Visa partner | Card acquiring (Visa/MC/Maroc Pay, 3DS), QR, links. $12M Series A + BAM licence Oct 2025. Candidate for plain acquiring, not splits. |
| **CMI** (cmi.co.ma) | NO | NO | Via acquiring bank | YES — gateway | Interbank gateway; onboarding via partner bank (≈2–4 weeks); hosted payment page. Third-party report (Nov 2026) claims CMI no longer signs new merchants directly — reconfirm during procurement. |
| **Payzone (Vantage Payment Systems)** | NO | NO | Merchant | YES — gateway | Omnichannel acquiring (e-com + POS), MAD. No split/payout. |
| **YouCan Pay** | NO | NO | Merchant | YES (Morocco residents only) | Conflicting community reports about gateway availability — reconfirm before any dependency. |
| **Stripe / Connect** | YES | **NOT to Morocco** | — | **NO account for Moroccan entities** | stripe.com/global (Dec 2026): Morocco absent from supported + extended network (UAE only in MENA); cross-border payouts unsupported to Morocco. A foreign subsidiary (e.g. EU) can hold the Stripe account, but **Moroccan seller payouts remain blocked** — Connect is not a full answer here. |
| **Tap** (tap.company) | YES — split, KYC, payouts | YES | YES | Unlisted | Marketplace product covers MENA; Morocco not explicitly listed — direct confirmation required. |
| **Paddle (MoR)** | MoR model (platform is seller of record) | YES — payouts | Platform is supplier | For international sales | 5% + $0.50; handles VAT/tax as merchant of record for digital goods — attractive for international buyers without a foreign entity. Lemon Squeezy is winding down (its team joined Stripe to build Stripe Managed Payments). |
| **PayPal** | NO | Payouts not supported to Morocco (official payouts country list, Sep 2026) | — | Limited | Cash Plus partnership allows consumer withdrawals in MAD — not a business payout rail. |

## Strategic conclusion (drives ADR-008)

No single provider covers Morocco + international + splits + local seller payouts.

1. **MVP (MAD)**: negotiate Aslan first (only verified local provider with marketplace
   split/payout/KYC). Fallback: plain gateway (ChariPay/Payzone/CMI) + the platform as
   merchant of record — **requires legal counsel on BAM payment-services licensing
   before holding or redistributing seller funds**.
2. **International**: merchant-of-record model (Paddle or equivalent) or a foreign
   subsidiary + Stripe — seller payout rails to Morocco must then be solved separately
   (bank transfers, Payoneer — to verify).
3. Therefore the codebase depends only on the `PaymentProvider` SPI; providers are
   swappable beans (ADR-008). `AslanPaymentProvider` stays unimplemented until the
   contract is signed — never simulate success (project rule #14).

## Sources (opened December 2026)

- https://aslan.ma — Aslan product pages (marketplace split/payout, KYC/KYB)
- https://chari.ma/en , https://chari.group/en/brands/charipay — Chari capabilities
- https://www.wamda.com/2025/10/chari-secures-12-million-series-payment-licence-bank-al-maghrib
- https://stripe.com/global , https://docs.stripe.com/connect/connect-cross-border-payouts
- https://www.cmi.co.ma ; https://dropify.shop/apps/cmi (integration overview)
- https://apps.odoo.com/apps/modules/18.0/payment_payzone_ma (Payzone = VPS)
- https://youcanpay.com/faq
- https://www.tap.company/en-us/products/marketplaces
- https://developer.paypal.com/payouts/supported-features
- https://www.paddle.com/compare/lemon-squeezy ; https://www.lemonsqueezy.com
- https://www.nooralto.com/blog/payment-gateway-morocco.html (CMI new-merchant claim — unverified third party)

Related Moroccan constraints verified during the same research: VAT 20% standard
rate incl. digital services (CGI art. 99-A; foreign-digital-services VAT effective
since June, per ascensu.ma / PwC tax summaries); 14-day withdrawal right for remote
sales (Law 31-08) — conflicts with instant digital delivery, consent flow needed;
personal data under Law 09-08 (CNDP); copyright Law 2-00 + 2025 reinforcement.

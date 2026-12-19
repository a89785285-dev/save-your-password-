# SAVE YOUR PASSWORD (SYP)

A native Android password vault built with Kotlin.

## Confirmed product decisions

- Local-first password vault; no account required for core vault use.
- Master password with Android biometric authentication when supported.
- Encrypted local storage and encrypted backup/restore.
- Do not store passwords in plaintext.
- Keep vault data available if a paid subscription expires; subscription limits may restrict adding new entries, never erase existing data.
- Free tier includes ads only after successful save and backup operations. Never interrupt typing or vault viewing. Paid tiers are ad-free.
- Ads must never receive vault contents. If ads are unavailable, saving and backup must still succeed.
- Payment methods planned: manual transfer review and one-time activation code.
- Libya payment options planned: Al-Madar and Libyana, subject to an authorized payment arrangement and verified payment process.
- A dedicated app payment number and payment administration workflow are pending official setup.
- Activation codes must be single-use and verified securely; the app must also prevent reuse independently of any carrier-side restriction.

## Subscription prices (as specified)

- Free: free.
- Premium: USD 5 monthly.
- Premium Plus: USD 15 every 3 months.
- Premium Pro: USD 30 yearly.

Paid-tier vault capacity limits are not finalized in this repository yet. Do not invent or change them.

## Security and release rules

- Use Android Keystore-backed key protection and authenticated encryption.
- Do not commit secrets, signing keys, keystores, payment credentials, or private customer data.
- The same Android signing key must be retained for every future release. Never replace it without explicit owner approval.
- Configure release signing through protected GitHub Actions secrets only after the owner has securely created and backed up the keystore.
- A local-only vault cannot recover data after device loss unless the user has a valid backup. Make this limitation clear in the app.

## Design constraints

- Match the owner's supplied eight-screen visual reference as closely as possible.
- Dark navy / luminous purple visual identity; no green.
- Do not redesign or invent a different visual system. The original reference image must be available during UI implementation.

## Build status

Project setup is pending confirmation of the Android application ID and re-upload of the visual reference. GitHub Actions will initially build a debug APK; release signing is a separate secure setup step.

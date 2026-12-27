# Catch U UI design: Phase 1 storyboard

This document describes the Phase 1 design of Catch U. It maps each screen to the modules in [plan.md](../../plan.md) and to the API contract in [openapi.yaml](../api/openapi.yaml).

**Status:** 27 December 2026. The Phase 1 storyboard below is the design baseline for sign-in, onboarding and the core screens. It replaces the 21 December concept that this document reviewed before (see [History](#history)).

![Catch U Phase 1 storyboard: sign-in and onboarding in 8 steps, then 7 core screens](phase1-storyboard.png)

## What the storyboard settles
The 21 December review left six decisions open. The storyboard answers most of them.

| # | Decision from 21 December | Answer in Phase 1 |
|---|---|---|
| 1 | What is the app about? | Nearby friends, availability and places. Meetings come after Phase 1, together with events and hangouts. |
| 2 | Keep phone sign-in? | Yes: "Continue with Mobile Number", with a 6-digit OTP. |
| 3 | Offer Instagram sign-in? | No. The storyboard has Google, Facebook and mobile number only. |
| 4 | Is the city still required? | The storyboard does not ask for one. Proposed: no, the city comes from the location ([plan decision 3](../../plan.md#decisions)). |
| 5 | How is location shared? | Signing in never shares it. Availability is shared per contact. Live location has its own 1-hour switch. Proposed: friends see a distance only ([plan decision 5](../../plan.md#decisions)). |
| 6 | Colours, name and tagline? | Blue-violet, and "People • Places • Always Closer". The app already uses both. Proposed spelling: Catch U ([plan decision 11](../../plan.md#decisions)). |

## Screen by screen
| # | Screen | Module | Notes |
|---|---|---|---|
| 1 | Launch | core | The branded splash with the tagline exists. Compare its artwork with the storyboard. |
| 2 | Welcome | auth | New: one page with three benefits and "Get Started". |
| 3 | Choose login method | auth | Google and Facebook work. The phone button waits for phone sign-in. The Terms of Service link needs a page. |
| 4 | Login or verification | auth | OTP screen with 6 digits and a resend countdown. |
| – | Your name | onboarding | Not in the storyboard. Phone users only ([plan decision 2](../../plan.md#decisions)). |
| 5 | Contact sync | onboarding, contacts | Explains what is uploaded. "Not Now" skips it. |
| 6 | Location access | onboarding, location | Explains who can see you, and that location is used only while the app is open. |
| 7 | Set availability | onboarding, availability | Custom needs a time-range picker. |
| 8 | All set | onboarding | See problem 1. |
| 9 | Dashboard | home | New bottom bar: Home, Map, Add, Activity, Profile. "My Plans & Visits" waits for Phase 2 ([plan decision 10](../../plan.md#decisions)). |
| 10 | Nearby Contacts | friends | Filters All, Nearby, My Contacts and Available. Ping and Message ([plan decision 6](../../plan.md#decisions)). |
| 11 | Nearby Places | places | Google places come live from Google, with attribution, next to community places. |
| 12 | Place Details | places | The Good and Bad counts and the reviews are community reviews. See problem 4. |
| 13 | Add Place | places | Community places appear after approval ([plan decision 7](../../plan.md#decisions)). |
| 14 | My Availability | availability, location | Share with all synced contacts or selected ones. Live location for 1 hour. Optional schedule. |
| 15 | Friend Nearby notification | notifications | See problem 2. |

## Problems in the storyboard
They are small, and can be solved while each module is built.

1. **"All set" can be untrue.** It says "contacts are synced" even when the user tapped "Not Now". The text should follow what the user chose.
2. **"View on Map" needs a position.** Under plan decision 5, friends see an exact position only while live location is on. For anyone else, the notification should open Nearby Contacts instead.
3. **Not everyone has a distance.** Only friends who share their location with you can show one. Everyone else appears without a distance.
4. **"Add This Place" is not defined** on Place Details. It could mean save the place, add it to plans, or suggest a correction.
5. **The Activity tab has no screen.** Proposed: recent pings and notifications.
6. **When Message replaces Ping is not defined.** In the storyboard, only the friend who is Away gets Message.
7. **Ping is still not defined** in the storyboard. Plan decision 6 proposes a push nudge, limited per friend.
8. **iPhone status bar and lock screen.** The Android app follows Material 3 and the system's notification layout. The storyboard has no dark mockups; the app keeps its dark theme.

## Look and wording
| | App today | Storyboard |
|---|---|---|
| Main colour | Indigo (`#4040F3`), with light and dark themes | Blue-violet |
| Name | CatchU | Catch U |
| Tagline | People • Places • Always Closer | People • Places • Always Closer |

The colours and the tagline already match. Only the spelling of the name differs.

## Limits set by other services
Checked on 21 December 2026. They still apply to Phase 1.

| Feature | Limit | Consequence |
|---|---|---|
| Friend-nearby alerts while the app is closed | Google Play [must approve](https://support.google.com/googleplay/android-developer/answer/9799150?hl=en) background location. It asks for a declaration, a video, an in-app disclosure and a privacy policy. | Location only while the app is open, plus live location for 1 hour. |
| Hotels and restaurants from Google | Google [forbids storing](https://developers.google.com/maps/documentation/places/web-service/policies) Places content, except place ids, and requires attribution. | Load details live. Keep community places in our own database, separate from Google's. |
| Facebook friends | Facebook [returns only friends](https://developers.facebook.com/docs/graph-api/reference/user/friends/) who also use the app. | Phone contacts find most friends. |
| Continue with Instagram | Meta [shut down](https://developers.facebook.com/blog/post/2024/09/04/update-on-instagram-basic-display-api) the consumer Instagram API on 4 December 2024. | Not in Phase 1. |

Still to check: whether Google provides nightly hotel prices, and what Google Maps and Places cost at the expected usage.

## Open decisions
The 11 decisions in [plan.md](../../plan.md#decisions) cover the product questions. The design questions still open are problems 4, 5 and 6 above.

## History
- **21 December 2026:** this document reviewed an earlier 13-screen concept ([catchu-ui-concept.png](catchu-ui-concept.png)) against the 40-day plan. That concept had Instagram sign-in, a profile setup with a status and a note, and sharing a live location through a link.
- **27 December 2026:** the Phase 1 storyboard replaced it, and plan.md was rewritten to follow it.

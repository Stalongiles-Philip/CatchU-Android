# CatchU UI design, checked against the plan

This document holds the UI concept for CatchU and compares each screen with the 40-day plan in [plan.md](../../plan.md) and the API contract in [openapi.yaml](../api/openapi.yaml).

**Status:** draft, 21 December 2026. Nothing in the plan or the contract has been changed yet; that waits for the [open decisions](#open-decisions).

![CatchU UI concept with 13 screens, from the splash screen to social sharing](catchu-ui-concept.png)

## Result

The design and the plan describe two different products that share a foundation.

| | Main idea | Bottom bar |
|---|---|---|
| **Plan** | See which friends live in your city, and set up meetings with them | Friends, Meetings, Profile |
| **Design** | Arrive somewhere new, see friends near you on a map, and find places to stay and eat | Nearby, Places, Friends, Stays, More |

- Of the 13 screens, **6 are partly in the plan** and **7 are not in it**. None matches completely.
- **Meetings (Days 15–17) do not appear in the design at all**, although they are the plan's main feature.
- **Location and places do not appear in the plan or the contract at all**, although the design is built on them.
- Sign-in, profile, friend sync and the friends list are needed either way, so **Day 5 can start before the larger decisions are made**.

## Screen by screen

| # | Design screen | In the plan? | Plan days | What is different |
|---|---|---|---|---|
| 1 | Splash | Partly | 2, 4, 20 | It works, but shows only text. The artwork, logo and tagline are new. |
| 2 | Welcome / Intro | No | – | A four-page introduction before sign-in. |
| 3 | Social Login | Partly | 5, 6, 7 | Google and Facebook match. Instagram is not in the plan. **Phone sign-in is in the plan but missing from the design.** |
| 4 | Permissions (location) | No | – | The plan asks for contacts (Day 10), never for location. |
| 5 | Profile Setup | Partly | 8 | Name and photo match. Status and the 100-character note are new. **City is missing from the design**, and the design lets users skip this step. |
| 6 | Onboarding Complete | No | – | A closing screen without new data. |
| 7 | Dashboard (map) | No | – | Map with friends, search, and a "People Nearby" strip. |
| 8 | Nearby Friends | Partly | 13, 14 | The list and Invite match. Distance, Ping, Message and the filters are new. The plan filters by "In my city" and "All". |
| 9 | Nearby Places | No | – | Hotels, restaurants and stays on a map and in a list. |
| 10 | Add a Place | No | – | Places added by users, reviewed before they appear. |
| 11 | Place Details | No | – | Photos, reviews, prices, directions, saved places and community notes. |
| 12 | Friend Nearby Notification | Partly | 18, 35 | Push notifications are planned. This trigger is not: the closest one is "friend joined in your city". |
| 13 | Social Sharing | Partly | 14 | The share sheet is planned, for invites. Sharing a live location through a link is new. |

## In the plan, but not in the design

These need a design, or a decision to drop them.

| Feature | Plan days | Note |
|---|---|---|
| Phone number and OTP sign-in | 5, 25 | Friend matching depends on it. See [decision 2](#open-decisions). |
| City search | 8, 28 | The contract treats onboarding as complete only when name and city are set. |
| Consent for contacts, Google and Facebook sync, and sync status | 10–12, 29–31 | The design has a "Contacts" filter, but no screen that asks for contacts. |
| Friend detail, hide and block | 14, 32 | More important once friends can see each other's location. |
| Create, answer, reschedule and cancel meetings | 15–17, 33–34 | |
| Notification inbox | 18, 35 | |
| Profile, linked accounts, consents, sign out, delete account | 19, 27 | Possibly meant for the "More" tab. |

## Look and wording

| | App today | Design |
|---|---|---|
| Main colour | Coral (`#AE3A1F`) | Blue-violet |
| Name | CatchU | Catch U |
| Tagline | Meet the friends who live in your city. | People • Places • Always Closer |

The mockups use an iPhone status bar and lock screen. The Android version will follow Material 3 and the system's own notification layout. The design has no dark mode, which the plan requires.

## Problems in the design itself

1. **Distances for people who cannot be located.** Jeba ("On WhatsApp"), Rohit ("On Instagram") and Christy ("Not on App") each show a distance. The app only knows the location of CatchU users who share it. Others should appear without one.
2. **"On WhatsApp" and "On Instagram" have no source.** The plan syncs phone contacts, Google and Facebook only.
3. **Nobody agrees to be seen.** The location screen explains finding friends, but not that friends will see you. Users need a clear choice of who sees them, how precisely, and a way to switch it off.
4. **The privacy text on the login screen would be untrue.** It says "We do not store your social account details". The plan stores the provider's user id and the email address.
5. **Stays is both a tab and a filter** inside Places.
6. **Ping is not defined.** It could be a notification, a message or a meeting request.

## Limits set by other services

Checked on 21 December 2026.

| Feature | Limit | Consequence |
|---|---|---|
| Continue with Instagram | Meta [shut down](https://developers.facebook.com/blog/post/2024/09/04/update-on-instagram-basic-display-api) the consumer Instagram API on 4 December 2024. Its replacement is for professional accounts. | Leave it out. |
| Friend-nearby alerts while the app is closed | Google Play [must approve](https://support.google.com/googleplay/android-developer/answer/9799150?hl=en) background location. It asks for a declaration, a video, an in-app disclosure and a privacy policy. | Start with location only while the app is open. |
| Hotels and restaurants from Google | Google [forbids storing](https://developers.google.com/maps/documentation/places/web-service/policies) Places content, except place ids, and requires attribution. | Load details live. Keep community places in our own database, separate from Google's. |
| Facebook friends | Facebook [returns only friends](https://developers.facebook.com/docs/graph-api/reference/user/friends/) who also use the app. | Phone contacts will find most friends. |

Still to check: whether `user_friends` needs Facebook's App Review, whether Google provides nightly hotel prices, and what Google Maps and Places cost at the expected usage.

## Open decisions

| # | Decision | Recommendation | Needed before |
|---|---|---|---|
| 1 | What is the app about: meetings, nearby friends and places, or both? | **Both, in stages.** Finish the shared foundation, add nearby friends, then places. Keep meetings, and let users pick a place for one. | Day 13 |
| 2 | Keep phone sign-in? | **Yes.** Add "Continue with phone" to the login screen. Contacts are matched by phone number, so users without one cannot be found that way. | Day 5 |
| 3 | Offer Instagram sign-in? | **No**, for the reason above. | Day 6 |
| 4 | Is city still required? | **Yes**, but suggest it from the location. It keeps the app useful for people who refuse location access. | Day 8 |
| 5 | How is location shared? | Off until the user turns it on, friends only, approximate distance, and only while the app is open. | Contract change for location |
| 6 | Switch to the design's colours, name and tagline? | **Yes** to colours and tagline. Choose one spelling of the name. | Day 5, to avoid restyling screens later |

## Plan changes if the recommendations are accepted

**Changes to existing days**

| Day | Change |
|---|---|
| 5 | New colours. One login screen with phone, Google and Facebook. |
| 8 | Add status and short note to the profile (contract change). Suggest the city from the location. |
| 10 | Add the location permission next to the contacts permission, including who can see you. |
| 13 | Add the Nearby filter and distances. |
| 14 | Add Ping, once it is defined. |
| 18, 35 | Add a "friend nearby" notification type (contract change). |
| 20 | Add the splash artwork, app icon, welcome pages and "You're all set". |

**New pull requests, not in the plan today**

| Stage | Android | Backend |
|---|---|---|
| Nearby friends | Location sharing and visibility settings; map dashboard | Location storage with expiry; nearby search |
| Places | Nearby places; place details and saved places | Google Places access; saved places |
| Community and sharing | Add a place; share live location | Community places with review; expiring share links |

The contract has no location, place, ping or live-sharing endpoints. Following the plan's contract-first rule, each stage starts by adding its endpoints to `openapi.yaml`.

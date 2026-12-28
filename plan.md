# Catch U Phase 1 plan: Android app and Spring Boot backend

**Status:** 28 December 2026. This replaces the 40-day plan of 14 December 2026. The scope comes from the Phase 1 storyboard below. **Only sign-in is being finished for now** (decided 28 December 2026): the splash, Welcome, the three login methods, and the name step, with the server saving that onboarding is finished. Everything else waits in the [Backlog](#backlog). Decisions 1, 2, 3 and 11 are decided; items marked **Proposed** wait for a decision (see [Decisions](#decisions)).

## What Catch U is
Catch U helps people who are new to a city or place connect quickly with nearby friends. It also helps them discover nearby stays, hotels, restaurants and more, using Google Maps.

Tagline: **People • Places • Always Closer.** The pitch: be in a new place? Catch your people, find nearby places, and feel at home anywhere.

## Design baseline
This storyboard is the reference for sign-in, onboarding and the core screens. It replaces the 21 December concept. [docs/design/design-doc.md](docs/design/design-doc.md) maps each screen to its module and lists what to fix in the design while building.

![Catch U Phase 1 storyboard: sign-in and onboarding in 8 steps, then 7 core screens](docs/design/phase1-storyboard.png)

The mockups use an iPhone status bar and lock screen. The Android app follows Material 3 and Android's own notification layout, and keeps its dark theme.

## Phase 1 scope

### Sign-in and onboarding
| Step | Screen | What happens |
|---|---|---|
| 1 | Launch | Splash with the logo and tagline. |
| 2 | Welcome | Three benefits: find nearby friends and people; discover stays, food and places; get notified when friends are nearby. Then "Get Started". |
| 3 | Choose login method | Continue with Google, Continue with Facebook, or Continue with Mobile Number. "By continuing, you agree to our Terms of Service & Privacy Policy." |
| 4 | Login or verification | Google or Facebook account, or a mobile number with country code and a 6-digit OTP with a resend countdown. |
| 5 | Contact sync | Find which contacts use Catch U. "Sync Contacts" or "Not Now". |
| 6 | Location access | Show nearby friends, places and stays, and alert when contacts are nearby. "Allow Location" or "Not Now". |
| 7 | Set availability | Available (open to meet), Busy (not available), Away (in transit or not in the city), or Custom (a time range). |
| 8 | All set | "Go to Dashboard". |

Google and Facebook users go through the same steps 5 to 8. They can also verify a mobile number, so friends who have their number can find them.

### Core screens
| Screen | Purpose | Main parts |
|---|---|---|
| Dashboard | Central discovery hub | Greeting and current city. Tiles: Nearby Contacts, Nearby Places, Stays & Rooms, Add Place, My Plans & Visits, Saved Places. A "New to this place?" banner. Bottom bar: Home, Map, Add, Activity, Profile. |
| Nearby Contacts | Find friends and contacts | Filters All, Nearby, My Contacts and Available. Distance and status. Ping or Message. |
| Nearby Places | Discover stays, restaurants and cafés | Map and list. Filters All, Stays, Restaurants and Cafés. Rating, distance, price level, directions. |
| Place Details | Photos, ratings and reviews | Photos, rating, amenities. Overview, Reviews and Photos tabs. Good and Bad counts. Add Review. Save. |
| Add Place | Places that are not on Google Maps | Name, category, address or area, up to 5 photos, what's good, and issues to note. |
| My Availability | Manage visibility and availability | Status. Share with all synced contacts or selected ones. Live location for 1 hour. Optional schedule. |
| Friend Nearby notification | Tell users when a friend is near | "Arun is nearby" with distance and status. View on Map, Say Hello. |

### Rules every module follows
1. Signing in never turns on location sharing.
2. Contacts are synced only with permission.
3. Each user chooses which contacts see their availability.
4. Live location has its own switch, and it always ends (after 1 hour in the design).
5. Users can add missing places, with photos and community reviews.
6. Nearby events and hangouts come later, as a separate discovery module.

### Not in Phase 1
- Events and hangouts.
- Meetings: create, RSVP, reschedule and time proposals (Days 15–17 and 33–34 of the old plan). The backend's `meeting` package stays as it is.
- **Proposed:** Google contacts and Facebook friends sync (old Days 12 and 31), and in-app chat.

## How the work is organised
- **Module branches.** Each module gets a branch `module/<name>` in each repo where it has work. The branch is created when the module's first piece of work starts.
- **Where branches start.** New work is cut from the branch you are on, normally the module branch, not from `main`. If that branch is missing work or carries unrelated commits, stop and check first.
- **Work branches.** Each piece of work gets a short branch named `<module>/<what-it-does>`, for example `auth/hide-phone-button`. Its PR merges it into the module branch, and then the branch is deleted. There are no `feat/` or day-numbered branches, so every finished piece of work is in a module branch.
- **Pull requests.** Most PRs merge into their module branch. Titles name the module, for example `[Profile] Delete account`. When a feature in a module is finished, one PR merges the module branch into `main`, so `main`, Graphify and Play builds include it.
- **Merging into `main`.** Use **Create a merge commit**, not squash or rebase, and keep the module branch afterwards. A squashed module branch no longer matches `main`, so its next PR would show the old changes again.
- **Contract first.** A module that adds or changes endpoints updates the contract first: `docs/api/openapi.yaml` in CatchU-Android and `contract/openapi.yaml` in CatchU-Backend. Then it updates the fake backend of the `mock` flavor, then the real server.
- **Checks before a PR.**
  - Android: `./gradlew ktlintCheck detekt lintMockDebug testMockDebugUnitTest testProdDebugUnitTest`
  - Backend, in `java-spring`: `./gradlew check`, with JDK 21 and Docker running.
  - Graphify, for every PR, including module PRs into `main`: the callers, change impact and linked tests of each changed function, and a trace of each flow it touches. Graphify indexes only `main`, so the check reads `main`'s graph, and a PR's own effect on the graph shows once it reaches `main`.
- **Code that Graphify can follow.** Graphify links a call to a function by its name, so:
  - A function does not share its name with a function it calls. `SessionViewModel.signOut()` calling `sessionRepository.signOut()` hid that call.
  - Callbacks to the app's own functions are lambdas, such as `{ viewModel.onRetry() }`. A function reference such as `viewModel::onRetry` is not counted as a call.
  - A test keeps the object it tests in a `val`, such as `val repository = …`, and calls that.
  - Backend services and event listeners have their own tests, besides the API tests. Graphify cannot follow a MockMvc request, or a Spring event, to the code.
- **Deploys.** Render deploys the backend from `deploy/render`.

### Modules
| Module | Android | Backend |
|---|---|---|
| `core` (Android), `platform` (backend) | Build, CI, design system, navigation, network, session, splash | Build, CI, Docker, `shared`, Render setup |
| `auth` | Welcome, login, phone number and OTP screens | `auth`, `signin` |
| `onboarding` | Steps 5 to 8 | Onboarding state, in `user` |
| `contacts` | Contacts permission and sync | `contacts` (new) |
| `location` | Location permission, live location, current city | `location` (new), `city` |
| `availability` | Availability step, My Availability | `availability` (new) |
| `home` | Dashboard, bottom bar, Map tab | — |
| `friends` | Nearby Contacts, Ping | `friends` |
| `places` | Nearby Places, Place Details, Saved Places, Add Place, reviews | `places` (new) |
| `notifications` | Push, friend-nearby alerts, Activity tab | `notification` (new) |
| `profile` (Android), `user` (backend) | Profile, privacy controls, Delete account | `user` |
| `release` | Store assets, signing, policy pages | `deploy/render` |
| `docs` | This plan, design and setup docs | README and docs |

## Modules: done and left
Status on 28 December 2026. Only sign-in is in progress; the other modules wait in the [Backlog](#backlog). A `*` marks work that is done but not on `main` yet, and a `†` marks work on a branch that waits for review, with no PR yet.

### core and platform
**Done**
- Android: project with `mock` and `prod` flavors, CI, ktlint, detekt, Hilt, an indigo theme with light and dark modes, type-safe navigation, API contract, Retrofit, fake backend, encrypted session, token refresh, splash routing, branded splash with the tagline, R8.
- Backend: Spring Boot with the Modulith module check, CI, Flyway, Testcontainers, local Postgres, problem-detail errors, Dockerfile\*, live on Render\*.

**Left:** in the [Backlog](#backlog). The Render server and database stay on the free plan until you switch (decided 28 December 2026). The free database expires on 20 January 2027.

### auth
**Done**
- Both: Google and Facebook sign-in (backend: PR #3). Sessions with single-use refresh tokens, and sign out. Sign out everywhere on the backend. Setup notes.
- Android: the Welcome screen, the login screen in the storyboard's style, a mobile number screen with country code and validation, and an OTP screen with 6 digits and a resend countdown (PR #27, on `module/auth`\*).
- Both: phone sign-in through Firebase (decision 1)†. Firebase texts the code and checks it; the server checks Firebase's ID token at `POST /v1/auth/phone`. The account is tied to the Firebase user, and the server does not store the number. Branch `auth/firebase-phone-sign-in` in both repos.
- Render has the Google web client ID and a new Facebook app secret (28 December 2026).

**Left**
- Create the Firebase project: CatchU-Android `docs/setup/social-sign-in.md`, section 4. Until then `prod` builds leave out the mobile number button, and the server answers that phone sign-in is not set up.
- Switch the Meta app to Live. Until then Facebook answers "App not active" to everyone without a role in the app.
- Publish the privacy policy text for phone sign-in before it ships: Firebase, which is Google, receives and keeps the phone numbers. A draft is on catchu-site branch `release/phone-sign-in-policy`, for you to review.
- Delete the Firebase user when an account is deleted. The policy draft promises this within 30 days. Until the backend does it (it needs a Firebase service account), delete the user by hand in the Firebase console, under Authentication, Users.

### onboarding
**Done**
- Android: routing, and steps 5 to 8 as screens (PR #28, on `module/onboarding`\*). Nothing behind the steps is in scope yet: contacts, location and availability are in the backlog.
- Both: a name step for accounts without a name, such as phone sign-ins, with 1 to 25 characters (decision 2)†. `PATCH /v1/me` saves the name and that onboarding is finished, without a city (decision 3), so onboarding no longer comes back after each sign-in†. Branches `onboarding/name-step-and-save` (Android, on top of the auth branch) and `user/save-name-and-onboarding` (backend, with migration V3).

**Left:** in the [Backlog](#backlog).

### docs
**Done:** this plan, the storyboard as the design baseline, the design doc rewritten around it, and the PR template in the module format.

**Left:** keep this plan's status current as modules land.

## Backlog
Waits until sign-in is done (decided 28 December 2026). The [Build order](#build-order) still applies.

### core and platform
- Android: new bottom bar with Home, Map, Add, Activity and Profile (today: Friends, Meetings, Profile).
- Android: Room offline cache, only if lists must work offline. Optional in Phase 1.
- Backend: geo queries (PostGIS, or plain distance math at first). Photo storage, because Render has none (decision 8). Rate limits. A contract test that compares the server's OpenAPI output with `contract/openapi.yaml`.
- Backend: a paid Render instance before testers use the app. The free one sleeps after 15 minutes, and the app's first request then times out.

### onboarding
- After a restart, the user continues at the step they left.
- Take the city from the location; users without location pick one with the city switcher (decision 3).
- Both: Google and Facebook users can add a verified mobile number to their account (contract change).

### contacts
**Done:** nothing yet. `POST /v1/contacts/sync` and `GET /v1/contacts/sync/status` are already in the contract.

**Left**
- Android: the contacts permission with an explanation. Read the numbers, convert them to E.164, hash them with SHA-256, and upload them in batches. A weekly re-sync with WorkManager. Sync can be turned on later from Profile.
- Backend: store the hashes with a server-side HMAC key. Match them against users' verified numbers. Create friend connections in both directions. Match again when a new user verifies their number. Withdrawing consent deletes the uploaded hashes.
- Phase 1 syncs phone contacts only (decision 4).
- Phone sign-in keeps only the Firebase user, not the number. Matching needs a hash of each verified number, saved when the user signs in.

### location
**Done:** nothing yet. The contract has no location endpoints.

**Left**
- Android: the location permission with an explanation, used only while the app is open. "Share live location for 1 hour" runs a foreground service with a visible notification and stops by itself. The dashboard shows the current city.
- Backend: each user's last known location, kept for a short time only. Live-sharing sessions with an end time. Nearby search by distance, limited to people allowed to see you (see availability). The nearest city from the `cities` table.
- Friends see a distance only. They see the exact position only while live location is on (decision 5).
- No background location in Phase 1. Google Play has to approve it, with a declaration and a video.

### availability
**Done:** nothing yet.

**Left**
- Android: the availability step in onboarding, and the My Availability screen. Status, a time range for Custom, an optional schedule, sharing with all synced contacts or selected ones, and the live location switch.
- Backend: a status per user, with an optional time range and schedule. An audience: all connections, or a chosen list. Friends see the status only if they are in the audience (contract change).

### home
**Done:** nothing yet. Today the app opens at a Friends tab.

**Left**
- Android: the dashboard with the greeting, the current city with a city switcher, the six tiles, the "New to this place?" banner, the bell that opens Activity, and the new bottom bar. The Map tab shows friends and places on one map. "Stays & Rooms" opens Nearby Places filtered to stays.
- "My Plans & Visits" has no screen in the storyboard (decision 10).

### friends
**Done:** on the backend, the friend connections table and `GET /v1/friends?scope=city|all`. On Android, a placeholder tab.

**Left**
- Android: Nearby Contacts with the filters All, Nearby, My Contacts and Available. Search. Distance and status. Ping and Message (decision 6). Friend detail, hide and block.
- Backend: the list sorted by distance and filtered by availability, instead of by city. Hide and block (already in the contract). Pings, which arrive as push notifications (contract change).

### places
**Done:** nothing yet.

**Left**
- Android: a Google Maps map and a list, with the filters All, Stays, Restaurants and Cafés. Rating, distance and price level. Directions through the Google Maps app. Place Details with photos, amenities, the Overview, Reviews and Photos tabs, and Good and Bad counts. Add Review. Save with the heart (Saved Places). The Add Place form.
- Backend: nearby places from the Google Places API, called by the server so the key stays there, and merged with community places. Only Google's place IDs are stored, because Google forbids storing other Places content. Community places, reviews and saved places in our own database. Photo upload, up to 5 per place. Reports for places, reviews and photos. Community places appear after approval (decision 7).
- Google Play: reviews and photos are user-generated content. Play requires a way to report content and block users, plus published rules (the Terms of Service).

**Needs:** a Google Maps Platform billing account, a Maps SDK key restricted to the app, a Places API key on the server, and photo storage.

### notifications
**Done:** nothing yet. `POST /v1/me/devices` and `GET /v1/notifications` are already in the contract.

**Left**
- Android: Firebase Cloud Messaging. Device registration. Notification channels. The notification permission on Android 13 and later. The "friend nearby" notification with View on Map and Say Hello. Ping notifications. The Activity tab with recent notifications.
- Backend: device tokens and sending through FCM. A "friend nearby" alert when a friend who shares with you comes within a set distance, at most once per friend per day. Pings.

**Needs:** a Firebase project.

### profile and user
**Done:** `GET /v1/me`. Sign out. Delete account in both repos (backend: PR #4).

**Left**
- Android: show and edit the name and photo. Linked sign-in methods. All privacy controls in one place: contacts sync, location, availability audience and live location. Sign out on every device.
- Backend: `PATCH /v1/me` (shared with onboarding), photo upload, and linking sign-in methods. Deleting an account must also delete the new data: locations, availability, contact hashes, pings, devices, and community content as decision 9 says.

### release
**Done:** branded splash, R8, new app icon, prod builds that point at Render, and the privacy policy and account-deletion pages.

**Left**
- Update the privacy policy before any Phase 1 feature ships. Today it says "We do not collect your precise location. We only use the city you pick.", and it says nothing about contacts, photos or reviews. Phone numbers have a draft (see auth). Update the Play Data safety form to match.
- Write a Terms of Service page. The login screen links to it, and Play needs rules for user content.
- A release signing key and Play App Signing. A Google sign-in client for the release package `com.catchu.app`.
- An accessibility and dark-mode check. Compose UI tests for the main journeys on `mock`.
- Switch the Facebook app to Live in Meta.
- Play internal testing.

## Build order
1. **Clean up:** done on 27 December 2026. All open work went through the module branches into `main`, and no `feat/` branches are left.
2. **auth:** Welcome, login screen, phone sign-in, the name step, and `PATCH /v1/me`. In progress; everything after it is in the backlog.
3. **onboarding:** what is behind steps 5 to 8 comes with the contacts, location and availability modules.
4. **home:** the dashboard and the new bottom bar. Tiles open their screens as each module lands.
5. **contacts:** sync and matching.
6. **location** and **availability:** both are needed before friends can be shown as nearby.
7. **friends:** Nearby Contacts and Ping.
8. **places:** nearby places, details and saved places first; then Add Place, reviews and photos.
9. **notifications:** push, pings, friend-nearby alerts and Activity.
10. **release:** policy, terms, Data safety, signing, tests, then Play internal testing. Start the policy and the terms early: they must be live before testers get Phase 1.

## Decisions
Decisions 1, 2, 3 and 11 were decided on 28 December 2026. The others are **Proposed**: each is a recommendation that waits for a decision.

| # | Decision | Recommendation | Needed for |
|---|---|---|---|
| 1 | How is the OTP sent? | **Decided: Firebase phone sign-in.** Google sends the SMS, so there is no SMS contract and no DLT registration. The backend verifies a Firebase token, as it already does for Google. The alternative, an SMS provider such as MSG91 or Twilio, needs the sender and message template registered on DLT in India. | auth |
| 2 | Name for phone users | **Decided: ask for it** in a short step, 1 to 25 characters. Google and Facebook already provide one. | onboarding |
| 3 | Is a city required? | **Decided: no.** Onboarding finishes without one. Taking it from the location, with the city switcher for users without location, is in the backlog. | onboarding |
| 4 | Where do friends come from? | **Phone contacts only** in Phase 1. Google contacts need Google to verify a sensitive scope. Facebook's friend list needs App Review, and only returns friends who also use the app. | contacts |
| 5 | What do friends see? | **A distance only**, and the exact position only while live location is on. Location is used only while the app is open. | location |
| 6 | Ping and Message | **Ping** is one tap that sends "I'm nearby, want to meet?" as a push, limited per friend. **Message** opens WhatsApp or SMS for now; in-app chat comes later. | friends |
| 7 | Community places | Show them **after you approve them**. Google places come live from Google. | places |
| 8 | Photo storage | **Firebase Storage**, in the same Firebase project as phone sign-in and push. Otherwise S3 or Cloudflare R2. | places, profile |
| 9 | Deleted accounts and community content | **Delete their reviews and photos. Keep places they added, without their name.** | profile, places |
| 10 | "My Plans & Visits" | **Hide it** until Phase 2, together with meetings, events and hangouts. | home |
| 11 | Spelling of the name | **Decided: Catch U** everywhere users see it, as in the storyboard. Code, package names, the email address and the legal name CatchU India stay as they are. | release |

## Services and accounts
| Service | Needed for | Status |
|---|---|---|
| Google Cloud OAuth clients (Android and web) | Google sign-in | Web client ID set, on Render too (28 December 2026) |
| Meta app in Live mode | Facebook sign-in for everyone | In Development mode: Facebook answers "App not active". New app secret on Render (28 December 2026) |
| Firebase project | Phone sign-in, push, photo storage (decisions 1 and 8) | Not created. Phone sign-in in `prod` waits for it |
| Google Maps Platform, with billing | Maps and nearby places | Not created |
| SMS provider with DLT registration | Phone OTP | Not needed: Firebase sends the SMS (decision 1) |
| Paid Render instance and database | A server that doesn't sleep, and backups | Free plan until you switch (decided 28 December 2026); the free database expires 20 January 2027 |
| Terms of Service page | Login screen, user content | Not written |
| Play Console | Release | In progress |

## Changes from the 40-day plan
| 40-day plan | Phase 1 |
|---|---|
| One PR per day, `feat/dNN-<slug>` branches off `main` | Module branches; work branches `<module>/<what-it-does>` cut from the current branch and deleted after merging |
| Friends who live in your city, then meetings | Nearby friends, availability and places |
| Onboarding: name, city and photo (Day 8) | Contact sync, location and availability; a name step for phone users |
| Same-city friends list (Days 13 and 32) | Nearby Contacts, by distance and availability |
| Meetings (Days 15–17 and 33–34) | After Phase 1, with events and hangouts |
| Google and Facebook friend sync (Days 12 and 31) | After Phase 1 (proposed) |
| Account deletion: soft delete, purge after 30 days (Day 27) | Deleted at once (already built) |
| A VPS with Docker Compose and Caddy (Day 37) | Render |
| Room offline cache (Day 9) | Optional |

Kept from the 40-day plan: contract first with the `mock` flavor, Spring Modulith modules, consent before any sync, push notifications, account deletion, and the privacy policy.

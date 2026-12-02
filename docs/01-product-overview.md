# 01: Product Overview

## Problem

Families and students who want to start a sport have trouble finding courses. They don't know:
- which courses exist near them
- which branches (sports) and sub-branches are offered where
- which courses fit the athlete's age and gender
- the schedule, duration and price
- how to contact the provider and apply

Providers (clubs, schools, individual coaches) in turn have no central place to be found and to gather athletes.

## Solution

A single platform with two sides:

| Side | Who | Main jobs |
|---|---|---|
| **User side** | Parents, students, adults looking for a course | Search and filter courses, view provider and course pages, contact the provider, apply, follow application status, see the course space once accepted |
| **Provider side** | Clubs, sports schools, individual instructors / PTs | Create a provider page and course pages, review applications, accept or reject them, run each course's space (announcements), get notified of new applications |

Courseman is a **middleman**. Providers own their information and are responsible for whether it's correct. That has to be stated in the terms of use and in the UI.

## Core principles

1. **Free and effortless for users.** The goal is to get families and children excited about starting a sport. Users never pay: no application fee, no subscription.
2. **Providers pay.** They gain athletes and visibility (effectively advertising). The pricing model is still open (monthly subscription, tiers, per listing…). See open questions.
3. **Filtering is central.** Search with many combined filters is the heart of the user side.
4. **Contact outside the app is always possible.** Every provider must give at least a phone number or an email. **In-app chat is in the first version** (decided 2026-11-28), but it doesn't replace direct contact.
5. **Disability inclusion is a focus.** Families of children with disabilities have the hardest time finding suitable courses. Providers can say whether they work with athletes with disabilities, which disability types, and whether courses are inclusive or disability-specific (e.g. wheelchair basketball). Users can filter by all of it. The apps and web app themselves must also be accessible: screen readers (VoiceOver / TalkBack), Dynamic Type / large text, sufficient contrast, WCAG 2.1 AA on the web.
6. **Health warnings are visible.** Courses can state exclusions ("not suitable for heart conditions"), which are shown before applying.
7. **Not only clubs.** The provider model has to fit a large club with many locations as well as a single PT.

## Actors and roles

| Role | Description |
|---|---|
| Guest | Not logged in. **Can't search or view pages** (decided 2026-11-28). Only sign-up / login. |
| User | Has an account (**18+ only**). Applies for themself or for people they act for, such as their children. |
| Provider manager | Manages a provider: its pages, courses, applications and course spaces. Has admin rights there. |
| Platform admin | The app owner: support, handling reports (chat, wrong info), deletion requests where needed, and seeing the full activity log. **No approval step for new providers or courses:** they publish immediately, because providers pay (decided 2026-11-28). |

**Decided (2026-11-28):**
- **One account = one type.** An account is either a *user* account or a *provider manager* account, never both. Someone who is both a parent and a coach needs two accounts (e.g. two emails). This keeps roles, data access and KVKK deletion simple.
- **A provider can have several managers** (e.g. club staff). Whether managers get different permission levels (owner vs staff) is decided in phase 2.

## Main features (scope overview)

- Provider page, with course pages under it
- Course search with filters and location
- Application forms, kept separate from user accounts
- Application statuses, plus email and push notifications on status changes
- Withdrawing an application
- Notifications to providers about new applications
- Course space for accepted athletes (announcements, cancellations, updates)
- Contact buttons (phone and email) and **in-app chat** between a user and a provider
- Events as a tab in each course space (matches, tournaments, camps)
- Provider stats and reports: visibility funnel, applications, demand insights, Excel / PDF exports (doc 10)
- Interested branches on the user profile (maybe)
- KVKK-compliant data deletion

## Platforms

One API and three clients:

| Client | Users | Providers |
|---|---|---|
| iOS app | ✅ main channel | ✅ |
| Android app | ✅ main channel | ✅ |
| Web app | optional | ✅ **main channel** (managing many courses is easier on a big screen) |

**Decided (2026-11-28): one mobile app per platform.** Sign-up asks "I'm looking for a course" or "I offer courses". After login, the app shows the user or the provider experience based on the account type. Provider features on mobile are kept small (new-application notifications, accept / reject, announcements); full management is on the web. If the provider side grows a lot, it can be split into its own app later.

## Out of scope (for now)

- Taking payments for course fees. Providers show prices; users pay providers directly outside the app. **How providers pay Courseman is decided later.**
- Taking official competition registrations. For national or official events, registration stays with the official bodies (federations etc.). Courseman only shows such events.
- Verifying provider information.

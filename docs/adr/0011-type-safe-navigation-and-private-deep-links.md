# 11. Type-safe navigation with private deep links

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

Navigation used string routes such as `"medication_action/{id}/{time}"`, built in one place and
parsed in another, so a typo or a wrong argument type only failed at runtime.

Tapping a reminder notification sent a `dosecue://` link that `MainActivity` didn't accept, so
it did nothing. The obvious fix, an intent filter for the scheme, would let any app or web page
open the dose screen with whatever IDs it liked.

With feature modules ([0001](0001-modularize-by-layer-and-feature.md)), there's a further
question: who knows where "add medication" leads, if features can't depend on each other?

## Decision

- **Each feature owns its routes and screens.** It defines `@Serializable` route types, a
  `NavGraphBuilder` extension that registers its screens (for example `doseScreen(onNavigateBack)`)
  and `NavController.navigateTo…` helpers. Anything that leaves the feature is a callback
  parameter.
- **ViewModels read their arguments with `savedStateHandle.toRoute<…>()`**, never by string
  key. One screen has one route: adding and editing a medication share `MedicationFormRoute`,
  where a null id means a new medication.
- **[`DoseCueNavHost`](../../app/src/main/kotlin/com/ip/dosecue/navigation/DoseCueNavHost.kt) in
  `:app` is the only place that connects features**, by passing the callbacks.
- **The dose link format is defined once**, in
  [`DeepLinks`](../../core/common/src/main/kotlin/com/ip/dosecue/core/common/DeepLinks.kt). The
  notification builds links with it, and the dose route's `navDeepLink` matches against it.
- **The `dosecue` scheme is not declared in any intent filter.** The notification opens
  `MainActivity` with an explicit `PendingIntent`, so only the app itself can open the link.

## Consequences

- Arguments are typed on both ends: callers pass route objects, and ViewModels read the same
  objects back. A missing or wrongly typed argument doesn't compile, and renaming a route
  property changes both sides together.
- Features stay independent, and the whole graph is readable in one file.
- One contract is invisible to the compiler. `DeepLinks.dose()` writes the link's path segments
  in the order of `DoseRoute`'s properties, and reordering those properties would make every
  reminder open the wrong dose.
  [`DoseDeepLinkTest`](../../feature/dose/src/test/kotlin/com/ip/dosecue/feature/dose/navigation/DoseDeepLinkTest.kt)
  resolves a real notification link through the dose destination, and fails if the two
  disagree.
- Tests build a `SavedStateHandle` from a route object (`SavedStateHandle(route = …)` from
  `navigation-testing`), the same way navigation fills it. That stores the arguments in a real
  `Bundle`, so those ViewModel tests run under Robolectric.

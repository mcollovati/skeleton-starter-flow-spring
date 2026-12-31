# Links that leave the application, in browserless tests

Reproducer for [vaadin/browserless-test#421](https://github.com/vaadin/browserless-test/issues/421),
fixed by [vaadin/browserless-test#422](https://github.com/vaadin/browserless-test/pull/422).

`AnchorTester` looks only at the path of an `href`. A click on
`https://vaadin.com/other` shows the application route `other`, so a test
passes on a view that the user never reaches with that link.

- `LinkCase`: the links, each with what a click on it does
- `LinksView` (`/links`): one `Anchor`, `Breadcrumbs` or `SideNav` per link
- `LinksViewTest`: clicks each link through its tester
- `LinksViewIT`: clicks each link in Chrome, with the same expectations

## In a browser

    mvn -Pit verify -Dtest=MainViewTest

Needs Google Chrome and a free port 8080. All 177 checks pass, so the
browserless tests expect what a browser does. Requests to vaadin.com
are answered by the test. `-Dtest=MainViewTest` leaves out the other
browserless tests, which would stop the build before the browser test.

## In a browserless test

    mvn test -Dtest=LinksViewTest

`browserless.version` in `pom.xml` is 25.5.0-alpha1, without the fix.
15 of 19 checks fail:

| Link | Tester without the fix | Browser |
|---|---|---|
| Anchor `https://vaadin.com` | `MainView` | leaves the application |
| Anchor `https://vaadin.com/other`, `//vaadin.com/other` | `OtherView` | leaves the application |
| Anchor `mailto:` | `NullPointerException` | mail client |
| Anchor `other`, router-ignore | `OtherView` through the router | full page load |
| Anchor `other`, target `_blank` | `OtherView` in the same window | new window |
| Breadcrumbs `https://vaadin.com/other` | `RouteNotFoundError` | leaves the application |
| Breadcrumbs, URL of the application itself | `RouteNotFoundError` | `OtherView` |
| SideNav, URL of the application itself | external navigation | `OtherView` |
| Breadcrumbs and SideNav `#sec` | stays on `LinksView` | `MainView`, URL `/#sec` |

The other 4 failures are `navigate()` on the external anchors. #422 makes it
throw `IllegalStateException`.

## With the fix

Build `main` of browserless-test under its own version. Then run:

    mvn test -Dvaadin.version=25.5-SNAPSHOT -Dbrowserless.version=<version>

Failing checks per version. `main` at `188cd6c3` contains the fixes for #421,
#460, #461, #462, #463, #468 and #471.

| Test | Checks | 25.5.0-alpha1 | `main` |
|---|---|---|---|
| `LinksViewTest` | 19 | 15 | 0 |
| `AnchorsViewTest` | 14 | 12 | 0 |
| `HrefsViewTest` | 61 | 46 | 0 |
| `ContextPathViewTest` | 8 | 7 | 0 |
| `ListenersViewTest` | 14 | 12 | 0 |
| `ChangingLinksViewTest` | 16 | 1 | 0 |
| `ListenerCasesViewTest` | 21 | 16 | 4 |
| `RouterLinksViewTest` | 5 | 5 | 0 |
| `RouterLinkCasesViewTest` | 63 | 32 | 0 |

The sections below describe the state before these fixes, unless they say
otherwise.

### Known failures

These 4 checks still fail on `main`:

| Test | Checks | Reason | Issue |
|---|---|---|---|
| `ListenerCasesViewTest` | 1 | a listener on a parent is not called if it has the filter `DomEventFilter.isTargetMatching(…)` | [#470](https://github.com/vaadin/browserless-test/issues/470) |
| `ListenerCasesViewTest` | 2 | the same with a custom filter, or an expression that depends on the event's target | [#325](https://github.com/vaadin/browserless-test/issues/325) |
| `ListenerCasesViewTest` | 1 | the link is followed if a listener on a parent has `preventDefault()` with a condition on the event's target | [#325](https://github.com/vaadin/browserless-test/issues/325) |

To run only the tests that pass completely on `main`:

    mvn test -Dvaadin.version=25.5-SNAPSHOT -Dbrowserless.version=<version> -Dtest='LinksViewTest,AnchorsViewTest,ContextPathViewTest,ListenersViewTest,ChangingLinksViewTest,RouterLinksViewTest,HrefsViewTest,RouterLinkCasesViewTest'

## Other differences between `AnchorTester` and a browser

These are not part of #421, but #422 fixes all of them except:

- `../other`, `wildcard\a` and `query?q=100%` ([#463](https://github.com/vaadin/browserless-test/issues/463))
- the click listener ([#460](https://github.com/vaadin/browserless-test/issues/460))

The code:

- `AnchorCase`: the anchors, each with the view that a click leads to
- `AnchorsView` (`/anchors`): one `Anchor` for each case
- `AnchorsViewTest`: clicks each anchor through `AnchorTester`
- `AnchorsViewIT`: clicks each anchor in Chrome, with the same expectations

Run them with:

    mvn test -Dtest=AnchorsViewTest

The 14th check calls `AnchorTester.getQueryParameters()`, which decodes the
query twice without #466.

Without the fix, 11 of the 13 click checks fail. The two that pass are
`query?q=100%`, and the target `_SELF`, which only failed with earlier versions
of #422, such as `207dfe8e`.

For `query?q=100%`, the test expects an `IllegalArgumentException`: the server
only logs the error, but a test should see it.

| Anchor | Tester without the fix | Browser |
|---|---|---|
| `query?q=a%26b` | `{q=[a], b=[]}` | `{q=[a&b]}` |
| `query?q=a\|b` | `IllegalArgumentException` | `{q=[a\|b]}` |
| `http://localhost:8080/query?q=a b`, `./query?q=a b` | `IllegalArgumentException` | `{q=[a b]}` |
| `./other` | `IllegalStateException` | `OtherView` |
| `../other` | `IllegalStateException`, with #422 `InvalidLocationException` | `OtherView` |
| `query?q=100%` | `IllegalArgumentException`, with #422 `QueryView` | the server fails to decode it, stays on the view |
| `wildcard/a//b` | parameter `a//b` | parameter `a/b` |
| `wildcard\a` | `IllegalArgumentException`, with #422 `IllegalStateException` | parameter `a` |
| `slack://open` | leaves the view for another one | stays on the view |
| `other`, target `_SELF` | `OtherView` | `OtherView` |
| `other`, with the `download` attribute | `OtherView` | downloads, stays on the view |
| `other`, with a click listener that prevents the default action | `OtherView`, listener not called | listener called, stays on the view |

## Click listeners

Reported as [#460](https://github.com/vaadin/browserless-test/issues/460), a follow-up to #422. `AnchorTester.click()` and
`BreadcrumbsTester.clickItem(…)` follow the link without firing a DOM `click`
event. Listeners added with `Element.addEventListener("click", …)` are not
called, and `preventDefault()` does not stop the navigation. `SideNavTester`
behaves like a browser in these cases.

- `ListenerLink`: the links
- `ListenersView` (`/listeners`): each link twice, with a listener that prevents
  the default action and with one that does not
- `ListenersViewTest`: clicks each link through its tester
- `ListenersViewIT`: clicks each link in Chrome, with the same expectations.
  It reads from `ClickedView` (`/clicked`) which listener was called.

Run them with:

    mvn test -Dtest=ListenersViewTest

With #422 at `ed81383c`, 10 of 14 checks fail. The 4 that pass are the two for
`SideNav`, and the external and router-ignored anchors without
`preventDefault()`. For these two anchors, the test does not check that the
listener is called. In Chrome that depends on timing: the event is lost when the
new page replaces the current one first. In 10 clicks each, the listener was
called at most once when the new page loaded immediately, and every time when it
took half a second.

Without #422, 12 of 14 checks fail.

### Listeners that change the link

The browser follows a link as it was when it was clicked, even if a click
listener then disables, hides or removes it, or changes its href.

- `ChangingLinksView` (`/changing-links`): an `Anchor`, a `Breadcrumbs` item,
  a `SideNav` item and a `RouterLink` for each of these changes
- `ChangingLinksViewTest`: clicks each link through its tester
- `ChangingLinksViewIT`: clicks each link in Chrome, with the same expectations

Run them with:

    mvn test -Dtest=ChangingLinksViewTest

15 of 16 checks pass, with and without #422. `SideNavTester` fails when the
listener changes the path: it follows the new one. The checks for `Anchor`,
`Breadcrumbs` and `RouterLink` pass only because their listeners are not
called. They are there for the fixes of #460 and #461: 5 of those for `Anchor`
and `Breadcrumbs` fail if it reads the link after the listeners
have run, as `SideNavTester` does.

### Other listener cases

Tracked in [#468](https://github.com/vaadin/browserless-test/issues/468), fixed by
[#469](https://github.com/vaadin/browserless-test/pull/469).

- `ListenerCase`: the links, each with a click listener on it or on its parent
- `ListenerCasesView` (`/listener-cases`): one link for each case
- `ListenerCasesViewTest`: clicks each link through its tester
- `ListenerCasesViewIT`: clicks each link in Chrome, with the same expectations

Run them with:

    mvn test -Dtest=ListenerCasesViewTest

These 15 of 21 checks fail without #469:

| Link | Tester | Browser |
|---|---|---|
| Breadcrumbs item without a path | `IllegalStateException` | listener called, stays on the view |
| Anchor with a `DownloadHandler` | `IllegalStateException` | listener called, downloads |
| Anchor or RouterLink, listener on its parent | listener not called | listener called, `OtherView` |
| the same, listener prevents the default action | `OtherView`, listener not called | listener called, stays on the view |
| Anchor, component click listener on its parent | listener not called | listener called, `OtherView` |
| Anchor, listener on its parent with a filter that depends on the event's target (3 checks) | listener not called | listener called, `OtherView` |
| the same with `preventDefault()` | `OtherView`, listener not called | listener called, stays on the view |
| nested SideNav item, listener on the item that contains it | listener not called | listener called, `OtherView` |

#469 logs a warning for these filters, except for an expression without
`preventDefault()`.

The other 3 are an anchor whose own listener removes the anchor, hides the
parent, or opens a modal dialog. The listener on the parent is still called in a
browser. It is not called if the listener on the anchor removes or disables the
parent, or stops the propagation.

## RouterLink

Reported as [#461](https://github.com/vaadin/browserless-test/issues/461). `RouterLinkTester` has some of
the same problems as `AnchorTester`. #422 does not change it.

- `RouterLinksView` (`/router-links`): one `RouterLink` for each case
- `RouterLinksViewTest`: clicks each link through `RouterLinkTester`
- `RouterLinksViewIT`: clicks each link in Chrome, with the same expectations

Run them with:

    mvn test -Dtest=RouterLinksViewTest

All 5 checks fail, with and without #422:

| RouterLink | Tester | Browser |
|---|---|---|
| target `_blank` | `OtherView` in the same window | new window |
| query parameter `q` with the value `a&b` | `{q=[a], b=[]}` | `{q=[a&b]}` |
| with a click listener | `OtherView`, listener not called | listener called, `OtherView` |
| with a click listener that prevents the default action | `OtherView`, listener not called | listener called, stays on the view |
| a subclass with `ClickNotifier` and a click listener | `OtherView`, listener not called | listener called, `OtherView` |

#466 fixes all 5.

### Other RouterLink cases

- `RouterLinkCase`: path parameters and queries with special characters, a
  route with a non-ASCII character, targets, the `router-ignore` and `download`
  attributes, and a link without a route, each with what a click does
- `RouterLinkCasesView` (`/router-link-cases`): one `RouterLink` for each case
- `RouterLinkCasesViewTest`: `click()` and `navigate()` for each link
- `RouterLinkCasesViewIT`: clicks each link in Chrome, with the same expectations

Run them with:

    mvn test -Dtest=RouterLinkCasesViewTest

32 of 63 checks fail with 25.5.0-alpha1. #466 fixes all but 7, and
[#472](https://github.com/vaadin/browserless-test/pull/472) fixes those
([#471](https://github.com/vaadin/browserless-test/issues/471)):

| RouterLink | Tester without #472 | Browser |
|---|---|---|
| without a route | `MainView` | stays on the view |
| attribute `router-ignore` (3 checks) | the target view through the router | full page load |
| attribute `download`, also with `router-ignore` | `OtherView` | downloads, stays on the view |
| attribute `download`, target `_blank` | new window | downloads, stays on the view |

A `RouterLink` to the root route has an empty `href`, so it is followed, unlike
one without a route.

Flow decodes only wildcard parameters. The view gets other path parameters, such
as `plain/a%20b` and `template/a%20b`, as they are in the URL, also in a
browser. Before #466, the tester decoded them.

## More hrefs that a browser resolves

More links for [#463](https://github.com/vaadin/browserless-test/issues/463):
`..` segments, square brackets, backslashes, a lone `%` in the path, query and
fragment, valid escapes and non-ASCII characters, in `Anchor`, `SideNav` and
`Breadcrumbs`.

- `HrefCase`, `HrefsView` (`/hrefs`), `HrefsViewTest`, `HrefsViewIT`
- `ContextPathCase`, `ContextPathView` (`/context-path`),
  `ContextPathViewTest`, `ContextPathViewIT`: `..` in an application with the
  context path `/ctx`

Run them with:

    mvn test -Dtest='HrefsViewTest,ContextPathViewTest'
    mvn -Pit verify -Dtest=MainViewTest -Dit.test=HrefsViewIT
    SERVER_SERVLET_CONTEXT_PATH=/ctx mvn -Pit verify -Dtest=MainViewTest -Dit.test=ContextPathViewIT

`HrefsViewTest` accepts an exception from the tester for a link that the server
fails to decode, as no other view is shown.

Without #472, 5 links with square brackets fail
([#471](https://github.com/vaadin/browserless-test/issues/471)):

| Link | Tester without #472 | Browser |
|---|---|---|
| Anchor and Breadcrumbs `../wildcard/a[1]` | `InvalidLocationException` | parameter `a[1]` |
| Anchor `../wildcard/%[100%]` | `InvalidLocationException` | parameter `%[100%]` |
| Anchor `http://localhost:8080/x/../wildcard/a[1]` | leaves the application | parameter `a[1]` |
| Anchor `plain/a b[1]` | parameter `a b[1]` | parameter `a%20b[1]` |

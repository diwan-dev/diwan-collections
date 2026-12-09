# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Fourteen default methods on `EnumerableList`: `sortBy` (two forms), `sortUsing`, `unique` (two
  forms), `duplicates` (two forms), `diff`, `intersection`, `partition`, `pluck`, `implode` (two
  forms) and `join`.
- `SortDirection`, the direction of `sortBy`.
- `Partition<T>`, the result of `partition`, with `passed`, `failed`, `component1` and
  `component2`.
- Fourteen default methods on `EnumerableList`: `filter`, `reject`, `map`, `flatMap`, `each`,
  `eachWhile`, `tap`, `pipe`, `applyWhen` (two forms), `applyUnless` (two forms), `concat`,
  `reverse`, `zip` and `pad`.
- A `codeSize` Gradle task.
- BREAKING for Kotlin callers: on a list that is an `EnumerableList`, Kotlin `map`, `filter`,
  `flatMap` and `zip` calls now reach the library member and return an `EnumerableList`
  (read-only), and `reverse()` returns a new list instead of reversing in place.
- `DiwanCollectionsErrorCode`, with the seven codes of the package.
- `DiwanCollectionsException`, the root of the errors the package throws on purpose.
- Protected hooks `newList` and `sameness` on `AbstractEnumerableList`.
- Dependency on `diwan-contracts` 0.2.0.

### BREAKING
- `range` and `pad` overflow throw `DiwanCollectionsException` instead of
  `IllegalArgumentException`.
- A null sort key in `sortBy`, a null result in `flatMap`, and a null result of an `applyWhen` or
  `applyUnless` callback throw `DiwanCollectionsException` instead of `NullPointerException`.
- Every message of the errors above starts with the code and a colon, for example
  `diwan.collections.ITEM_NOT_FOUND: No item was found.`
- `ItemNotFoundException` and `MultipleItemsFoundException` now extend
  `DiwanCollectionsException` (a `DiwanException`) instead of `RuntimeException` directly. They are
  still `RuntimeException`s.
- New runtime dependency `diwan-contracts` 0.2.0, and the module now requires it.

## [0.1.0] - 2026-12-08

### Added
- `Enumerable<T>` in package `org.aristonis.diwan.collection`: a read-only sequence with `stream`,
  `toList`, `toSet`, `toMap`, `groupBy`, `count`, `isEmpty` and `findFirst`.
- `EnumerableList<T>`: a read-only `List` that is also an `Enumerable`, with `EnumerableList.of`
  to make a read-only copy.
- `AbstractEnumerableList<T>`: a base class whose change methods are final and throw
  `UnsupportedOperationException`; a subclass supplies `get(int)` and `size()`.
- Factories on `EnumerableList`: `EnumerableList.empty`, `make`, `times` and `range`.
- Access methods on `EnumerableList`: `findFirst(Predicate)`, `findLast`, `lastWhere`,
  `firstOrFail`, `sole`, `containsWhere`, `doesntContainWhere`, `isNotEmpty` and `search`.
- `ItemNotFoundException` and `MultipleItemsFoundException` (with `getCount()`), thrown by the
  access methods when no item or more than one item is found.
- `ai/` folder with an `AGENTS.md` rules file and the skills `diwan-collections-usage` and
  `diwan-collections-report-issue` for coding agents.

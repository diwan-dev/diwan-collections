# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

Changes since the last release are in [CHANGELOG_UNRELEASED.md](CHANGELOG_UNRELEASED.md) until they ship.

## [0.2.0] - 2026-12-31

### Added
- A static method `EnumerableList.adopt(List)` that returns a read-only list reading from a list you
  hand over, without copying it. Changing the source while `iterator()` or a for-each runs throws
  `ConcurrentModificationException`.
- Twelve default methods on `EnumerableList` that total or summarise a list: `sum`, `sumDouble`,
  `sumDecimal` (two forms), `avg`, `median`, `min`, `max`, `mode` (two forms), `percentage`,
  `percentageDecimal` (two forms), `reduce` and `every`.
- Two error codes: `SUM_OVERFLOW` and `SCALE_TOO_SMALL`.
- Fourteen default methods on `EnumerableList`: `sortedBy` (two forms), `sortUsing`, `unique` (two
  forms), `duplicates` (two forms), `diff`, `intersection`, `partition`, `pluck`, `implode` (two
  forms) and `join`.
- `SortDirection`, the direction of `sortedBy`.
- `Partition<T>`, the result of `partition`, with `passed`, `failed`, `component1` and
  `component2`.
- Fifteen default methods on `EnumerableList`: `filter`, `reject`, `map`, `flatMap`, `each`,
  `eachWhile`, `tap`, `pipe`, `applyWhen` (two forms), `applyUnless` (two forms), `concat`,
  `reverse`, `zip` (stops at the shorter side), `zipAll` (pads the shorter side with `null`) and
  `pad`.
- `DiwanCollectionsErrorCode`, with the twenty-two codes of the package.
- `DiwanCollectionsException`, the abstract root of the errors the package throws on purpose.
- One exception class for each error code, in package `org.aristonis.diwan.collection.exception`:
  `DiwanCollectionsRangeTooLargeException`, `DiwanCollectionsPadSizeTooLargeException`, `DiwanCollectionsNullSortKeyException`,
  `DiwanCollectionsNullFlatMapResultException`, `DiwanCollectionsNullCallbackResultException`, `DiwanCollectionsGroupCountTooSmallException`,
  `DiwanCollectionsStepTooSmallException`, `DiwanCollectionsSizeTooSmallException`, `DiwanCollectionsSumOverflowException`, `DiwanCollectionsScaleTooSmallException`,
  `DiwanCollectionsPathValueTypeMismatchException`, `DiwanCollectionsEmptyPathException`, `DiwanCollectionsPathMalformedException`,
  `DiwanCollectionsPathSetConflictException`, `DiwanCollectionsPathKeyNotSegmentException` and `DiwanCollectionsPathCycleException`. The two
  existing classes, `DiwanCollectionsItemNotFoundException` and `DiwanCollectionsMultipleItemsFoundException`, are kept.
- Protected hooks `newList` and `sameness` on `AbstractEnumerableList`.
- Dependency on `diwan-contracts` 0.4.0.
- Twelve default methods on `EnumerableList` that return a flat subset: `take`, `takeLast`, `skip`, `slice` (two
  forms), `nth` (two forms), `forPage`, `takeUntil`, `takeWhile`, `skipUntil` and `skipWhile`.
- Five default methods on `EnumerableList` that return lists of lists: `chunk`, `chunkWhile`,
  `split`, `splitIn` and `sliding` (two forms).
- Four error codes: `GROUP_COUNT_TOO_SMALL`, `STEP_TOO_SMALL`, `SIZE_TOO_SMALL` and
  `COUNT_TOO_SMALL` (a count below 0 in `take`, `takeLast` or `skip`; context key `count`).
- `EnumerableMap<K, V>`, a read-only map that keeps the order of its entries, with `of` (copies),
  `adopt` (no copy), `empty`, `values` (an `EnumerableList`), and thirteen default methods: `flip`,
  `sortKeys` (three forms), `only`, `except`, `filter`, `mapWithKeys`, `keyBy`, `groupBy`,
  `countBy`, `mergeWith` and `union`. The functions of `filter`, `mapWithKeys`, `keyBy`, `groupBy`
  and `countBy` take the key first and the value second, the same order as `Map.forEach`.
- Six default methods on `EnumerableList` that build an `EnumerableMap`: `flip`, `mapWithKeys`,
  `keyBy`, `groupBy` and `countBy` (two forms).
- `EnumerableMap.sortKeys(Comparator)` returns a read-only map ordered by key with a comparator.
  Every key is kept, ties keep their order, and the comparator decides how a `null` key sorts.
  A bare `sortKeys(null)` does not compile (two overloads match); cast to the intended type.
- `EnumerableMap.mergeWith(Map)` returns a new read-only map where the other map's values win on a
  shared key. It is named `mergeWith` because `Map.merge` is the JDK method that changes a map in
  place and throws on a read-only map.
- `EnumerableMap.union(Map)` returns a new read-only map where this map's values win on a shared
  key, including a stored `null`.
- `Arr`, static helpers that read and write nested maps and lists by a dot path: `get`, `getAs`,
  `has` (two forms), `set`, `forget`, `dot`, `undot`, `dataGet` (two forms) and `dataSet` (two
  forms). A string path always splits on every dot; a key that holds a dot is reached only with a
  segment list in `dataGet` or `dataSet`. A caller map stays a map and a caller list stays a list.
  `set`, `undot` and `dataSet` create a list only for keys `0` to `n-1` in order, otherwise a map.
  Writes return a new read-only map or list and leave the input unchanged.
- `Arr.dataFill` (two forms: a dot path, or a segment list) writes a value only where the last
  segment is missing. A stored `null` and every falsy value count as present and are kept. A `*`
  fans out over every element, and a `*` as the last segment writes nothing. A scalar or a stored
  `null` in the way throws `PATH_SET_CONFLICT`.
- `Arr.dataForget` (two forms: a dot path, or a segment list) removes the value at a path. A `*`
  fans out over every element, and a `*` as the last segment removes nothing. Removing a list
  element shifts the later indexes down by one. When nothing is there to remove, the result is the
  root itself or a read-only copy of it, and a `null` or scalar root is returned as it is.
  Both forms return a read-only result and leave the input unchanged.
- A static method `EnumerableList.wrap(T)` that returns a one-element list, or an empty list for
  null.
- Two error codes: `PATH_VALUE_TYPE_MISMATCH` (context keys `member`, `expected` and `actual`) and
  `EMPTY_PATH`.
- Four error codes: `PATH_MALFORMED` (an empty path or an empty segment), `PATH_SET_CONFLICT` (a
  write through a scalar or a stored `null`, or a list index that is not allowed),
  `PATH_KEY_NOT_SEGMENT` (a key that is null, not a String, empty or holds a dot, found by `dot` or `undot`) and `PATH_CYCLE` (a
  cycle in the tree given to `dot`). Every `Arr` error carries only the member name, positions or
  depths and class names, never keys, path text or values.
- For Kotlin callers: `Arr.dataGet(root, null, null)` does not compile (the two forms are
  ambiguous); pass a typed path. A lambda passed as a fallback is returned as it is and is never
  called.
- `Arr.deepCopy` (a map or a list) returns a changeable copy of every map and list of a tree, and
  `Arr.deepUnmodifiable` (a map or a list) puts a read-only cover over the tree without copying it,
  so later source changes show through. Pass a copy to `deepUnmodifiable` to get both.
- `StrictJsonEncoder`, in package `org.aristonis.diwan.collection.json`, a strict `JsonEncoder` from
  `diwan-contracts`. It has a closed value model, reports each failure with its own exception class
  of `diwan-contracts` (one per `JSON_*` code, all extending `DiwanContractsJsonEncodingException`),
  writes a pretty layout with two-space indentation, limits nesting depth to 512,
  and is thread-safe.
- `EnumerableList` and `EnumerableMap` implement `Jsonable`, with `toJson()`, `toJson(JsonEncoder)`,
  `toPrettyJson()` and `toPrettyJson(JsonEncoder)`. `AbstractEnumerableList` subclasses get the same
  methods.
- The module exports the package `org.aristonis.diwan.collection.json`.
- `Enumerable.lazy()`, a default method that returns a `LazyEnumerable` over the same sequence.
- `LazyEnumerable<T>`, a lazy view that reads its source one element at a time. It has the factories
  `from(Iterable)`, `range`, `times` and `empty`; the steps `filter`, `reject`, `map`, `flatMap`, `tapEach`, `concat`, `take`, `takeLast`, `skip`,
  `takeWhile`, `takeUntil`, `skipWhile` and `skipUntil`; `keepOpen()`, which stops the automatic
  closing of the source for that chain; and `eager()`, which reads the sequence into an
  `EnumerableList`.
- The automatic closing of an `AutoCloseable` source when a lazy chain ends, through `LazyEnumerable`.
- Error code `SOURCE_CLOSE_FAILED` (kind `ENVIRONMENT`), thrown as
  `DiwanCollectionsSourceCloseFailedException` when a source the chain owns fails to close. The
  checked exception is the cause.
- `LazyEnumerable` steps `zip` (pairs two sequences and stops at the shorter side), `zipAll` (pads
  the shorter side with `null` up to the longer side), `chunk`, `sliding` (with a size and a step) and `chunkWhile`. The `chunkWhile` run
  is a live read-only view of the open run while the test is still reading it.
- `LazyEnumerable` terminals `findFirst(test)`, `firstOrFail`, `sole` (stops at the second match),
  `containsWhere`, `every`, `search` (returns the position as an `OptionalLong`), `sum`,
  `sumDouble`, `sumDecimal`, `avg`, `min`, `max`, `reduce`, `implode` and `join`. The early-stop
  terminals (`findFirst(test)`, `firstOrFail`, `sole`, `containsWhere`, `every`, `search`) read only
  up to the element that decides the answer; `sum`, `sumDouble`, `sumDecimal`, `avg`, `min`, `max`,
  `reduce`, `implode` and `join` read to the end. Each one closes an `AutoCloseable` source once. A
  coded error wins over a close failure, which is added to it as a suppressed exception.
- `Enumerable.groupBy(key, value)`, which groups the values that a function gives by a key. Keys keep
  their first-seen order, and the groups are read-only. A lazy view reads its source to the end first.
- `EnumerableList.combine(values)`, which pairs each item of the list (as a key) with the value at the
  same position, into a read-only map. A size mismatch throws `DiwanCollectionsSizeMismatchException`.
  A later duplicate key keeps its first position and takes the later value.
- `EnumerableList.crossJoin(lists)`, which returns every combination as a read-only row, with this list
  varying slowest. An empty input gives an empty result. A result larger than a list can hold throws
  `DiwanCollectionsProductTooLargeException`.
- Two error codes: `SIZE_MISMATCH` (context `keyCount` and `valueCount`) and `PRODUCT_TOO_LARGE`
  (context `sizes`), both of kind `USAGE`.
- `where(key, value)` on `EnumerableList` and `LazyEnumerable`: keeps the elements whose key equals
  the value; a `null` value keeps the elements whose key is `null`.
- `whereNull(key)` on `EnumerableList` and `LazyEnumerable`: keeps the elements whose key is `null`.
- `whereNotNull()` and `whereNotNull(key)` on `EnumerableList` and `LazyEnumerable`: drop the `null`
  elements, or the elements whose key is `null`.
- `whereIn(key, values)` on `EnumerableList` and `LazyEnumerable`: keeps the elements whose key is one
  of the values; the values are copied when called.
- `whereNotIn(key, values)` on `EnumerableList` and `LazyEnumerable`: keeps the elements whose key is
  not one of the values; the values are copied when called.
- `whereBetween(key, from, to)` on `EnumerableList` and `LazyEnumerable`: keeps the elements whose key
  lies between `from` and `to`, both included.
- `whereNotBetween(key, from, to)` on `EnumerableList` and `LazyEnumerable`: keeps the elements whose
  key does not lie between `from` and `to`, both included; an element whose key is `null` is kept.
- `whereInstanceOf(type)` and `whereInstanceOf(types...)` on `EnumerableList` and `LazyEnumerable`:
  keep the elements that are instances of the class, or of any of the given classes; the single-class
  form returns them typed as that class.
- `shuffled(Random)` and `shuffled()` on `EnumerableList`: return a new read-only list with the
  same items in random order. The receiver is unchanged. With a fixed seed the order is repeatable.
- `applyWhenEmpty(callback)` and `applyWhenEmpty(callback, otherwise)` on `EnumerableList`: apply
  `callback` when the list is empty, and, in the two-argument form, `otherwise` when it is not. The
  one-argument form returns the receiver itself when the list is not empty.
- `chunkBy(key)` on `EnumerableList` and `LazyEnumerable`: splits the items into runs of adjacent
  items with equal keys, compared with `equals`, so `null` keys are equal to each other. The key
  function is called once per item. The lazy form reads one item ahead before it gives a run.

### Changed
- `Enumerable` gained the default method `lazy()`. Existing implementations and callers need no
  change, since the method has a default body.
- Builds on `diwan-contracts` 0.4.0. The error codes are pinned in a shipped-codes file, which the
  contracts testing kit checks; the kit is a test dependency only.
- The package is split into the root package `org.aristonis.diwan.collection`, `exception`, `list`,
  `path`, `json`, and an `internal` package that the module does not export.

### BREAKING
- A `range` with too many values throws `DiwanCollectionsRangeTooLargeException` instead of
  `IllegalArgumentException`.
- Every error message starts with the code and a colon, for example
  `diwan.collections.ITEM_NOT_FOUND: No item was found.`
- `ItemNotFoundException` and `MultipleItemsFoundException` (now
  `DiwanCollectionsItemNotFoundException` and `DiwanCollectionsMultipleItemsFoundException`) extend
  `DiwanCollectionsException` (a `DiwanException`) instead of `RuntimeException` directly. They are
  still `RuntimeException`s.
- New runtime dependency `diwan-contracts` 0.4.0, and the module now requires it.
- `Enumerable.groupBy` and `EnumerableList.groupBy` return `EnumerableMap<K, EnumerableList<T>>`
  instead of `Map<K, List<T>>`. Java code that assigns the result to a `Map<K, List<T>>` no longer
  compiles: use `EnumerableMap<K, EnumerableList<T>>` or `Map<K, ? extends List<T>>`. Kotlin code
  that assigns it to a `Map<K, List<T>>` still compiles. Code compiled against 0.1.0 must be
  recompiled.
- A subclass of `AbstractEnumerableList` that already declares a `toJson` or `toPrettyJson` method
  with another return type no longer compiles.
- `AbstractEnumerableList` moved from `org.aristonis.diwan.collection` to
  `org.aristonis.diwan.collection.list`. Diwan Database 0.7.0 is compiled against the old place and
  fails with `NoClassDefFoundError`; stay on 0.1.0 with that version.
- `ItemNotFoundException` moved from `org.aristonis.diwan.collection` to
  `org.aristonis.diwan.collection.exception` and is renamed `DiwanCollectionsItemNotFoundException`.
- `MultipleItemsFoundException` moved from `org.aristonis.diwan.collection` to
  `org.aristonis.diwan.collection.exception` and is renamed
  `DiwanCollectionsMultipleItemsFoundException`.
- Kotlin: on a list that is an `EnumerableList`, `map`, `filter`,
  `flatMap` and `zip` calls now reach the library member and return an `EnumerableList`
  (read-only), and `reverse()` returns a new list instead of throwing
  `UnsupportedOperationException` (for two or more items).
- Kotlin: on a list that is an `EnumerableList`, `partition { }` returns a
  `Partition` instead of a `Pair`. A `Partition` still destructures; a declared `Pair` no longer
  compiles.
- Kotlin: on a list that is an `EnumerableList`, `sortedBy { }` returns an
  `EnumerableList` and throws `NULL_SORT_KEY` for a null key, where Kotlin sorts null keys first.
- Kotlin: the lambdas of the library members are not inline. Inside
  `list.map { }` and the other members above, a `return` from the enclosing function or a call to a
  suspend function no longer compiles. `list.toList().map { }` uses the Kotlin function.
- Kotlin: on a list that is an `EnumerableList`, `shuffled()` now
  reaches the library member and returns an `EnumerableList`.
- Kotlin: on a list that is an `EnumerableList`, `take(n)`,
  `takeLast(n)` and `takeWhile { }` now reach the library member and return an `EnumerableList`. A
  negative count throws `DiwanCollectionsCountTooSmallException` instead of
  `IllegalArgumentException`.

Upgrade note (the same steps are in the docs page `collections/project/upgrade.md`). Replace the old
import with the new one, and the class name where code names the exception; Java and Kotlin share
the import:
- `import org.aristonis.diwan.collection.AbstractEnumerableList;` becomes
  `import org.aristonis.diwan.collection.list.AbstractEnumerableList;`
- `import org.aristonis.diwan.collection.ItemNotFoundException;` becomes
  `import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;`
- `import org.aristonis.diwan.collection.MultipleItemsFoundException;` becomes
  `import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;`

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

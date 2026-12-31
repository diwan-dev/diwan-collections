# Diwan Collections rules

Diwan Collections (`org.aristonis:diwan-collections`) gives Java read-only sequences and lists that
turn into plain JDK collections: `Enumerable<T>`, `EnumerableList<T>`, `EnumerableMap<K, V>`, the
lazy view `LazyEnumerable<T>` and the base class `AbstractEnumerableList<T>`, with the sort direction `SortDirection`, the split result
`Partition<T>`, the abstract error base `DiwanCollectionsException` with its code enum
`DiwanCollectionsErrorCode`, one exception class per error code such as `DiwanCollectionsItemNotFoundException`,
the dot-path helper `Arr`, and a built-in JSON writer,
`StrictJsonEncoder`. It runs on Java 17 or later and on Android 9 (API 28) or
later, works from Kotlin, and has no runtime dependencies except `org.aristonis:diwan-contracts`
(the shared `DiwanException` base type, the JSON contract and error code interfaces). The public
types live in these packages:

| Package | Public types |
|---|---|
| `org.aristonis.diwan.collection` | `Enumerable`, `EnumerableList`, `EnumerableMap`, `LazyEnumerable`, `SortDirection`, `DiwanCollectionsException`, `DiwanCollectionsErrorCode` |
| `org.aristonis.diwan.collection.exception` | one exception class per error code, such as `DiwanCollectionsItemNotFoundException` and `DiwanCollectionsRangeTooLargeException` |
| `org.aristonis.diwan.collection.list` | `AbstractEnumerableList`, `Partition` |
| `org.aristonis.diwan.collection.path` | `Arr` |
| `org.aristonis.diwan.collection.json` | `StrictJsonEncoder` |

Import each type from its package in this table. Never import from `org.aristonis.diwan.collection.internal`,
and never use `ListBridge` (in the `list` package): both are library internals.

## Entry points

Start from `EnumerableList`. It is a `java.util.List` and an `Enumerable` at once, and it is
read-only.

```java
EnumerableList<String> copy = EnumerableList.of(someList);       // read-only copy of any List
EnumerableList<String> view = EnumerableList.adopt(builtList);   // read-only view, no copy: hand the list over, never change it again
EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");
EnumerableList<Integer> tens = EnumerableList.times(3, i -> i * 10);   // i counts from 1
EnumerableList<Integer> down = EnumerableList.range(3, 1);             // [3, 2, 1]
String grace = names.sole(n -> n.startsWith("G"));
EnumerableList<String> byLengthDesc = names.sortedBy(String::length, SortDirection.DESC);
EnumerableList<String> distinct = names.unique();                      // first of each value
Partition<String> split = names.partition(n -> n.startsWith("A"));     // split.passed(), split.failed()
String text = names.implode(", ");                                     // "Ada, Grace, Alan"
EnumerableList<String> shout = names.filter(n -> n.length() > 3).map(String::toUpperCase);  // [GRACE, ALAN]
EnumerableList<String> shown = names.applyWhen(true, l -> l.concat(List.of("Linus")));
EnumerableList<String> tagged = names.zip(List.of(1, 2, 3), (n, i) -> i + ":" + n);  // 1:Ada ...
EnumerableList<String> padded = names.pad(5, "-");                     // Ada, Grace, Alan, -, -
EnumerableMap<String, Integer> ages = names.combine(List.of(36, 85, 40));   // Ada=36, Grace=85, Alan=40
EnumerableList<EnumerableList<String>> rows = names.crossJoin(List.of(colors));   // colors: another EnumerableList<String>
```

Nested data is read with `Arr` by dot path, and every `Arr` write returns a new read-only result:

```java
Object host = Arr.get(config, "db.host", "localhost");            // fallback only for a missing path
Optional<Integer> port = Arr.getAs(config, "db.port", Integer.class);  // empty for missing or null
boolean hasHost = Arr.has(config, "db.host");                     // a stored null counts as present
boolean hasAll = Arr.has(config, List.of("db.host", "db.port"));  // stops at the first missing path
Map<String, ?> moved = Arr.set(config, "db.port", 5432);          // only the path is copied
Map<String, ?> trimmed = Arr.forget(config, "db.port");           // a missing path changes nothing
Map<String, ?> flat = Arr.dot(config);                            // keys such as "db.host"
Map<String, ?> nested = Arr.undot(flat);                          // splits every dot
Object hosts = Arr.dataGet(servers, "*.host", null);              // * reads every element
Map<String, Object> draft = Arr.deepCopy(config);                 // changeable copy of the whole tree
Map<String, Object> snapshot = Arr.deepUnmodifiable(Arr.deepCopy(config));  // read-only snapshot
EnumerableList<String> wrapped = EnumerableList.wrap(value);      // one element; null gives empty
```

Keyed data is an `EnumerableMap<K, V>`, read-only like the list. Start from `EnumerableMap.of`,
`adopt` or `empty`, and use the keyed operations on the map or the list. On an
`EnumerableMap`, a function that takes a key and its value gets the key first:

```java
EnumerableMap<String, Integer> lengths = EnumerableMap.of(sourceMap);   // read-only copy of any Map
EnumerableMap<String, Integer> view = EnumerableMap.adopt(builtMap);    // read-only view, no copy
EnumerableMap<String, Integer> none = EnumerableMap.empty();
EnumerableMap<String, Integer> sorted = lengths.sortKeys();             // ordered by key
EnumerableMap<String, Integer> some = lengths.only(List.of("Ada"));     // entries for these keys
EnumerableMap<String, Integer> rest = lengths.except(List.of("Ada"));   // all but these keys
EnumerableMap<String, Integer> big = lengths.filter((name, n) -> n > 3); // accepted entries
EnumerableMap<Integer, String> swapped = lengths.flip();                // value becomes the key
EnumerableMap<String, Integer> merged = lengths.mergeWith(updates);     // updates win on shared keys
EnumerableMap<String, Integer> filled = lengths.union(defaults);        // lengths wins on shared keys
EnumerableList<Integer> values = lengths.values();                      // snapshot list of values
EnumerableMap<Integer, EnumerableList<String>> byLength = names.groupBy(String::length);
EnumerableMap<Character, String> byInitial = names.keyBy(n -> n.charAt(0));
EnumerableMap<Integer, Long> counts = names.countBy(String::length);
EnumerableMap<String, Integer> pairs = names.mapWithKeys(n -> Collections.singletonMap(n, 1));
Map<Integer, String> plain = names.toMap(String::length);               // a Map copy, not an EnumerableMap
```

`EnumerableList` only (a lazy view calls `eager()` first): `combine(List values)` returns an
`EnumerableMap` of this list as keys to values by position, and a size mismatch throws
`DiwanCollectionsSizeMismatchException` (`SIZE_MISMATCH`); `crossJoin(List<List> lists)` returns the
rows (built in memory, so the product of the sizes can need gigabytes), this list slowest, empty when any input is empty, and throws
`DiwanCollectionsProductTooLargeException` (`PRODUCT_TOO_LARGE`) above `Integer.MAX_VALUE - 8` rows.

`Enumerable<T>` is the smaller contract: implement `iterator()` and you get `stream`, `toList`,
`toSet`, `toMap`, `groupBy(key)` and `groupBy(key, value)` (an `EnumerableMap` of read-only `EnumerableList` values), `count`, `isEmpty` and `findFirst`. For your own list, extend
`AbstractEnumerableList<T>` and supply `get(int)` and `size()`.

## Rules

Always:

- Treat every `EnumerableList` as read-only. `add`, `remove`, `set`, `sort`, `clear` and the other
  change methods throw `UnsupportedOperationException`. Copy to a new list to change data.
- Use `adopt` only for a list you just built and will not touch again; use `of` when you keep the
  list.
- Expect `toList`, `toSet` and `toMap` to return unmodifiable copies, not live views. `groupBy`
  returns an `EnumerableMap` of `EnumerableList` values, not an unmodifiable JDK copy.
- Use `findFirst`, `findLast` and `lastWhere` when "no match" is a normal result (they return an
  `Optional`). Use `firstOrFail` or `sole` when "no match" is an error.
- Catch the exception class of each error you handle, such as `DiwanCollectionsRangeTooLargeException` or
  `DiwanCollectionsItemNotFoundException`, or catch `DiwanCollectionsException`, the abstract base of every error the
  library throws on purpose. Catch `DiwanException` (from diwan-contracts) for the errors of every
  Diwan package. All are unchecked. `DiwanCollectionsMultipleItemsFoundException` (`sole` found more than one)
  has `getCount()`, which gives how many.
- Read `errorCode()` (a `DiwanCollectionsErrorCode`, full name such as `diwan.collections.RANGE_TOO_LARGE`)
  and `context()` only for logs. The Error codes page of the Diwan Collections docs names the class
  and the context keys for each code. Every `Arr` error carries only the member name, positions or
  depths and class names.
- Pass a non-null predicate or function. A null one throws `NullPointerException`; so does a null
  argument to `sortedBy`, `sortUsing`, `diff`, `intersection`, `partition`, `pluck`, `implode`,
  `join`, `filter`, `reject`, `map`, `flatMap`, `each`, `eachWhile`, `tap`, `pipe`, `applyWhen`,
  `applyUnless`, `applyWhenEmpty`, `shuffled(Random)`, `concat`, `zip`, `zipAll`, `chunkBy`, and the `where` filters (`where`, `whereNull`, `whereNotNull(key)`,
  `whereIn`, `whereNotIn`, `whereBetween`, `whereNotBetween`, `whereInstanceOf`).
- Expect `sortedBy`, `sortUsing`, `unique`, `duplicates`, `diff`, `intersection` and `pluck` to return
  new read-only lists, and `Partition` to hold two read-only lists (`passed()`, `failed()`).
  `filter`, `reject`, `map`, `flatMap`, `concat`, `reverse`, `shuffled`, `zip`, `zipAll`, `pad` and the `where` filters
  also return new read-only lists (`whereInstanceOf(Class<R>)` returns a plain list of `R`); `each`,
  `eachWhile` and `tap` return the receiver itself.
- `applyWhen`, `applyUnless` and `applyWhenEmpty` callbacks must not return null: it throws
  `DiwanCollectionsException` with `NULL_CALLBACK_RESULT` (use `tap` for side effects). The
  names let Kotlin call them. `flatMap` throws `DiwanCollectionsException` with `NULL_FLAT_MAP_RESULT` and
  the context key `index` when the function returns null. `zip` stops at the shorter side; `zipAll` runs to the longer side, with null for the missing side. `pad`
  adds at the end for a positive size and at the start for a negative size; a size no list can
  hold throws `PAD_SIZE_TOO_LARGE`, and a `range` of more than `Integer.MAX_VALUE` values throws
  `RANGE_TOO_LARGE`.
- Slice and group with `take`, `takeLast`, `skip`, `slice(offset)`, `slice(offset, length)`, `nth(step)`,
  `nth(step, offset)`, `forPage(page, perPage)`, `takeUntil`, `takeWhile`, `skipUntil`,
  `skipWhile`, `chunk(size)`, `chunkWhile(test)`, `chunkBy(key)`, `split(groups)`, `splitIn(groups)`,
  `sliding(size)` and `sliding(size, step)`. A count below 0 in `take`, `takeLast` or `skip` throws
  `COUNT_TOO_SMALL`. A negative `slice` or `nth` offset counts from the end and does not throw. `forPage` pages start at 1.
  `split` and `splitIn` give at most `groups` lists and never an empty one. Each returns a new
  read-only list; the nested ones return a plain outer list of read-only inner lists, built by
  `newList` on an `AbstractEnumerableList` subclass. A size or page size below 1 throws
  `SIZE_TOO_SMALL`, a group count below 1 `GROUP_COUNT_TOO_SMALL`, a step below 1
  `STEP_TOO_SMALL`. `sliding` copies each window (memory is about windows times size), and the
  position members read the list from the start.
- Expect `sortedBy` and `sortKeys(direction)` to be stable, and to throw `DiwanCollectionsException` with
  `NULL_SORT_KEY` and the context key `index` when the key of an element is null. For descending, multi-key and null-aware orders use `sortUsing` with a
  `Comparator`; on a map, `sortKeys(Comparator)` keeps every key and leaves null keys to the comparator.
- Expect `unique`, `duplicates`, `diff` and `intersection` to compare with `equals` and `hashCode`.
- Expect `Arr.get` and `Arr.has` to tell a missing path from a stored `null`: only a missing path
  gets the fallback, and a stored `null` is returned as `null`. A key that holds a dot cannot be
  reached with `get` or `has`; use the segment list of `dataGet`.
- Expect `Arr.set`, `forget`, `dataFill`, `dataForget`, `dot` and `undot` to leave the input
  unchanged; untouched branches are the same objects as in the input, so do not change the input
  afterwards.
- Expect a string path to split on every dot. A key that holds a dot is reached only with a
  segment list in `Arr.dataGet`, `Arr.dataSet`, `Arr.dataFill` or `Arr.dataForget`, such as
  `List.of("a.b")`.
- Expect an empty path or an empty segment (`a..b`, `.a`, `a.`) to throw `PATH_MALFORMED`.
- Expect a write through a scalar or a stored `null` (also `0`, `""` and `false`) to throw
  `PATH_SET_CONFLICT` and change nothing. A write at the last segment still replaces the value.
- Expect a caller map to stay a map and a caller list to stay a list. On a list, an index equal to
  the size appends; a larger index or a non-index segment throws `PATH_SET_CONFLICT`. `forget` on a
  list removes the element and shifts the rest.
- Expect `Arr.dataSet` with a null root to start a map, and a scalar root to throw
  `PATH_SET_CONFLICT`.
- Expect `Arr.undot`, `Arr.set` and `Arr.dataSet` to create a list only for a node Arr creates
  itself, with keys `0` to `n-1` in order; any other new node is a map.
- Expect `Arr.dot` to throw `PATH_KEY_NOT_SEGMENT` for a key that is null, not a String, empty or holds a dot, and
  `PATH_CYCLE` for a cycle. It handles deep nesting.
- Expect `*` in `Arr.dataGet` and `Arr.dataSet` to read or write every element of a map or list;
  there is no way to name a literal key `*`.
- Expect `Arr.dataFill` to write only where the last segment is missing. A stored `null`, `0`, `""`
  and `false` count as present and are kept; a scalar or a stored `null` in the way throws
  `PATH_SET_CONFLICT`.
- Expect `Arr.dataForget` to remove the value at the last segment, and a later list element to
  shift down by one. A `*` in the middle removes from every entry; a `*` at the end removes nothing.
- Do not change the source after `Arr.deepUnmodifiable`: the cover copies nothing, so a later change
  shows through. Pass it an `Arr.deepCopy` when the source may change.
- Expect a fill or a removal that changes nothing to return the root itself for a node the library
  copied, and a read-only copy for a plain JDK map or list.
- On a subtype of `EnumerableList`: the result is a plain `EnumerableList` and keeps none of the
  subtype's extra members.
- In Kotlin, never call `sortBy { }` on a list: it is Kotlin's in-place function and throws on a
  read-only list. Use `sortedBy { }`. Use `reverse()`, not `reversed()`: with Java 21 or later,
  `reversed()` gives a plain Kotlin list.
- In Kotlin, `sortedBy` and `partition` answer from the library, and a `Partition` destructures:
  `val (passed, failed) = names.partition { ... }`. `intersect` and `distinct` stay the stdlib
  extensions; use `intersection` and `unique` for the library.
- In Kotlin, `filter`, `map`, `flatMap`, `zip` and `reverse` on a list answer from the library and
  return an `EnumerableList`; `reverse()` returns a new list, not `Unit`.
- In Kotlin, `take(2)`, `takeLast(2)` and `takeWhile { }` answer from the library and return an
  `EnumerableList`.
- In Kotlin, use the library names `firstOrFail`, `sole`, `findFirst` and `lastWhere`. Kotlin's
  `first()`, `last()` and `single()` are stdlib extensions: on an empty list they throw
  `NoSuchElementException`, not the library exceptions.
- To shape the results of your own `AbstractEnumerableList` subclass, override the two protected
  hooks. `newList(List<T> elements)` builds the result of `sortedBy`, `sortUsing`, `unique`,
  `duplicates()`, `diff`, `intersection`, `filter`, `reject`, `concat`, `reverse`, `partition`
  (twice) and each group of the one-function `groupBy(key)` when the hook source is this list (`groupBy(key, value)` never calls it: its groups hold the mapped values); return a read-only list with exactly those elements in order, never `this`. The
  default keeps the argument as the storage of the result, so do not keep another reference that
  changes it, and pass `super.newList` only a list nothing else changes. A null return throws
  `NULL_CALLBACK_RESULT` with `argument` set to `newList`.
  `sameness(Object element)` returns the key that `unique()`, `duplicates()`, `diff` and
  `intersection` compare with `equals` and `hashCode`; it must be pure, accept null and any type,
  and a null result means the element itself. `map`, `pluck`, `flatMap`, `zip`, `zipAll`, `pad`, `unique(key)`
  and `duplicates(function)` never call them. Both hooks exist only on the abstract class, not on
  the `EnumerableList` interface.
- For a large, slow or cursor source, call `lazy()` first, then add steps (`filter`, `map`, `take`
  and the rest of the steps, including `zip`, `zipAll`, `chunk`, `sliding`, `chunkWhile` and `chunkBy`)
  and end with
  `eager()`, `toList()`, `findFirst(test)`, `firstOrFail`, `sole`, `search` or a one-pass fold
  (`sum`, `avg`, `min`, `max`, `reduce`, `implode`, `join`). `filter`, `map` and
  `take` on a plain `Enumerable` are eager. `LazyEnumerable.times` is 1-based.
- Expect a lazy pass to close an `AutoCloseable` source when it ends, stops early or fails;
  every terminal (`findFirst`, `sole`, `sum` and the rest) closes it once, `take(0)` never opens
  it; a coded error wins over a close failure. `zip` stops at the shorter side and `zipAll` pads it with `null`; never zip
  two passes of one closeable source. A `break` out of a loop needs
  try-with-resources; `stream()` closes with the stream; `keepOpen()` leaves closing to you.
  `takeLast` reads everything first. A `Throwable` ends the pass (no
  catch-and-continue). A close that throws a checked exception gives `SOURCE_CLOSE_FAILED`. A view
  is not thread safe. In Kotlin, never rely on `first`, `any` or `find` to close a cursor.
  Details: `references/lazy.md` of the usage skill.
- Declare `RandomAccess` on an `AbstractEnumerableList` subclass only when `get` runs in constant
  time.
- Expect `sum` to be exact; an overflow throws `SUM_OVERFLOW`. Use `sumDouble` only for IEEE
  floating-point sums, and send money to `sumDecimal`.
- Expect `avg` and `median` to return `OptionalDouble`.
- Expect `min` and `max` to return the key of the element and to skip nulls.
- Expect `mode` to skip nulls and to return all tied values.
- Pass a scale to `percentage`; a negative scale throws `SCALE_TOO_SMALL`. `percentageDecimal`
  returns the exact `BigDecimal` form, is not capped, and throws `SCALE_TOO_SMALL` too.
- Pass an initial value to `reduce`.
- Expect `every` to be true for an empty list.
- Import each type from its package in the table at the top; never from `internal`.

Never:

- Cast an `EnumerableList` to a writable list, or wrap it to write through. It will not accept
  writes.
- Override a change method in an `AbstractEnumerableList` subclass. They are `final`.
- Rely on a `null` element being returned as an `Optional` value: `Optional` results are empty for a
  null element, while `firstOrFail` and `sole` return it as `null`.
- Call `Map.merge` (or `put`, `putAll`, `putIfAbsent`) on an `EnumerableMap` to combine maps. It is
  read-only and throws; use `mergeWith` (the other map wins) or `union` (this map wins).
- Never pair two lists into a map with `zip` or `Collectors.toMap`; use `combine` (`zip` drops the extra items without an error, `toMap` throws on a duplicate key).
- Put secrets or personal data in an issue or a report.

## Docs

- Guides: https://github.com/diwan-dev/diwan-docs, pages under `docs/en/collections/`.
- Source and issues: https://github.com/diwan-dev/diwan-collections (public).
- Security problems: privately, as `SECURITY.md` in the repository says. Never a public issue.
- Skills: the `skills/` folder next to this file.

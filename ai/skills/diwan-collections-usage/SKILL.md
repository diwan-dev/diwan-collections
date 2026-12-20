---
name: diwan-collections-usage
description: Use Diwan Collections in a Java, Kotlin or Android project. Use when adding the diwan-collections dependency, making a read-only EnumerableList (of, adopt, make) or EnumerableMap (keyed form, groupBy, keyBy, countBy, flip, sortKeys, sortKeys(Comparator), mergeWith, union), pairing two lists into a map (combine), building every combination of lists (crossJoin), finding one or many items, filtering by key or type (where, whereNull, whereIn, whereBetween, whereInstanceOf), handling DiwanCollectionsException (DiwanCollectionsItemNotFoundException, DiwanCollectionsMultipleItemsFoundException) and its error codes, slicing, paging, chunking and windowing a list, chunkBy (runs of equal keys), shuffled (random order), applyWhenEmpty (empty-list branch), summing, averaging and counting shares (sum, avg, median, min, max, mode, percentage, reduce, every), reading and writing nested maps and lists by dot path (Arr get, getAs, has, set, forget, dot, undot, dataGet, dataSet, dataFill, dataForget, EnumerableList.wrap), shaping results with the newList and sameness hooks, writing a list or map as JSON (toJson, toPrettyJson, StrictJsonEncoder), writing a custom Enumerable, reading large or cursor sources lazily (lazy, LazyEnumerable, eager, keepOpen, SOURCE_CLOSE_FAILED), or calling the library from Kotlin.
---

# Diwan Collections usage

## Steps

1. Add the dependency `org.aristonis:diwan-collections`. Its only runtime dependency is `org.aristonis:diwan-contracts`, which Gradle and Maven bring in. If it is
   not on Maven Central yet, run `./gradlew publishToMavenLocal` in the library repository, add
   `mavenLocal()` to your repositories and use `0.1.0-SNAPSHOT`.
2. Import each type from the package it lives in:

| Package | Public types |
|---|---|
| `org.aristonis.diwan.collection` | `Enumerable`, `EnumerableList`, `EnumerableMap`, `SortDirection`, `DiwanCollectionsException`, `DiwanCollectionsErrorCode` |
| `org.aristonis.diwan.collection.exception` | one exception class per error code, such as `DiwanCollectionsItemNotFoundException` and `DiwanCollectionsRangeTooLargeException` |
| `org.aristonis.diwan.collection.list` | `AbstractEnumerableList`, `Partition` |
| `org.aristonis.diwan.collection.path` | `Arr` |
| `org.aristonis.diwan.collection.json` | `StrictJsonEncoder` |

   Never import from `org.aristonis.diwan.collection.internal`, and never use `ListBridge` (in the
   `list` package): both are library internals.
3. Make a list: `EnumerableList.of(list)` (read-only copy), `EnumerableList.adopt(list)` (a
   read-only view of a list you hand over, with no copy; do not change the list afterwards, and
   use `of` when you keep the list), `make(a, b, c)`, `empty()`, `times(count, i -> ...)` (the
   index starts at 1) or `range(from, to)` (counts down when `from > to`). To hand over an array,
   use `adopt(Arrays.asList(array))` and do not change the array afterwards. Both forms compile
   from Kotlin: `adopt(arrayListOf(1, 2, 3))` and `adopt(java.util.Arrays.asList("Ada", "Grace"))`.
4. Read it as a `List`, or use the added methods:
   - Optional results: `findFirst(predicate)`, `findLast()`, `lastWhere(predicate)`.
   - Throwing results: `firstOrFail()`, `firstOrFail(predicate)`, `sole()`, `sole(predicate)`.
   - Checks: `containsWhere`, `doesntContainWhere`, `isNotEmpty`, `search` (index or `-1`).
   - Conversions: `toList`, `toSet`, `toMap` (JDK conversions), `stream`, `count`.
   - Keyed forms, each returning an `EnumerableMap` (see the next step): `flip()`, `keyBy(key)`,
     `countBy()`, `countBy(key)`, `mapWithKeys(mapper)`, `groupBy(key)` and `groupBy(key, value)`
     (each a map of `EnumerableList`; the two-function form maps each element to a value first,
     keys in first-seen order).
   - Sort: `sortBy(key)`, `sortBy(key, SortDirection.DESC)` and `sortUsing(comparator)`.
   - Sets: `unique()`, `unique(key)`, `duplicates()`, `duplicates(value)`, `diff(others)`,
     `intersection(others)`.
   - Split and shape: `partition(test)` (a `Partition` with `passed()` and `failed()`),
     `pluck(property)`.
   - Text: `implode(glue)`, `implode(text, glue)`, `join(glue, finalGlue)`.
   - Filter and map: `filter(test)`, `reject(test)`, `map(function)`, `flatMap(function)`.
   - Where filters: `where(key, value)`, `whereNull(key)`, `whereNotNull()`, `whereNotNull(key)`,
     `whereIn(key, values)`, `whereNotIn(key, values)`, `whereBetween(key, from, to)`,
     `whereNotBetween(key, from, to)`, `whereInstanceOf(Class<R>)` (a plain list of `R`) and
     `whereInstanceOf(Class<?>...)`.
   - Loop and chain: `each(action)`, `eachWhile(test)`, `tap(action)`, `pipe(function)`,
     `applyWhen(condition, callback)`, `applyUnless(condition, callback)` (each also takes an
     `otherwise` callback), `applyWhenEmpty(callback)` and `applyWhenEmpty(callback, otherwise)` (the callback runs only on an empty list; a non-empty list comes back as it is).
   - Combine: `concat(items)`, `zip(other, combiner)`, `combine(values)` (this list's items as keys,
     the values by position, an `EnumerableMap`; a size mismatch throws `SIZE_MISMATCH`) and
     `crossJoin(lists)` (every combination, one item from each list per row; this list varies
     slowest; the rows are built in memory, so a large product needs gigabytes; too many rows
     throw `PRODUCT_TOO_LARGE`).
   - Reverse, shuffle and pad: `reverse()`, `shuffled()` and `shuffled(Random)` (a new list in random order; the receiver is unchanged; the same seed gives the same order), `pad(size, value)`.
   - Slice by position: `take(count)` (a negative count takes from the end), `skip(count)` (a
     negative count keeps the last elements), `slice(offset)` and `slice(offset, length)` (a
     negative offset counts from the end; a negative length stops that many before the end).
   - Every step and pages: `nth(step)`, `nth(step, offset)` (positions offset, offset + step, ...)
     and `forPage(page, perPage)` (pages start at 1; a page of 0 or less is the first page).
   - Slice by condition: `takeUntil(test)`, `takeWhile(test)`, `skipUntil(test)`,
     `skipWhile(test)`. The test runs once per element and stops after the first decisive element.
   - Nested lists, each an `EnumerableList<EnumerableList<T>>` of read-only lists: `chunk(size)`
     (the last list may be smaller), `chunkWhile((next, chunkSoFar) -> keep)` (a run closes when
     the test returns false), `split(groups)` (at most `groups` lists, the larger ones first),
     `splitIn(groups)` (lists of `ceil(count / groups)` elements, filled from the front, so
     fewer than `groups` lists can come back), `sliding(size)` and `sliding(size, step)`
     (overlapping windows, full windows only); `chunkBy(key)` (runs of adjacent elements with equal keys, compared with `equals`, so null keys are equal; the key is called once per element).
   - Aggregates (twelve names, each in the Aggregates section below): `sum(toLong)`,
     `sumDouble(toDouble)`, `sumDecimal(toBigDecimal, scale)` and
     `sumDecimal(toBigDecimal, scale, mode)`, `avg(toDouble)`, `median(toDouble)`, `min(key)`,
     `max(key)`, `mode()` and `mode(value)`, `percentage(test, scale)`,
     `percentageDecimal(test, scale)` and `percentageDecimal(test, scale, mode)`,
     `reduce(initial, step)`, `every(test)`.
5. Make and use a keyed map, `EnumerableMap<K, V>` (a read-only `Map`):
   - `EnumerableMap.of(map)` (read-only copy, keeps null keys and values and the order of the
     source), `EnumerableMap.adopt(map)` (a read-only view of a map you hand over, with no copy; do
     not change the map afterwards, and use `of` when you keep it) and `EnumerableMap.empty()`.
   - `values()` returns an `EnumerableList` snapshot, new on each call.
   - Operations, each returning a new `EnumerableMap`: `flip()`, `sortKeys()`, `sortKeys(direction)`
     and `sortKeys(Comparator)` (every key is kept, ties keep this map's order, the comparator decides
     where a null key goes and must be consistent; a null comparator throws `NullPointerException`),
     `mergeWith(other)` (the other map wins on a shared key, its null too), `union(other)` (this map
     wins; a stored `null`, `0`, `""` or `false` stays), `only(keys)` and `except(keys)` (each takes
     an `Iterable` of keys), `mapWithKeys((value, key) -> map)`, `keyBy((value, key) -> newKey)`,
     `countBy((value, key) -> group)` and `groupBy((value, key) -> group)` (a map of
     `EnumerableList`). `mergeWith` and `union` read the other map once, at call time.
   - The same keyed forms on a list: `flip()` (element to index), `keyBy(key)`, `countBy()`,
     `countBy(key)`, `mapWithKeys(mapper)` and `groupBy(key)`.

   ```java
   Map<String, Integer> source = new LinkedHashMap<>();   // an ordered source keeps its order
   source.put("a", 1);
   source.put("b", 2);
   source.put("c", 3);
   EnumerableMap<String, Integer> scores = EnumerableMap.of(source);
   scores.sortKeys();                                  // {a=1, b=2, c=3}
   scores.sortKeys(SortDirection.DESC);                // {c=3, b=2, a=1}
   scores.only(List.of("a"));                          // {a=1}
   scores.except(Set.of("b"));                         // {a=1, c=3}
   scores.sortKeys(Comparator.nullsFirst(Comparator.reverseOrder()));  // {c=3, b=2, a=1}, a null key first
   scores.mergeWith(Map.of("b", 20, "d", 4));          // {a=1, b=20, c=3, d=4}, the other map wins
   scores.union(Map.of("a", 10, "d", 4));              // {a=1, b=2, c=3, d=4}, this map wins
   scores.groupBy((v, k) -> v % 2);                    // {1=[1, 3], 0=[2]}
   scores.keyBy((v, k) -> k + v);                      // {a1=1, b2=2, c3=3}
   ```

   Kotlin (two-parameter lambdas work and every call resolves to the library):

   ```kotlin
   val m = EnumerableMap.of(linkedMapOf("b" to 2, "a" to 1, "c" to 3))
   val flipped = m.flip() // {2=b, 1=a, 3=c}
   val sorted = m.sortKeys() // {a=1, b=2, c=3}
   val sortedDesc = m.sortKeys(SortDirection.DESC) // {c=3, b=2, a=1}
   val picked = m.only(listOf("a")) // {a=1}
   val rest = m.except(setOf("b")) // {a=1, c=3}

   val n = EnumerableMap.of(linkedMapOf("a" to 1, "b" to 2, "c" to 3))
   val rekeyed = n.keyBy { v, k -> k + v } // {a1=1, b2=2, c3=3}
   val grouped = n.groupBy { v, k -> v % 2 } // {1=[1, 3], 0=[2]}
   val counted = n.countBy { v, k -> v % 2 } // {1=2, 0=1}
   val values = n.values // [1, 2, 3], an EnumerableList snapshot
   for ((k, v) in n) println("$k=$v") // destructuring over the map works
   ```

6. Handle errors: catch the exception class you handle, such as `DiwanCollectionsRangeTooLargeException`, or
   `DiwanCollectionsException` (abstract, the base of every library error), or `DiwanException`
   for every Diwan package. Read `errorCode()` and `context()` only for logs.
7. Need your own type? Implement `Enumerable<T>` (give it `iterator()`), or extend
   `AbstractEnumerableList<T>` and supply `get(int)` and `size()`. To change what its operations
   return or how they compare elements, override `newList` and `sameness` (see the hook example).

## Path helpers

`Arr` reads and writes nested maps and lists by dot path. A path like `app.port` walks one segment
at a time: a `Map` is read by the exact `String` key, a `List` by a canonical index (digits only,
no sign, no leading zero, below the size). Nothing else is a node, so a path that reaches an
object, an array or a `Set` is missing. A path is always split on every dot. An empty path or an
empty segment (`a..b`, `.a`, `a.`) throws `PATH_MALFORMED`.

- Read: `Arr.get(root, path, fallback)`, `Arr.getAs(root, path, Type.class)` (an `Optional`),
  `Arr.has(root, path)` and `Arr.has(root, paths)` (true only when every path is present).
  A key that holds a dot cannot be reached with `get` or `has`; use the segment-list form of
  `Arr.dataGet`, `Arr.dataSet`, `Arr.dataFill` or `Arr.dataForget`.
- Write: `Arr.set(root, path, value)` and `Arr.forget(root, path)` return a new read-only map or
  list of the same kind as the root; the input is not changed. Only the nodes on the path are
  copied, so do not change the input afterwards. A caller map stays a map and a caller list stays a
  list. `set` creates missing nodes. A write through a scalar or a stored `null` on the path (also
  `0`, `""` or `false`) throws `PATH_SET_CONFLICT` and changes nothing; a write at the last segment
  still replaces any value. On a list, an index equal to the size appends, and a larger index or a
  non-index segment throws `PATH_SET_CONFLICT`. `forget` on a list removes the element and shifts
  the rest; `forget` on a missing path changes nothing. A node that Arr creates is a list only when
  its keys are `0` to `n-1` in order, otherwise a map.
- Flatten and expand: `Arr.dot(root)` gives one level of dot keys, `Arr.undot(map)` the reverse.
  `dot` throws `PATH_KEY_NOT_SEGMENT` for a key that is null, not a String, empty or holds a dot, and `PATH_CYCLE` for
  a cycle in the tree; it handles deep nesting.
- Wildcard and segment forms: `Arr.dataGet(root, path, fallback)` and
  `Arr.dataSet(root, path, value)` take any node as the root, accept `*` as a segment (every
  element of a map or list) and never try the whole path as one key. `dataGet` with `*` returns a
  new read-only `EnumerableList` with `null` where the rest of the path is missing. Both also take
  a `List<String>` of segments, so a segment may hold a dot; an empty list throws `EMPTY_PATH`.
  A literal key named `*` cannot be named. `dataSet` with a null root starts a new map; a scalar
  root throws `PATH_SET_CONFLICT`.
- Fill and remove: `Arr.dataFill(root, path, value)` writes the value only where the last segment
  is missing; a stored `null`, `0`, `""` and `false` count as present and are kept. A scalar or a
  stored `null` in the way throws `PATH_SET_CONFLICT`. `Arr.dataForget(root, path)` removes the
  value at the last segment; on a list the later elements shift down by one. Both take a
  `List<String>` of segments and accept `*` (every element), and both return a new read-only map or
  list without changing the input. A bare `*` at the end does nothing in `dataFill` and
  `dataForget`. When nothing is filled or removed, the result is the root itself for a node the
  library copied, or a read-only copy for a plain JDK map or list; a `null` root with nothing to write stays `null`.
- `EnumerableList.wrap(value)` gives a one-element list, an empty list for `null`, and holds a
  `List` argument as one element (call `of` to spread it).
- Not offered: reading by getter, by array or by `Set`.

Null versus missing: a stored `null` is a present value. `get` returns it (not the fallback) and
`has` is true. Only a path with no node to read is missing. A fallback is a plain value: a
`Supplier` or Kotlin lambda is returned as it is and never called.

`getAs` throws `PATH_VALUE_TYPE_MISMATCH` (context `member`, `expected`, `actual`) when the value is
of another type; a missing path or a stored `null` gives an empty `Optional`.

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.path.Arr;

Map<String, Object> config = Map.of(
        "app", Map.of("name", "Diwan", "port", 8080),
        "tags", List.of("a", "b"));
Arr.get(config, "app.name", null);                  // Diwan
Arr.get(config, "app.host", "localhost");           // localhost
Arr.getAs(config, "app.port", Integer.class);       // Optional[8080]
Arr.has(config, List.of("app.name", "tags.0"));     // true
EnumerableMap<String, Object> updated = Arr.set(config, "app.port", 9090);
Arr.get(config, "app.port", null);                  // 8080, the input is unchanged
Arr.dataGet(users, "*.name", null);                 // [Ada, Grace]
```

Kotlin (`get` returns `Any?`; pass the boxed class to `getAs`; do not pass a bare `null` as the
path of `dataGet`, which is ambiguous, pass a typed path):

```kotlin
import org.aristonis.diwan.collection.EnumerableList
import org.aristonis.diwan.collection.path.Arr

val name = Arr.get(config, "app.name", null)                          // Diwan
val port = Arr.getAs(config, "app.port", Int::class.javaObjectType)   // Optional[8080]
val ok = Arr.has(config, listOf("app.name", "tags.0"))                // true
val updated = Arr.set(config, "app.port", 9090)
val names = Arr.dataGet(users, "*.name", null)                        // [Ada, Grace]
val one = EnumerableList.wrap(listOf("x"))                            // [[x]]
```

## Error codes

The enum is `DiwanCollectionsErrorCode`; the full name reads `diwan.collections.<CODE>`.

Each code has its own exception class in `org.aristonis.diwan.collection.exception`, named after
the code (`RANGE_TOO_LARGE` is `DiwanCollectionsRangeTooLargeException`). Catch the class and read the code only
for logs. The Error codes page of the docs names the class and context keys for each code.

| Code | Thrown when | Context keys |
|---|---|---|
| `ITEM_NOT_FOUND` | `firstOrFail` or `sole` finds nothing | none |
| `MULTIPLE_ITEMS_FOUND` | `sole` finds more than one | `count` |
| `RANGE_TOO_LARGE` | `range` has more than `Integer.MAX_VALUE` values | `from`, `to` |
| `PAD_SIZE_TOO_LARGE` | `pad` size cannot be reached | `size` |
| `NULL_SORT_KEY` | a `sortBy`, `sortKeys()` or `sortKeys(direction)` key is null (`sortKeys(Comparator)` leaves null keys to the comparator) | `index` |
| `NULL_FLAT_MAP_RESULT` | a `flatMap` function returns null | `index` |
| `NULL_CALLBACK_RESULT` | an `applyWhen`/`applyUnless`/`applyWhenEmpty` callback, a `mapWithKeys` mapper or a `newList` hook returns null | `member`, `argument` |
| `GROUP_COUNT_TOO_SMALL` | `split` or `splitIn` gets a group count below 1 | `groups` |
| `STEP_TOO_SMALL` | `nth` or `sliding` gets a step below 1 | `step` |
| `SIZE_TOO_SMALL` | `chunk`, `sliding` or `forPage` gets a size or page size below 1 | `size` |
| `SUM_OVERFLOW` | the exact total of `sum` is outside the long range | none |
| `SCALE_TOO_SMALL` | `sumDecimal`, `percentage` or `percentageDecimal` gets a scale below 0 | `scale` |
| `PATH_VALUE_TYPE_MISMATCH` | `Arr.getAs` finds a value of another type than the one asked for | `member`, `expected`, `actual` |
| `EMPTY_PATH` | `Arr.dataGet`, `Arr.dataSet`, `Arr.dataFill` or `Arr.dataForget` gets an empty segment list | `member` |
| `PATH_MALFORMED` | an `Arr` path is empty or has an empty segment | `member`, `position` |
| `PATH_SET_CONFLICT` | a write meets a scalar or a stored `null` before its last segment, or a list index above the size or not an index | `member`, `position`, `actual` |
| `PATH_KEY_NOT_SEGMENT` | `Arr.dot` or `Arr.undot` meets a map key that is null, not a String, empty or holds a dot | `member`, `depth` |
| `PATH_CYCLE` | `Arr.dot` finds a cycle in the tree | `member`, `depth` |
| `SOURCE_CLOSE_FAILED` | a lazy view's source `close()` throws a checked exception | none |
| `SIZE_MISMATCH` | `combine` gets a values list with a different size than the list | `keyCount`, `valueCount` |
| `PRODUCT_TOO_LARGE` | `crossJoin` would make more rows than `Integer.MAX_VALUE - 8` | `sizes` |

All twenty-one codes are listed here. `sliding(size, step)` checks `size` before `step`. `position`
is the segment index and `depth` the nesting level; `actual` is the class name of the value found
(`null` for a null value). Every `Arr` error carries only the member name, positions or depths and
class names, never a key, path text or a value.

Match on the code, not the message text.

Lazy views (`lazy()`, `LazyEnumerable`, `eager()`, `keepOpen()`, and its `zip`, `chunk`, `sliding`, `chunkWhile`, `chunkBy`, `findFirst(test)`, `firstOrFail`, `sole`, `search`, `sum`, `reduce`, `implode` members): read `references/lazy.md`.

## Example

```java
import java.util.List;
import java.util.Map;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.EnumerableMap;
import org.aristonis.diwan.collection.SortDirection;
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException;
import org.aristonis.diwan.collection.exception.DiwanCollectionsRangeTooLargeException;
import org.aristonis.diwan.collection.list.Partition;

EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");

EnumerableMap<Integer, EnumerableList<String>> byLength = names.groupBy(String::length);
                                                                    // {3=[Ada], 5=[Grace], 4=[Alan]}
String grace = names.sole(n -> n.startsWith("G"));              // "Grace"
boolean hasAlan = names.containsWhere(n -> n.equals("Alan"));   // true
EnumerableList<Integer> down = EnumerableList.range(3, 1);      // [3, 2, 1]
EnumerableList<String> longestFirst = names.sortBy(String::length, SortDirection.DESC);
Partition<String> split = names.partition(n -> n.startsWith("A"));  // passed: Ada, Alan
String text = names.join(", ", " and ");                         // "Ada, Grace and Alan"
EnumerableList<String> upper = names.filter(n -> n.length() > 3).map(String::toUpperCase);  // [GRACE, ALAN]
EnumerableList<String> more = names.applyWhen(true, l -> l.concat(List.of("Linus")));
EnumerableList<String> tagged = names.zip(List.of(1, 2, 3), (n, i) -> i + ":" + n);
EnumerableList<String> padded = names.pad(5, "-");              // Ada, Grace, Alan, -, -

try {
    names.sole(n -> n.startsWith("A"));                          // Ada and Alan
} catch (DiwanCollectionsMultipleItemsFoundException e) {
    int found = e.getCount();                                    // 2
} catch (DiwanCollectionsItemNotFoundException e) {
    // nothing matched
}

try {
    EnumerableList.range(Integer.MIN_VALUE, Integer.MAX_VALUE);
} catch (DiwanCollectionsRangeTooLargeException e) {
    e.errorCode().code();                                        // "diwan.collections.RANGE_TOO_LARGE"
    e.context();                                                 // {from=-2147483648, to=2147483647}
}
```

Kotlin:

```kotlin
import org.aristonis.diwan.collection.EnumerableList
import org.aristonis.diwan.collection.SortDirection
import org.aristonis.diwan.collection.exception.DiwanCollectionsItemNotFoundException
import org.aristonis.diwan.collection.exception.DiwanCollectionsMultipleItemsFoundException
import org.aristonis.diwan.collection.exception.DiwanCollectionsRangeTooLargeException

val names = EnumerableList.make("Ada", "Grace", "Alan")

val byLength = names.groupBy { it.length }                 // {3=[Ada], 5=[Grace], 4=[Alan]}, an EnumerableMap
val grace = names.sole { it.startsWith("G") }              // "Grace"
val hasAlan = names.containsWhere { it == "Alan" }         // true
val down = EnumerableList.range(3, 1)                      // [3, 2, 1]
val longestFirst = names.sortBy({ it.length }, SortDirection.DESC)
val (startsWithA, others) = names.partition { it.startsWith("A") }  // Partition destructures
val text = names.join(", ", " and ")                       // "Ada, Grace and Alan"
val upper = names.filter { it.length > 3 }.map { it.uppercase() }  // [GRACE, ALAN]
val tagged = names.zip(listOf(1, 2, 3)) { n, i -> "$i:$n" }
val padded = names.pad(5, "-")

val numbers = EnumerableList.range(1, 6)
val first = numbers.take(2)                                // [1, 2]
val last = numbers.take(-2)                                // [5, 6]
val rest = numbers.skip(2)                                 // [3, 4, 5, 6]
val middle = numbers.slice(1, 2)                           // [2, 3]
val every4 = numbers.nth(4)                                // [1, 5]
val page = numbers.forPage(2, 2)                           // [3, 4]
val whileSmall = numbers.takeWhile { it < 3 }              // [1, 2]
val chunks = numbers.chunk(3)                              // [[1, 2, 3], [4, 5, 6]]
val windows = numbers.sliding(2, 3)                        // [[1, 2], [4, 5]]

try {
    names.sole { it.startsWith("A") }                      // Ada and Alan
} catch (e: DiwanCollectionsMultipleItemsFoundException) {
    val found = e.count                                    // 2
} catch (e: DiwanCollectionsItemNotFoundException) {
    // nothing matched
}

try {
    EnumerableList.range(Int.MIN_VALUE, Int.MAX_VALUE)
} catch (e: DiwanCollectionsRangeTooLargeException) {
    val code = e.errorCode().code()                        // "diwan.collections.RANGE_TOO_LARGE"
}
```

Slicing in Java:

```java
EnumerableList<Integer> numbers = EnumerableList.range(1, 6);

numbers.take(2);                       // [1, 2]
numbers.take(-2);                      // [5, 6]
numbers.skip(2);                       // [3, 4, 5, 6]
numbers.slice(1, 2);                   // [2, 3]
numbers.nth(4, 1);                     // [2, 6]
numbers.forPage(2, 2);                 // [3, 4]
numbers.takeUntil(x -> x > 3);         // [1, 2, 3]
numbers.chunk(3);                      // [[1, 2, 3], [4, 5, 6]]
EnumerableList.range(1, 7).split(3);   // [[1, 2, 3], [4, 5], [6, 7]]
EnumerableList.range(1, 7).splitIn(3); // [[1, 2, 3], [4, 5, 6], [7]]
```

## Aggregates

One example each, on `numbers = EnumerableList.make(1, 2, 3, 4, 5)` unless stated:

```java
long total = numbers.sum(n -> n);                                   // 15
double ratio = EnumerableList.make(1, 2, 3, 4).sumDouble(n -> n * 0.5);   // 5.0
BigDecimal money = EnumerableList.make("1.10", "2.25", "3.005")
        .sumDecimal(BigDecimal::new, 2);                            // 6.36 (rounded half up)
BigDecimal even = EnumerableList.make("0.100", "0.025")
        .sumDecimal(BigDecimal::new, 2, RoundingMode.HALF_EVEN);    // 0.12
OptionalDouble mean = numbers.avg(n -> n);                          // OptionalDouble[3.0]
OptionalDouble middle = EnumerableList.make(5, 1, 4, 2).median(n -> n);   // OptionalDouble[3.0]
Optional<Integer> smallest = numbers.min(n -> n);                   // Optional[1]
Optional<Integer> longest = EnumerableList.make("Ada", "Grace", "Alan").max(String::length);   // Optional[5]
EnumerableList<Integer> modes = EnumerableList.make(1, 2, 2, 3, 3).mode();   // [2, 3]
EnumerableList<Integer> parity = numbers.mode(n -> n % 2);          // [1]
OptionalDouble share = numbers.percentage(n -> n > 2, 2);           // OptionalDouble[60.0]
Optional<BigDecimal> exact = EnumerableList.make(1, 2, 3).percentageDecimal(n -> n > 1, 2);   // Optional[66.67]
Optional<BigDecimal> down = EnumerableList.make(1, 2, 3)
        .percentageDecimal(n -> n > 1, 2, RoundingMode.DOWN);       // Optional[66.66]
int folded = numbers.reduce(0, (carry, n) -> carry + n);            // 15
boolean allPositive = numbers.every(n -> n > 0);                    // true
```

Kotlin (every call below resolves to the library member; the result type is shown in the comment):

```kotlin
val numbers = EnumerableList.make(1, 2, 3, 4, 5)
val total = numbers.sum { it.toLong() }                     // 15, a Long
data class SaleRow(val id: String, val cents: Long)
val sales = EnumerableList.make(SaleRow("a", 1_500L), SaleRow("b", 2_500L))
val cents = sales.sum { it.cents }                          // 4000, a Long field needs no conversion
val ratio = EnumerableList.make(1, 2, 3, 4).sumDouble { it * 0.5 }   // 5.0
val priceTotal = EnumerableList.make("1.10", "2.25", "3.005").sumDecimal({ BigDecimal(it) }, 2)   // 6.36
val halfEven = EnumerableList.make("0.100", "0.025").sumDecimal({ BigDecimal(it) }, 2, RoundingMode.HALF_EVEN)   // 0.12
val average = numbers.avg { it.toDouble() }                 // OptionalDouble[3.0]
val middle = EnumerableList.make(5, 1, 4, 2).median { it.toDouble() }   // OptionalDouble[3.0]
val smallest = numbers.min { it }                           // Optional[1]
val longest = EnumerableList.make("Ada", "Grace", "Alan").max { it.length }   // Optional[5]
val modes = EnumerableList.make(1, 2, 2, 3, 3).mode()      // [2, 3]
val parity = numbers.mode { it % 2 }                        // [1]
val share = numbers.percentage({ it > 2 }, 2)               // OptionalDouble[60.0]
val shareDecimal = EnumerableList.make(1, 2, 3).percentageDecimal({ it > 1 }, 2)   // Optional[66.67]
val shareDown = EnumerableList.make(1, 2, 3).percentageDecimal({ it > 1 }, 2, RoundingMode.DOWN)   // Optional[66.66]
val folded = numbers.reduce(0) { a, b -> a + b }            // 15, an Integer
val allPositive = numbers.every { it > 0 }                  // true
```

Answers for an empty list:

| Member | Empty list gives |
|---|---|
| `sum` | `0` |
| `sumDouble` | `0.0` |
| `sumDecimal` | zero at the scale |
| `avg`, `median`, `percentage` | an empty `OptionalDouble` |
| `percentageDecimal` | an empty `Optional` |
| `min`, `max` | an empty `Optional` (also when every key is null) |
| `mode` | an empty list (also when every element or value is null) |
| `reduce` | the initial value; the step is never called |
| `every` | `true` |

Rules:

- Null: `min`, `max` and `mode` skip null keys and values. A null `Integer` or `Long` unboxed in a
  `sum`, `sumDouble`, `avg` or `median` callback throws `NullPointerException`, so `filter` the
  nulls out first. A null from a `sumDecimal` callback throws `NULL_CALLBACK_RESULT`.
- `sum` adds exactly into a long. Only the exact total is checked, after every element was read:
  outside the long range it throws `SUM_OVERFLOW`, and a running total that passes the range and
  comes back is fine.
- `sumDouble` is plain IEEE addition: the order matters, `0.1 + 0.2` gives
  `0.30000000000000004`, and infinity and NaN are results, not errors. Use `sumDecimal` for money.
- `sumDecimal`, `percentage` and `percentageDecimal` need a scale; below 0 throws
  `SCALE_TOO_SMALL` before the list is read, and 0 is accepted. The default rounding is HALF_UP; a
  `RoundingMode` argument changes it, and `UNNECESSARY` throws the JDK `ArithmeticException` when
  rounding is needed. `percentage` returns a double, `percentageDecimal` the exact `BigDecimal`.
- `avg` and `median` always return a double, so the values 1 and 3 give a median of `2.0`. The
  `median` sorts in `Double` order (NaN last) and stores one double per element.
- `min` and `max` return the key, not the element, in `sortBy` order; the first of equal keys wins.
  `min(x -> x)` is the smallest element.
- `mode` returns the first-seen element of every group with the highest count, in first-seen order;
  `mode(value)` returns the mapped values.
- `every` stops at the first element that fails. An empty list is `true`; add `isNotEmpty()` when
  you mean at least one element.
- Kotlin: a `sum` lambda must return a `Long`. An `Int` lambda is not widened, and the compiler
  reports an argument type mismatch: write `{ it.toLong() }`, or return a `Long` field. A lambda
  followed by a scale goes in parentheses, `sumDecimal({ ... }, 2)`, because only the last argument
  can be a trailing lambda.

## Hooks

`AbstractEnumerableList` has two protected hooks. `newList(List<T>)` builds the result of `sortBy`,
`sortUsing`, `unique`, `duplicates()`, `diff`, `intersection`, `filter`, `reject`, `concat`,
`reverse`, `partition` and the `where` filters except `whereInstanceOf(Class<R>)`, which builds a
plain list; return a read-only list with exactly those elements, not `this`.
`sameness(Object)` returns the key that `unique()`, `duplicates()`, `diff` and `intersection`
compare; it must be pure and accept null. Defaults: a plain read-only list, and the element itself.
The default `newList` keeps the list it receives as the storage of the result, without a copy. The
list is a working list that nothing else holds. An override that passes a list to
`super.newList(list)` must pass one that nothing else changes.
`mode()` calls `newList` once, also for an empty result, and `sameness` once per element. `mode(value)` and
the scalar members (`sum`, `sumDouble`, `sumDecimal`, `avg`, `median`, `min`, `max`, `percentage`,
`percentageDecimal`, `reduce`, `every`) call neither hook.

```java
import java.util.List;
import org.aristonis.diwan.collection.EnumerableList;
import org.aristonis.diwan.collection.list.AbstractEnumerableList;

final class Names extends AbstractEnumerableList<String> {
    private final List<String> items;

    Names(List<String> items) { this.items = List.copyOf(items); }

    @Override public String get(int index) { return items.get(index); }
    @Override public int size() { return items.size(); }

    @Override
    protected EnumerableList<String> newList(List<String> elements) {
        return new Names(elements);          // filter, sortBy ... keep the Names type
    }

    @Override
    protected Object sameness(Object element) {
        return element instanceof String s ? s.toLowerCase() : element;   // case-insensitive
    }
}

Names names = new Names(List.of("Ada", "ada", "Grace"));
names.unique();                  // [Ada, Grace], a Names
names.filter(n -> n.length() > 3);   // [Grace], a Names
```

Kotlin:

```kotlin
import org.aristonis.diwan.collection.EnumerableList
import org.aristonis.diwan.collection.list.AbstractEnumerableList

class Names(items: List<String>) : AbstractEnumerableList<String>() {
    private val items = items.toList()

    override fun get(index: Int): String = items[index]
    override val size: Int get() = items.size

    override fun newList(elements: List<String>): EnumerableList<String> = Names(elements)

    override fun sameness(element: Any?): Any? =
        if (element is String) element.lowercase() else element
}
```

## JSON

`EnumerableList` and `EnumerableMap` implement `Jsonable` from diwan-contracts. Each has four
methods that write the collection as JSON text:

```java
EnumerableList<String> names = EnumerableList.make("Ada", "Grace");
String compact = names.toJson();                     // ["Ada","Grace"]
String indented = names.toPrettyJson();              // one item per line, 2 spaces per level

EnumerableMap<String, Integer> scores = EnumerableMap.of(source);
String text = scores.toJson(new StrictJsonEncoder());   // the encoder you pass, for this call only
String pretty = scores.toPrettyJson(new StrictJsonEncoder());
```

- `toJson()` and `toPrettyJson()` use the built-in writer, `StrictJsonEncoder`.
- `toJson(JsonEncoder)` calls `encode` on the encoder you pass; `toPrettyJson(JsonEncoder)` calls
  `encodePretty`. A `null` encoder throws `NullPointerException`.
- `StrictJsonEncoder` is in `org.aristonis.diwan.collection.json`. It is public, final and
  thread-safe, so one shared instance can serve a whole application, and any Diwan package can
  use it, not only collections. `maxDepth()` returns 512.
- Compact text has no whitespace. Pretty text indents by 2 spaces per level, writes `"key": value`,
  puts each item on its own line and writes `[]` and `{}` for empty values. Only the maps, lists
  and `Arrayable` values the writer walks itself are indented. A nested `Jsonable`, such as a
  nested `EnumerableList` or `EnumerableMap`, is inserted as its compact `toJson()` text.
- The value model is closed. Each value is tested in this order, and the first match wins:
  `null`, `Jsonable` (its text is inserted as it is, never parsed again), `Arrayable` (written
  from `toMap()`), `Map` with `String` keys, `List`, then `String`, `Boolean`, `Byte`, `Short`,
  `Integer`, `Long`, `BigInteger`, `BigDecimal`, `Float` and `Double`. Any other type fails with
  `JSON_UNSUPPORTED_TYPE`, so convert it first:

  ```java
  Map<String, Object> row = new LinkedHashMap<>();
  row.put("status", status.name());        // enum to its name
  row.put("due", due.toString());          // date to its text
  String text = EnumerableMap.of(row).toJson();
  ```

- A `Float` stays a `Float`. `NaN` and infinity fail with `JSON_NOT_FINITE`. A map key that is not a
  `String` fails with `JSON_KEY_NOT_STRING`.
- Errors come from diwan-contracts, not `DiwanCollectionsException`: one class per code, all
  extending `DiwanContractsJsonEncodingException` (catch it for every JSON error). The classes are
  `DiwanContractsJsonUnsupportedTypeException`, `DiwanContractsJsonNotFiniteException`,
  `DiwanContractsJsonKeyNotStringException`, `DiwanContractsJsonTooDeepException` and
  `DiwanContractsJsonInvalidTextException` (a lone or reversed surrogate), in package
  `org.aristonis.diwan.contracts.support.exception`. The message names a class or a depth, never a
  value.
- The depth limit is 512 levels. It counts maps, lists and `Arrayable` values, not `Jsonable` text.
  A collection that holds itself fails with `JSON_TOO_DEEP`.
- The text is data, not HTML-safe. It escapes the quote, the backslash and every control character
  below U+0020. It writes `/`, non-ASCII characters, U+2028 and U+2029 as they are, so escape the
  text yourself before you put it in HTML or a script block.
- Only the iterator and for-each are fail-fast. A list made with `adopt` is written through its
  iterator, so a change to its source during the write may throw `ConcurrentModificationException`,
  which passes through unchanged. Use `of` when the source can change while you write.

## Pitfalls

- `adopt` reads from your list: a later change to the list shows through in the result, and what
  the result returns then is unspecified; copy with `of` if you keep the list.
- A list is read-only. `add`, `remove`, `set`, `sort`, `clear`, `removeIf` and the other change
  methods throw `UnsupportedOperationException`, and so does `iterator().remove()`. `subList` is an
  unmodifiable view. To change data, copy into an `ArrayList`, change it, and call
  `EnumerableList.of` again.
- `toList`, `toSet` and `toMap` return unmodifiable JDK copies, not live views, in the order of the
  sequence. `groupBy` returns an `EnumerableMap` of `EnumerableList`: recompile callers and change a
  `Map<K, List<T>>` target to `EnumerableMap<K, EnumerableList<T>>` (a Kotlin `Map<K, List<T>>`
  target still compiles).
- An `EnumerableMap` is read-only: the change methods throw `UnsupportedOperationException` with
  `read-only`, also through the Kotlin `MutableMap` view. `values()` is a snapshot, not a live
  view. Keys are not coerced: `Integer` 1, `Long` 1 and `"1"` are three keys. `only` and `except`
  take an `Iterable`, not varargs. `sortKeys` on keys of mixed types throws `ClassCastException`,
  and a null key throws `NULL_SORT_KEY` (not with `sortKeys(Comparator)`, where the comparator decides).
  `mergeWith` and `union` return new read-only maps and leave both maps unchanged.
  The result order of `mapWithKeys` follows the `Map` the
  mapper returns.
- `firstOrFail()` throws `DiwanCollectionsItemNotFoundException` for an empty list. `sole()` throws it for an empty
  list and `DiwanCollectionsMultipleItemsFoundException` for more than one item. `sole(predicate)` throws them for
  no match and for more than one match. `getCount()` is the number of items or matches found.
- Library errors are `DiwanCollectionsException` subclasses: catch the class (`DiwanCollectionsRangeTooLargeException`,
  `DiwanCollectionsItemNotFoundException`) and read `errorCode()` only for logs. The context holds numbers and names,
  never an element of the list.
- `Optional` results are empty for a null element. `firstOrFail` and `sole` return a null element
  as `null`.
- A null predicate, function or list argument throws `NullPointerException`, and so does a null
  comparator, direction, `others`, glue or final glue.
- `sortBy`, `sortUsing`, `unique`, `duplicates`, `diff`, `intersection` and `pluck` return new
  read-only lists, and the two parts of a `Partition` are read-only lists. On a subtype of
  `EnumerableList`: the result is a plain `EnumerableList` and keeps none of the subtype's extra
  members.
- `filter`, `reject`, `map`, `flatMap`, `concat`, `reverse`, `zip`, `pad` and the `where` filters
  return new read-only lists (`whereInstanceOf(Class<R>)` returns a plain list of `R`); `each`,
  `eachWhile` and `tap` return the receiver itself, not a copy. A null `concat` argument, `zip`
  list or combiner, callback or `otherwise` throws `NullPointerException`, and so does a null key
  function, bound, `values` collection or class in a `where` filter.
- `applyWhen` and `applyUnless` callbacks must not return null; it throws
  `DiwanCollectionsException` with `NULL_CALLBACK_RESULT`. Use `tap` for side
  effects. The names let Kotlin call them. `flatMap` throws `DiwanCollectionsException` with
  `NULL_FLAT_MAP_RESULT` and the index when the function returns null.
- `zip` is as long as the longer side and passes null for the missing side. `pad` adds at the end
  for a positive size and at the start for a negative size; a size that is too large throws
  `DiwanCollectionsException` with `PAD_SIZE_TOO_LARGE`.
- `sortBy` is stable, also for `SortDirection.DESC` (equal keys keep their order). A null sort key
  in `sortBy`, `sortKeys()` or `sortKeys(direction)` throws `DiwanCollectionsException` with
  `NULL_SORT_KEY` and the index of the element. For nulls-first, multi-key or other orders use
  `sortUsing` with a `Comparator` on a list, or `sortKeys(Comparator)` on a map, such as
  `Comparator.nullsFirst(Comparator.naturalOrder())`; a map's comparator keeps every key.
- Use `mergeWith`, not `Map.merge`, to combine two maps: `Map.merge` is the JDK change method and
  throws `UnsupportedOperationException` on an `EnumerableMap`.
- `union` keeps this map's stored `null`, `0`, `""` and `false`; the other map only adds the keys
  this map lacks. Use `mergeWith` when the other map's values should win.
- `unique`, `duplicates`, `diff` and `intersection` compare with `equals` and `hashCode`: `1` and
  `1L` differ and arrays compare by identity. `diff` and `intersection` keep order and repeats.
  `duplicates(value)` returns the mapped values, not the original elements; `unique(key)` returns
  the original elements.
- `join(glue, finalGlue)` uses the final glue literally, even when it is empty. A null element is
  written as `null` in `implode` and `join`; an empty list gives an empty string.
- `times` and `range`: `times(0, f)` is an empty list; `range` throws `DiwanCollectionsException`
  with `RANGE_TOO_LARGE` when the range has more than `Integer.MAX_VALUE` values.
- `count()` returns `long`; `size()` returns `int`.
- `of` on a list the library made returns the same list, with no new copy.
- Kotlin: the stdlib extensions `first()`, `last()`, `single()`, `firstOrNull` and `find` do not
  call the library. `first()` on an empty list throws `NoSuchElementException`, not
  `DiwanCollectionsItemNotFoundException`. Use `firstOrFail()`, `sole`, `findFirst` and `lastWhere` to get the
  library behavior. The lambda forms `count { ... }` and `findLast { ... }` also resolve to the
  stdlib. The library's `findFirst`, `findLast()` and `lastWhere` return `Optional`, not a nullable.
- Kotlin: `sortBy { }` and `partition { }` resolve to the library members, and a `Partition`
  destructures with `val (passed, failed) = ...` (`component1`, `component2`). `intersect` and
  `distinct` stay the stdlib extensions: call `intersection` and `unique` for the library.
- Kotlin: `filter { }`, `map { }`, `flatMap { }`, `zip` and `reverse()` resolve to the library
  members and return an `EnumerableList`; `reverse()` returns a new list, not `Unit`.
- Kotlin: pass `Int::class.javaObjectType` to `whereInstanceOf`, which matches `Integer` elements.
  `Int::class.java` is the primitive `int` and matches nothing.
- Member calls win over Kotlin extensions: `names.toList()`, `names.groupBy { }` and `names.count()`
  reach the library; `groupBy` returns an `EnumerableMap`, the others unmodifiable results. `size` is a property in Kotlin.
- Slicing: a negative `take`, `skip`, `slice` offset or `nth` offset counts from the end and does
  not throw, so a computed negative number reads from the end instead of failing. Every slicing
  member returns a new read-only list. The nested members (`chunk`, `chunkWhile`, `split`,
  `splitIn`, `sliding`) return a plain outer list of read-only inner lists; on an
  `AbstractEnumerableList` subclass each inner list comes from `newList`. A group count below 1
  throws `GROUP_COUNT_TOO_SMALL`, a step below 1 throws `STEP_TOO_SMALL`, and a size or page size
  below 1 throws `SIZE_TOO_SMALL`. `forPage` pages start at 1. `split` and `splitIn` give "at most"
  `groups` lists and never an empty one. The `chunkWhile` test gets a view of the chunk so far;
  do not keep the view, it changes as the chunk grows.
- Cost: `sliding` copies each window, so memory is about the number of windows times the window
  size. `take`, `skip`, `slice`, `nth` and `forPage` scan the list from the start, which matters on
  a custom list whose `get` is slow.
- Kotlin: `take(2)`, `takeWhile { }` and `take(-1)` reach the library members and return an
  `EnumerableList` (confirmed by running them from Kotlin). `take(-1)` returns the last element
  and does not throw, unlike the Kotlin stdlib `take`, which rejects a negative count.
- A custom `AbstractEnumerableList` subclass cannot override the change methods (they are `final`).
  Add `RandomAccess` only if `get(int)` is constant time. On Java 21 and later, `reversed()` returns
  a plain read-only `List`, not an `EnumerableList`.
- On Android, API 28 and later is supported. Nothing else is needed: the library has no
  dependencies besides diwan-contracts and no reflection.
- Paths: a stored `null` is present (`get` returns `null`, `has` is true); only a node that cannot
  be read is missing. `set`, `forget`, `dataSet`, `dataFill` and `dataForget` never change the
  input but share its untouched branches, so do not change the input afterwards. `getAs` with the wrong type throws
  `PATH_VALUE_TYPE_MISMATCH`; an empty path or empty segment throws `PATH_MALFORMED`; an empty
  segment list throws `EMPTY_PATH`; a write through a scalar or stored `null` throws
  `PATH_SET_CONFLICT`.
- Folding many maps with repeated `mergeWith` or `union` copies the whole map on each call. To combine many maps, fill one `LinkedHashMap` and call `EnumerableMap.adopt` once, and do not change that map afterwards.
- `mergeWith` and `union` read the other map once, but not at one instant: a plain map that another thread changes during the call may throw `ConcurrentModificationException`. Lock or copy it first.
- `combine` and `crossJoin` are members of `EnumerableList` only; a lazy view has neither, so call
  `eager()` first. `groupBy` on a lazy view reads the source to the end before it returns.
- To pair two lists into a map, use `combine`, not `zip` (it pads the short side with `null`) and
  not `Collectors.toMap` (it throws on a duplicate key).

Docs: pages under `docs/en/collections/` in https://github.com/diwan-dev/diwan-docs

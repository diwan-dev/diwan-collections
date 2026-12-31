---
name: diwan-collections-usage
description: Uses Diwan Collections in a Java, Kotlin or Android project. Use when adding org.aristonis:diwan-collections, making a read-only EnumerableList (of, adopt, make) or EnumerableMap (groupBy, keyBy, countBy, filter, flip, sortKeys, mergeWith, union), finding items (findFirst, firstOrFail, sole, where, whereIn, whereInstanceOf), slicing, chunking and paging (take, skip, chunk, sliding, forPage, chunkBy), combine and crossJoin, aggregates (sum, avg, median, min, max, mode, percentage, reduce), nested maps by dot path (Arr get, set, dataGet, dataSet, dataFill, dataForget, EnumerableList.wrap), copying or guarding a whole tree (Arr deepCopy, deepUnmodifiable), custom lists (newList, sameness, AbstractEnumerableList), JSON (toJson, toPrettyJson, StrictJsonEncoder), lazy views (lazy, LazyEnumerable, eager, keepOpen), or handling DiwanCollectionsException and its error codes.
---

# Diwan Collections usage

## Reference files

Read this file first. Open a reference file only when the task matches its row.

| File | Read it when |
|---|---|
| [`references/maps.md`](references/maps.md) | Making or using an `EnumerableMap` (`of`, `adopt`, `groupBy`, `keyBy`, `countBy`, `filter`, `flip`, `sortKeys`, `mergeWith`, `union`, `only`, `except`), including from Kotlin. |
| [`references/path.md`](references/path.md) | Reading or writing nested maps and lists by dot path (`Arr` get, getAs, has, set, forget, dot, undot, dataGet, dataSet, dataFill, dataForget, `deepCopy`, `deepUnmodifiable`, `EnumerableList.wrap`), or copying or guarding a whole tree. |
| [`references/aggregates.md`](references/aggregates.md) | Summing, averaging, counting shares or folding a list (`sum`, `sumDouble`, `sumDecimal`, `avg`, `median`, `min`, `max`, `mode`, `percentage`, `percentageDecimal`, `reduce`, `every`). |
| [`references/hooks.md`](references/hooks.md) | Writing a custom `Enumerable` or `AbstractEnumerableList`, or shaping results with the `newList` and `sameness` hooks. |
| [`references/json.md`](references/json.md) | Writing a list or map as JSON (`toJson`, `toPrettyJson`, `StrictJsonEncoder`) and its errors. |
| [`references/lazy.md`](references/lazy.md) | Reading large, slow or cursor sources lazily (`lazy()`, `LazyEnumerable`, `eager()`, `keepOpen()`, `SOURCE_CLOSE_FAILED`). |

## Steps

1. Add the dependency `org.aristonis:diwan-collections:0.2.0` (Maven Central). Its only runtime dependency is `org.aristonis:diwan-contracts`, which Gradle and Maven bring in.
2. Import each type from the package it lives in:

| Package | Public types |
|---|---|
| `org.aristonis.diwan.collection` | `Enumerable`, `EnumerableList`, `EnumerableMap`, `LazyEnumerable`, `SortDirection`, `DiwanCollectionsException`, `DiwanCollectionsErrorCode` |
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
   - Keyed forms, each returning an `EnumerableMap` (see `references/maps.md`): `flip()`, `keyBy(key)`,
     `countBy()`, `countBy(key)`, `mapWithKeys(mapper)`, `groupBy(key)` and `groupBy(key, value)`
     (each a map of `EnumerableList`; the two-function form maps each element to a value first,
     keys in first-seen order).
   - Sort: `sortedBy(key)`, `sortedBy(key, SortDirection.DESC)` and `sortUsing(comparator)`.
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
   - Combine: `concat(items)`, `zip(other, combiner)` (stops at the shorter side),
     `zipAll(other, combiner)` (pads the shorter side with `null`), `combine(values)` (this list's items as keys,
     the values by position, an `EnumerableMap`; a size mismatch throws `SIZE_MISMATCH`) and
     `crossJoin(lists)` (every combination, one item from each list per row; this list varies
     slowest; the rows are built in memory, so a large product needs gigabytes; too many rows
     throw `PRODUCT_TOO_LARGE`).
   - Reverse, shuffle and pad: `reverse()`, `shuffled()` and `shuffled(Random)` (a new list in random order; the receiver is unchanged; the same seed gives the same order), `pad(size, value)`.
   - Slice by position: `take(count)`, `takeLast(count)` and `skip(count)` (a count below 0
     throws `COUNT_TOO_SMALL`), `slice(offset)` and `slice(offset, length)` (a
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
   - Aggregates (twelve names, details in `references/aggregates.md`): `sum(toLong)`,
     `sumDouble(toDouble)`, `sumDecimal(toBigDecimal, scale)` and
     `sumDecimal(toBigDecimal, scale, mode)`, `avg(toDouble)`, `median(toDouble)`, `min(key)`,
     `max(key)`, `mode()` and `mode(value)`, `percentage(test, scale)`,
     `percentageDecimal(test, scale)` and `percentageDecimal(test, scale, mode)`,
     `reduce(initial, step)`, `every(test)`.
5. Keyed maps (`EnumerableMap<K, V>`, a read-only `Map`): read `references/maps.md`. A
   function that takes a key and its value gets the key first.
6. Handle errors: catch the exception class you handle, such as `DiwanCollectionsRangeTooLargeException`, or
   `DiwanCollectionsException` (abstract, the base of every library error), or `DiwanException`
   for every Diwan package. Read `errorCode()` and `context()` only for logs.
7. Need your own type? Implement `Enumerable<T>` (give it `iterator()`), or extend
   `AbstractEnumerableList<T>` and supply `get(int)` and `size()`. To change what its operations
   return or how they compare elements, override `newList` and `sameness`: read `references/hooks.md`.
8. Nested maps and lists by dot path, or a whole tree copied or guarded (`Arr`): read `references/path.md`.
9. JSON text from a list or map: read `references/json.md`.
10. Large or cursor sources, read lazily: read `references/lazy.md`.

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
EnumerableList<String> longestFirst = names.sortedBy(String::length, SortDirection.DESC);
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
val longestFirst = names.sortedBy({ it.length }, SortDirection.DESC)
val (startsWithA, others) = names.partition { it.startsWith("A") }  // Partition destructures
val text = names.join(", ", " and ")                       // "Ada, Grace and Alan"
val upper = names.filter { it.length > 3 }.map { it.uppercase() }  // [GRACE, ALAN]
val tagged = names.zip(listOf(1, 2, 3)) { n, i -> "$i:$n" }
val padded = names.pad(5, "-")

val numbers = EnumerableList.range(1, 6)
val first = numbers.take(2)                                // [1, 2]
val last = numbers.takeLast(2)                             // [5, 6]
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
numbers.takeLast(2);                   // [5, 6]
numbers.skip(2);                       // [3, 4, 5, 6]
numbers.slice(1, 2);                   // [2, 3]
numbers.nth(4, 1);                     // [2, 6]
numbers.forPage(2, 2);                 // [3, 4]
numbers.takeUntil(x -> x > 3);         // [1, 2, 3]
numbers.chunk(3);                      // [[1, 2, 3], [4, 5, 6]]
EnumerableList.range(1, 7).split(3);   // [[1, 2, 3], [4, 5], [6, 7]]
EnumerableList.range(1, 7).splitIn(3); // [[1, 2, 3], [4, 5, 6], [7]]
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
| `NULL_SORT_KEY` | a `sortedBy`, `sortKeys()` or `sortKeys(direction)` key is null (`sortKeys(Comparator)` leaves null keys to the comparator) | `index` |
| `NULL_FLAT_MAP_RESULT` | a `flatMap` function returns null | `index` |
| `NULL_CALLBACK_RESULT` | an `applyWhen`/`applyUnless`/`applyWhenEmpty` callback, a `mapWithKeys` mapper or a `newList` hook returns null | `member`, `argument` |
| `GROUP_COUNT_TOO_SMALL` | `split` or `splitIn` gets a group count below 1 | `groups` |
| `STEP_TOO_SMALL` | `nth` or `sliding` gets a step below 1 | `step` |
| `COUNT_TOO_SMALL` | `take`, `takeLast` or `skip` gets a count below 0 | `count` |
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

All twenty-two codes are listed here. `sliding(size, step)` checks `size` before `step`. `position`
is the segment index and `depth` the nesting level; `actual` is the class name of the value found
(`null` for a null value). Every `Arr` error carries only the member name, positions or depths and
class names, never a key, path text or a value.

Match on the code, not the message text.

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
- `sortedBy`, `sortUsing`, `unique`, `duplicates`, `diff`, `intersection` and `pluck` return new
  read-only lists, and the two parts of a `Partition` are read-only lists. On a subtype of
  `EnumerableList`: the result is a plain `EnumerableList` and keeps none of the subtype's extra
  members.
- `filter`, `reject`, `map`, `flatMap`, `concat`, `reverse`, `zip`, `zipAll`, `pad` and the `where` filters
  return new read-only lists (`whereInstanceOf(Class<R>)` returns a plain list of `R`); `each`,
  `eachWhile` and `tap` return the receiver itself, not a copy. A null `concat` argument, `zip`
  or `zipAll` list or combiner, callback or `otherwise` throws `NullPointerException`, and so does a null key
  function, bound, `values` collection or class in a `where` filter.
- `applyWhen` and `applyUnless` callbacks must not return null; it throws
  `DiwanCollectionsException` with `NULL_CALLBACK_RESULT`. Use `tap` for side
  effects. The names let Kotlin call them. `flatMap` throws `DiwanCollectionsException` with
  `NULL_FLAT_MAP_RESULT` and the index when the function returns null.
- `zip` is as long as the shorter side. `zipAll` is as long as the longer side and passes null for
  the missing side. `pad` adds at the end
  for a positive size and at the start for a negative size; a size that is too large throws
  `DiwanCollectionsException` with `PAD_SIZE_TOO_LARGE`.
- `sortedBy` is stable, also for `SortDirection.DESC` (equal keys keep their order). A null sort key
  in `sortedBy`, `sortKeys()` or `sortKeys(direction)` throws `DiwanCollectionsException` with
  `NULL_SORT_KEY` and the index of the element. For nulls-first, multi-key or other orders use
  `sortUsing` with a `Comparator` on a list, or `sortKeys(Comparator)` on a map, such as
  `Comparator.nullsFirst(Comparator.naturalOrder())`; a map's comparator keeps every key.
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
- Kotlin: `sortBy { }` stays Kotlin's in-place function and throws on a read-only list. Call
  `sortedBy { }`. Call `reverse()`, not `reversed()`: with Java 21 or later, `reversed()` gives a plain
  Kotlin list.
- Kotlin: `sortedBy { }` and `partition { }` resolve to the library members, and a `Partition`
  destructures with `val (passed, failed) = ...` (`component1`, `component2`). `intersect` and
  `distinct` stay the stdlib extensions: call `intersection` and `unique` for the library.
- Kotlin, on a list: `filter { }`, `map { }`, `flatMap { }`, `zip` and `reverse()` resolve to the library
  members and return an `EnumerableList`; `reverse()` returns a new list, not `Unit`.
- Kotlin: pass `Int::class.javaObjectType` to `whereInstanceOf`, which matches `Integer` elements.
  `Int::class.java` is the primitive `int` and matches nothing.
- Kotlin, on an `EnumerableMap`: `map.filter { k, v -> }` is the library member and returns an
  `EnumerableMap`. `map.filter { (k, v) -> }` and `map.filter { it.value ... }` are Kotlin's own
  `filter` and return a plain `Map`.
- Member calls win over Kotlin extensions: `names.toList()`, `names.groupBy { }` and `names.count()`
  reach the library; `groupBy` returns an `EnumerableMap`, the others unmodifiable results. `size` is a property in Kotlin.
- Slicing: a count below 0 in `take`, `takeLast` or `skip` throws `COUNT_TOO_SMALL`. A negative
  `slice` or `nth` offset counts from the end and does not throw. Every slicing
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
- Kotlin: `take(2)`, `takeLast(2)` and `takeWhile { }` reach the library members and return an
  `EnumerableList`.
- On Android, API 28 and later is supported. Nothing else is needed: the library has no
  dependencies besides diwan-contracts and no reflection.
- `combine` and `crossJoin` are members of `EnumerableList` only; a lazy view has neither, so call
  `eager()` first. `groupBy` on a lazy view reads the source to the end before it returns.
- To pair two lists into a map, use `combine`, not `zip` (it drops the extra items without an error) and
  not `Collectors.toMap` (it throws on a duplicate key).

Docs: pages under `docs/en/collections/` in https://github.com/diwan-dev/diwan-docs

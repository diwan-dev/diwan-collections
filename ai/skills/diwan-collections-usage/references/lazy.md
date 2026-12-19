# Lazy views (LazyEnumerable)

Read this when the task names `lazy()`, `LazyEnumerable`, `eager()`, `keepOpen()`, a database
cursor, a very large or slow source, or `SOURCE_CLOSE_FAILED`.

## Steps

1. Decide if you need a lazy view. Use one when the source is large, slow or endless, or when it
   is a cursor you must close, and you want only a few items (`take`, `findFirst`, `isEmpty`).
   Do not use one for a small list you read fully: `EnumerableList` is simpler.
2. Enter with `lazy()` on any `Enumerable`, or with a factory (below). Nothing is read yet.
3. Add steps. Each step returns a new `LazyEnumerable` and reads nothing.
4. End with a terminal call (`eager()`, `toList()`, `findFirst()`, a loop and so on). The source
   is read only now.
5. Close the source by the closing rules below.

## The real API

```java
// org.aristonis.diwan.collection.LazyEnumerable<T> extends Enumerable<T>
static <T> LazyEnumerable<T> from(Iterable<? extends T> source)
static LazyEnumerable<Integer> range(int from, int to)                 // both ends included
static <T> LazyEnumerable<T> times(int count, IntFunction<? extends T> factory) // positions 1..count
static <T> LazyEnumerable<T> empty()

// Enumerable<T>: default LazyEnumerable<T> lazy()   (reads nothing)

// the 12 steps (each returns LazyEnumerable)
filter(Predicate)  reject(Predicate)  map(Function)  flatMap(Function)
tapEach(Consumer)  concat(Iterable)   take(int)      skip(int)
takeWhile(Predicate)  takeUntil(Predicate)  skipWhile(Predicate)  skipUntil(Predicate)

LazyEnumerable<T> keepOpen()
EnumerableList<T> eager()      // one pass to the end, read-only list, keeps null
// terminals: toList, toSet, toMap, groupBy, count, isEmpty, findFirst, stream, iterator
```

`times` is 1-based: `times(3, i -> i * 10)` gives 10, 20, 30. A count below 1 gives an empty
view. `from` returns its argument as is when it already is a `LazyEnumerable`.

## Example

```java
import org.aristonis.diwan.collection.LazyEnumerable;
import java.util.List;

List<Integer> firstThree = LazyEnumerable.range(1, 1_000_000)
        .filter(n -> n % 2 == 0)
        .map(n -> n * 10)
        .take(3)
        .toList();                       // [20, 40, 60]; reads only the numbers it needs
```

A source that is `AutoCloseable` (a cursor wrapper that is also an `Iterable`):

```java
try (CursorRows rows = openRows()) {     // your Iterable + AutoCloseable
    var names = rows.lazy().map(Row::name).take(10).eager();   // closed once the pass ends
}
```

Kotlin: `list.filter { }` stays eager on a list. Write `list.lazy().filter { }.take(2)` for the
lazy view.

## Re-reading

A view is as re-iterable as its source. Each `iterator()` call starts a new pass over the
source, and two passes are independent. A one-shot source fails on its second pass as it would
in a plain loop.

## Closing rules

- When the source is an `AutoCloseable`, the pass closes it once, when the pass ends: at the end
  of the items, at an early stop (`take`, `takeWhile`, `takeUntil`), and when the source or a
  callback throws.
- `findFirst()` and `isEmpty()` read at most one item and close the source.
- `take(0)` never opens the source.
- A loop you leave with `break` before the pass ends does not close the source. Put the
  iteration in try-with-resources on the source and build the chain with `keepOpen()` inside the
  try block, so one owner closes the source (otherwise the chain and the try close it twice), or
  read with `toList()` or `eager()`.
- A failure thrown by a stream lambda (`map`, `forEach`) does not pass through the chain: close
  the stream with try-with-resources.
- `stream()` opens the pass at the terminal call. Closing the stream ends the pass and closes
  the source. A short-circuit call on a stream you never close leaves the source open: use
  try-with-resources on the stream.
- `keepOpen()` turns the auto-close off for the chain. You then close the source yourself after
  the last pass.
- Only the source of the chain is closed. An `AutoCloseable` given to `concat` or returned by
  the `flatMap` mapper is not closed by the chain (an inner `LazyEnumerable` ends with the outer
  pass).
- The source closes when the last needed item is pulled, so the n-th item of `take(n)` reaches
  you after the close. An element must not be a live view over the source (a row object that
  reads from an open cursor): copy what you need inside a `map` step.

## Negative counts

`take(-n)` and `skip(-n)` read the whole source before the first item is given. A database
source pulls every row, and an endless source never returns. Use a positive count on large
sources.

## Throwable ends the pass

A `Throwable` (an `Error` too) from a callback or the source ends the pass: the source is
closed and the exception is rethrown. Catching it and calling the same iterator again gives
`hasNext() == false` and a shortened sequence. Catch-and-continue is not supported; start a new
pass instead.

## Not thread safe

A view, its chain and its iterators must not be shared between threads.

## Error codes

| Code | Thrown when | Context keys |
|---|---|---|
| `SOURCE_CLOSE_FAILED` | `close()` of the source throws a checked exception; the exception is `DiwanCollectionsSourceCloseFailedException` and keeps it as its cause | none |

An unchecked exception or an `Error` from `close()` passes unchanged. When another `Throwable`
is already in flight, the close failure is added to it as suppressed.

## Pitfalls

- Never call `filter`, `map` or `take` on a plain `Enumerable` or `EnumerableList` and expect
  laziness: they are eager. Call `lazy()` first.
- Never rely on Kotlin `first()`, `any()` or `find { }` on a view to close a cursor: they stop
  early without ending the pass. Use `findFirst()`, `isEmpty()`, `take(n).toList()` or
  try-with-resources.
- Never keep a row or an element that points into an open source past the close.
- Never share a view between threads.

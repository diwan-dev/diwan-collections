# Diwan Collections rules

Diwan Collections (`org.aristonis:diwan-collections`) gives Java read-only sequences and lists that
turn into plain JDK collections: `Enumerable<T>`, `EnumerableList<T>` and
`AbstractEnumerableList<T>`, with the sort direction `SortDirection`, the split result
`Partition<T>` and two exceptions, `ItemNotFoundException` and `MultipleItemsFoundException`.
It runs on Java 17 or later and on Android 9 (API 28) or later, has no runtime dependencies, and
works from Kotlin. All public types are in the package `org.aristonis.diwan.collection`.

## Entry points

Start from `EnumerableList`. It is a `java.util.List` and an `Enumerable` at once, and it is
read-only.

```java
EnumerableList<String> copy = EnumerableList.of(someList);       // read-only copy of any List
EnumerableList<String> names = EnumerableList.make("Ada", "Grace", "Alan");
EnumerableList<Integer> tens = EnumerableList.times(3, i -> i * 10);   // i counts from 1
EnumerableList<Integer> down = EnumerableList.range(3, 1);             // [3, 2, 1]
String grace = names.sole(n -> n.startsWith("G"));
EnumerableList<String> byLengthDesc = names.sortBy(String::length, SortDirection.DESC);
EnumerableList<String> distinct = names.unique();                      // first of each value
Partition<String> split = names.partition(n -> n.startsWith("A"));     // split.passed(), split.failed()
String text = names.implode(", ");                                     // "Ada, Grace, Alan"
EnumerableList<String> shout = names.filter(n -> n.length() > 3).map(String::toUpperCase);  // [GRACE, ALAN]
EnumerableList<String> shown = names.applyWhen(true, l -> l.concat(List.of("Linus")));
EnumerableList<String> tagged = names.zip(List.of(1, 2, 3), (n, i) -> i + ":" + n);  // 1:Ada ...
EnumerableList<String> padded = names.pad(5, "-");                     // Ada, Grace, Alan, -, -
```

`Enumerable<T>` is the smaller contract: implement `iterator()` and you get `stream`, `toList`,
`toSet`, `toMap`, `groupBy`, `count`, `isEmpty` and `findFirst`. For your own list, extend
`AbstractEnumerableList<T>` and supply `get(int)` and `size()`.

## Rules

Always:

- Treat every `EnumerableList` as read-only. `add`, `remove`, `set`, `sort`, `clear` and the other
  change methods throw `UnsupportedOperationException`. Copy to a new list to change data.
- Expect `toList`, `toSet`, `toMap` and `groupBy` to return unmodifiable copies, not live views.
- Use `findFirst`, `findLast` and `lastWhere` when "no match" is a normal result (they return an
  `Optional`). Use `firstOrFail` or `sole` when "no match" is an error.
- Catch `ItemNotFoundException` (nothing found) and `MultipleItemsFoundException` (`sole` found more
  than one; `getCount()` gives how many). Both are unchecked and in the public package.
- Pass a non-null predicate or function. A null one throws `NullPointerException`; so does a null
  argument to `sortBy`, `sortUsing`, `diff`, `intersection`, `partition`, `pluck`, `implode`,
  `join`, `filter`, `reject`, `map`, `flatMap`, `each`, `eachWhile`, `tap`, `pipe`, `applyWhen`,
  `applyUnless`, `concat` and `zip`.
- Expect `sortBy`, `sortUsing`, `unique`, `duplicates`, `diff`, `intersection` and `pluck` to return
  new read-only lists, and `Partition` to hold two read-only lists (`passed()`, `failed()`).
  `filter`, `reject`, `map`, `flatMap`, `concat`, `reverse`, `zip` and `pad` also return new
  read-only lists; `each`, `eachWhile` and `tap` return the receiver itself.
- `applyWhen` and `applyUnless` callbacks must not return null (use `tap` for side effects). The
  names let Kotlin call them. `flatMap` throws `NullPointerException` naming the index when the
  function returns null. `zip` is as long as the longer side, with null for the missing side. `pad`
  adds at the end for a positive size and at the start for a negative size.
- Expect `sortBy` to be stable, and to throw `NullPointerException` naming the index when the key
  of an element is null. For descending, multi-key and null-aware orders use `sortUsing` with a
  `Comparator`.
- Expect `unique`, `duplicates`, `diff` and `intersection` to compare with `equals` and `hashCode`.
- On a subtype of `EnumerableList`: the result is a plain `EnumerableList` and keeps none of the
  subtype's extra members.
- In Kotlin, `sortBy` and `partition` answer from the library, and a `Partition` destructures:
  `val (passed, failed) = names.partition { ... }`. `intersect` and `distinct` stay the stdlib
  extensions; use `intersection` and `unique` for the library.
- In Kotlin, `filter`, `map`, `flatMap`, `zip` and `reverse` answer from the library and return an
  `EnumerableList`; `reverse()` returns a new list, not `Unit`.
- In Kotlin, use the library names `firstOrFail`, `sole`, `findFirst` and `lastWhere`. Kotlin's
  `first()`, `last()` and `single()` are stdlib extensions: on an empty list they throw
  `NoSuchElementException`, not the library exceptions.
- Declare `RandomAccess` on an `AbstractEnumerableList` subclass only when `get` runs in constant
  time.
- Import only from `org.aristonis.diwan.collection`.

Never:

- Cast an `EnumerableList` to a writable list, or wrap it to write through. It will not accept
  writes.
- Override a change method in an `AbstractEnumerableList` subclass. They are `final`.
- Rely on a `null` element being returned as an `Optional` value: `Optional` results are empty for a
  null element, while `firstOrFail` and `sole` return it as `null`.
- Put secrets or personal data in an issue or a report.

## Docs

- Guides: https://github.com/diwan-dev/diwan-docs, pages under `docs/en/collections/`.
- Source and issues: https://github.com/diwan-dev/diwan-collections (public).
- Security problems: privately, as `SECURITY.md` in the repository says. Never a public issue.
- Skills: the `skills/` folder next to this file.

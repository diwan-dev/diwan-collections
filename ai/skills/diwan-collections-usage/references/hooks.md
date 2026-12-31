# Hooks (newList, sameness, custom lists)

Read this when the task writes a custom `Enumerable`, extends `AbstractEnumerableList`, or changes what the list operations return or how they compare elements with the `newList` and `sameness` hooks.

## The real API

`AbstractEnumerableList` has two protected hooks. `newList(List<T>)` builds the result of `sortedBy`,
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

## Example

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
        return new Names(elements);          // filter, sortedBy ... keep the Names type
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

## Errors

| Code | When |
|---|---|
| `NULL_CALLBACK_RESULT` | a `newList` hook returns null; the full table is in SKILL.md |

## Pitfalls

- A custom `AbstractEnumerableList` subclass cannot override the change methods (they are `final`).
  Add `RandomAccess` only if `get(int)` is constant time. On Java 21 and later, `reversed()` returns
  a plain read-only `List`, not an `EnumerableList`.

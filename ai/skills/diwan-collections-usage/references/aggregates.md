# Aggregates (sum, avg, median, min, max, mode, percentage, reduce, every)

Read this when the task sums, averages, counts shares or folds a list: `sum`, `sumDouble`, `sumDecimal`, `avg`, `median`, `min`, `max`, `mode`, `percentage`, `percentageDecimal`, `reduce`, `every`.

## Contents

- Example
- Empty list
- Rules
- Errors

## Example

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

## Empty list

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

## Rules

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
- `min` and `max` return the key, not the element, in `sortedBy` order; the first of equal keys wins.
  `min(x -> x)` is the smallest element.
- `mode` returns the first-seen element of every group with the highest count, in first-seen order;
  `mode(value)` returns the mapped values.
- `every` stops at the first element that fails. An empty list is `true`; add `isNotEmpty()` when
  you mean at least one element.
- Kotlin: a `sum` lambda must return a `Long`. An `Int` lambda is not widened, and the compiler
  reports an argument type mismatch: write `{ it.toLong() }`, or return a `Long` field. A lambda
  followed by a scale goes in parentheses, `sumDecimal({ ... }, 2)`, because only the last argument
  can be a trailing lambda.

## Errors

| Code | When |
|---|---|
| `SUM_OVERFLOW` | the exact total of `sum` is outside the long range |
| `SCALE_TOO_SMALL` | `sumDecimal`, `percentage` or `percentageDecimal` gets a scale below 0 |
| `NULL_CALLBACK_RESULT` | a `sumDecimal` callback returns null |

The full table is in SKILL.md.

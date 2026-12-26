---
title: "batchByWeight()"
linkTitle: "batchByWeight()"
show_in_table: true
category: Grouping and Windowing
description: Group consecutive elements into `List` batches whose total weight, as measured by the given `weigher`, does not exceed `maxWeight`.
---


### Implementation Notes

This gatherer groups consecutive elements into batches whose total weight does not exceed `maxWeight`. The `weigher` is
called exactly once per element, in stream order. When the next element would push the current batch over `maxWeight`,
the current batch is emitted and a new batch starts with that element. The comparison is written so it cannot overflow.

An element that weighs more than `maxWeight` on its own is emitted in a batch of its own, after the current batch if
there is one. Call `failOnOversize()` to throw an `IllegalStateException` instead. Elements with a weight of zero join
the current batch, even when it is already at `maxWeight`. A negative weight throws an `IllegalStateException`.

Call `withMaxCount(maxCount)` to also limit the number of elements in each batch. A batch is emitted as soon as it holds
`maxCount` elements, or when the next element would push it over `maxWeight`, whichever comes first.

The lists emitted to the output stream are unmodifiable and never empty. Null elements are passed to the `weigher` as
they are, so the `weigher` decides how to weigh them. This gatherer runs sequentially.

Every batch is bounded by weight, so this gatherer works on infinite streams. The one exception is an unbounded run of
zero-weight elements: it never completes a batch, so the batch grows without bound unless `withMaxCount()` is set.

**Signature(s)**

`batchByWeight(long maxWeight, ToLongFunction<? super INPUT> weigher)`
* `maxWeight` - The maximum total weight of a batch, must be greater than 0.
* `weigher` - A non-null function returning the weight of each element. It must not return a negative value.

**Additional Methods**

| Method              | Purpose                                                                                                                                                                                                      |
|---------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `failOnOversize()`  | When an element weighs more than `maxWeight` on its own, throw an `IllegalStateException` instead of emitting it in a batch of its own. |
| `withMaxCount(int maxCount)` | Limit each batch to at most `maxCount` elements, in addition to `maxWeight`. Must be greater than 0. |

### Examples

#### Batches that fit a weight limit

The weight here is the length of each string. A batch is closed as soon as the next string would take it past 10.

```java
Stream
    .of("apple", "fig", "kiwi", "plum", "date")
    .gather(Gatherers4j.batchByWeight(10, String::length))
    .toList();

// [ ["apple", "fig"], ["kiwi", "plum"], ["date"] ]
```

#### An element heavier than the limit gets a batch of its own

By default, the oversize element is emitted alone, after the batch that was in progress.

```java
Stream
    .of("a", "bb", "cccccccc", "dd")
    .gather(Gatherers4j.batchByWeight(6, String::length))
    .toList();

// [ ["a", "bb"], ["cccccccc"], ["dd"] ]
```

#### Limit the number of elements in a batch

The first batch is closed by the count limit, and the second by the weight limit.

```java
Stream
    .of("a", "b", "c", "dddd", "eeeeee")
    .gather(Gatherers4j.batchByWeight(6, String::length).withMaxCount(2))
    .toList();

// [ ["a", "b"], ["c", "dddd"], ["eeeeee"] ]
```

#### Fail on an element heavier than the limit

With `failOnOversize()`, the same input throws instead.

```java
Stream
    .of("a", "bb", "cccccccc", "dd")
    .gather(Gatherers4j.batchByWeight(6, String::length).failOnOversize())
    .toList();

// throws IllegalStateException: Element weight 8 exceeds max weight 6
```

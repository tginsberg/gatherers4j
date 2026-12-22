---
title: "repeat()"
linkTitle: "repeat()"
show_in_table: true
category: Sequence Operations
description: Repeatedly emit the input stream to the output stream a given number of times.
infinite_streams: repeat

---

### Implementation Notes

For a version of this Gatherer that repeats infinitely, see [`repeatInfinitely()`](/gatherers4j/gatherers/sequence-operations/repeatinfinitely/).

The first copy of each element is emitted as it arrives, and later copies are emitted after the input stream ends. A
`repeats` of 1 emits the input stream once and keeps nothing in memory. A `repeats` of 0 emits nothing and stops
reading the input stream immediately. Both work on infinite streams.

**Signature**

`repeat(int repeats)`
* `repeats` - The number of times the input stream is emitted to the output stream, must not be negative


### Examples

#### Repeat the input stream 3 times to the output stream

```java
Stream
    .of("A", "B", "C")
    .gather(Gatherers4j.repeat(3))
    .toList();
    
// [ "A", "B", "C", "A", "B", "C", "A", "B", "C" ]
```


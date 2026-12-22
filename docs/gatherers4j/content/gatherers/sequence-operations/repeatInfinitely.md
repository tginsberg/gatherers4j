---
title: "repeatInfinitely()"
linkTitle: "repeatInfinitely()"
show_in_table: true
category: Sequence Operations
description: Repeatedly emit the input stream to the output stream, infinitely.
infinite_streams: repeat

---

### Implementation Notes

For a version of this Gatherer that repeats a finite number of times, see [`repeat()`](/gatherers4j/gatherers/sequence-operations/repeat/).

A downstream operation such as `limit()` stops the repetition only on a sequential stream. On a parallel stream, the
JDK runs this gatherer to completion before `limit()` sees any output, so it never ends and eventually runs out of
memory. Call `sequential()` before `gather()` if the stream might be parallel; note that this makes the whole stream
sequential.

**Signature**

`repeatInfinitely()`


### Examples

#### Repeat the input stream forever

```java
Stream
    .of("A", "B", "C")
    .gather(Gatherers4j.repeatInfinitely())
    .toList();
    
// [ "A", "B", "C", "A", "B", "C", "A", "B", "C" ... <forever> ]
```


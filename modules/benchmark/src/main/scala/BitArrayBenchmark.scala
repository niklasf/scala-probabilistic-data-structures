package se.thanh.pds.bloomfilter

import _root_.bloomfilter.mutable.UnsafeBitArray as LegacyUnsafeBitArray
import org.openjdk.jmh.annotations.{ Benchmark, Fork, Level, Param, Scope, Setup, State, TearDown }
import org.openjdk.jmh.infra.Blackhole

@Fork(
  value = 1,
  jvmArgsAppend = Array("-Xmx1G", "--add-opens=java.base/java.lang=ALL-UNNAMED")
)
@State(Scope.Benchmark)
class BitArrayBenchmark:

  private val numberOfBits = 9585059L

  @Param(Array("10", "100", "1000"))
  var batchSize: Int = compiletime.uninitialized

  private var indices: Array[Long]                              = compiletime.uninitialized
  private var currentOnHeap: BitArray                           = compiletime.uninitialized
  private var concreteCurrentOnHeap: internal.OnHeapBitArray    = compiletime.uninitialized
  private var currentFfmOffHeap: internal.ForeignMemoryBitArray = compiletime.uninitialized
  private var currentUnsafeOffHeap: internal.UnsafeBitArray     = compiletime.uninitialized
  private var currentFfmOffHeapTrait: OffHeapBitArray           = compiletime.uninitialized
  private var currentUnsafeOffHeapTrait: OffHeapBitArray        = compiletime.uninitialized
  private var legacyUnsafeOffHeap: LegacyUnsafeBitArray         = compiletime.uninitialized

  @Setup(Level.Trial)
  def setup(): Unit =
    indices = Array.tabulate(batchSize)(index => (index.toLong + 1L) * numberOfBits / (batchSize.toLong + 1L))

    currentOnHeap = BitArray.instance(numberOfBits)
    concreteCurrentOnHeap = new internal.OnHeapBitArray(numberOfBits)
    currentFfmOffHeap = new internal.ForeignMemoryBitArray(numberOfBits)
    currentUnsafeOffHeap = new internal.UnsafeBitArray(numberOfBits)
    currentFfmOffHeapTrait = new internal.ForeignMemoryBitArray(numberOfBits)
    currentUnsafeOffHeapTrait = new internal.UnsafeBitArray(numberOfBits)
    legacyUnsafeOffHeap = new LegacyUnsafeBitArray(numberOfBits)

    var index = 0

    // Enforce the intended benchmark contract: every get measures a positive lookup.
    while index < indices.length do
      val bitIndex = indices(index)
      currentOnHeap.set(bitIndex)
      concreteCurrentOnHeap.set(bitIndex)
      currentFfmOffHeap.set(bitIndex)
      currentUnsafeOffHeap.set(bitIndex)
      currentFfmOffHeapTrait.set(bitIndex)
      currentUnsafeOffHeapTrait.set(bitIndex)
      legacyUnsafeOffHeap.set(bitIndex)
      index += 1

  @TearDown(Level.Trial)
  def tearDown(): Unit =
    try currentFfmOffHeap.close()
    finally
      try currentUnsafeOffHeap.close()
      finally legacyUnsafeOffHeap.dispose()

  @Benchmark
  def concreteCurrentOnHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      concreteCurrentOnHeap.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def concreteCurrentOnHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if concreteCurrentOnHeap.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def currentOnHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      currentOnHeap.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def currentOnHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if currentOnHeap.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def concreteCurrentFfmOffHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      currentFfmOffHeap.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def concreteCurrentFfmOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if currentFfmOffHeap.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def concreteCurrentUnsafeOffHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      currentUnsafeOffHeap.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def concreteCurrentUnsafeOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if currentUnsafeOffHeap.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def abstractCurrentFfmOffHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      currentFfmOffHeapTrait.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def abstractCurrentFfmOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if currentFfmOffHeapTrait.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def abstractCurrentUnsafeOffHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      currentUnsafeOffHeapTrait.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def abstractCurrentUnsafeOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if currentUnsafeOffHeapTrait.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def legacyUnsafeOffHeapSet(blackhole: Blackhole): Unit =
    var index = 0
    while index < indices.length do
      legacyUnsafeOffHeap.set(indices(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def legacyUnsafeOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < indices.length do
      if legacyUnsafeOffHeap.get(indices(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

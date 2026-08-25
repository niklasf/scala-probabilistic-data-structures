package benchmarks.bloomfilter

import bloomfilter.mutable.BloomFilter as LegacyBloomFilter
import org.openjdk.jmh.annotations.{ Benchmark, Fork, Level, Param, Scope, Setup, State, TearDown }
import org.openjdk.jmh.infra.Blackhole
import se.thanh.pds.bloomfilter.{
  BloomFilter as CurrentBloomFilter,
  OffHeapBloomFilter as CurrentOffHeapBloomFilter
}

@Fork(
  value = 1,
  jvmArgsAppend = Array("-Xmx1G", "--add-opens=java.base/java.lang=ALL-UNNAMED")
)
@State(Scope.Benchmark)
class LongItemBenchmark:

  private val itemsExpected     = 1000000L
  private val falsePositiveRate = 0.01

  @Param(Array("10", "100", "1000"))
  var batchSize: Int = compiletime.uninitialized

  private var items: Array[Long]                              = compiletime.uninitialized
  private var currentOnHeap: CurrentBloomFilter[Long]         = compiletime.uninitialized
  private var currentOffHeap: CurrentOffHeapBloomFilter[Long] = compiletime.uninitialized
  private var legacy: LegacyBloomFilter[Long]                 = compiletime.uninitialized

  @Setup(Level.Trial)
  def setup(): Unit =
    items = Array.tabulate(batchSize)(index => index.toLong + 1L)
    currentOnHeap = CurrentBloomFilter[Long](itemsExpected, falsePositiveRate)
    currentOffHeap = CurrentBloomFilter.offHeap[Long](itemsExpected, falsePositiveRate)
    legacy = LegacyBloomFilter[Long](itemsExpected, falsePositiveRate)

    // Enforce the intended benchmark contract: every get measures a positive lookup.
    var index = 0
    while index < items.length do
      val item = items(index)
      currentOnHeap.add(item)
      currentOffHeap.add(item)
      legacy.add(item)
      index += 1

  @TearDown(Level.Trial)
  def tearDown(): Unit =
    try currentOffHeap.close()
    finally legacy.dispose()

  @Benchmark
  def currentOnHeapAdd(blackhole: Blackhole): Unit =
    var index = 0
    while index < items.length do
      currentOnHeap.add(items(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def currentOnHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < items.length do
      if currentOnHeap.mightContain(items(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def currentOffHeapAdd(blackhole: Blackhole): Unit =
    var index = 0
    while index < items.length do
      currentOffHeap.add(items(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def currentOffHeapGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < items.length do
      if currentOffHeap.mightContain(items(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

  @Benchmark
  def legacyAdd(blackhole: Blackhole): Unit =
    var index = 0
    while index < items.length do
      legacy.add(items(index))
      index += 1
    blackhole.consume(index)

  @Benchmark
  def legacyGet(blackhole: Blackhole): Unit =
    var index = 0
    var hits  = 0
    while index < items.length do
      if legacy.mightContain(items(index)) then hits += 1
      index += 1
    blackhole.consume(hits)

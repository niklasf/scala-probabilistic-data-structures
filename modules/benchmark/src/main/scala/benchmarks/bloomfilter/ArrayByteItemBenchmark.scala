package benchmarks.bloomfilter

import bloomfilter.mutable.BloomFilter as LegacyBloomFilter
import org.openjdk.jmh.annotations.{ Benchmark, Fork, Level, Param, Scope, Setup, State, TearDown }
import org.openjdk.jmh.infra.Blackhole
import se.thanh.pds.bloomfilter.{
  BloomFilter as CurrentBloomFilter,
  OffHeapBloomFilter as CurrentOffHeapBloomFilter
}

import scala.util.Random

@Fork(
  value = 1,
  jvmArgsAppend = Array("-Xmx1G", "--add-opens=java.base/java.lang=ALL-UNNAMED")
)
@State(Scope.Benchmark)
class ArrayByteItemBenchmark:

  private val itemsExpected     = 1000000L
  private val falsePositiveRate = 0.01

  @Param(Array("8", "32", "256", "1024"))
  var length: Int = compiletime.uninitialized

  @Param(Array("10", "100", "1000"))
  var batchSize: Int = compiletime.uninitialized

  private var items: Array[Array[Byte]]                              = compiletime.uninitialized
  private var currentOnHeap: CurrentBloomFilter[Array[Byte]]         = compiletime.uninitialized
  private var currentOffHeap: CurrentOffHeapBloomFilter[Array[Byte]] = compiletime.uninitialized
  private var legacy: LegacyBloomFilter[Array[Byte]]                 = compiletime.uninitialized

  @Setup(Level.Trial)
  def setup(): Unit =
    val random = new Random(0L)
    items = Array.tabulate(batchSize) { index =>
      val item = new Array[Byte](length)
      random.nextBytes(item)
      item(0) = (index >>> 24).toByte
      item(1) = (index >>> 16).toByte
      item(2) = (index >>> 8).toByte
      item(3) = index.toByte
      item
    }

    currentOnHeap = CurrentBloomFilter[Array[Byte]](itemsExpected, falsePositiveRate)
    currentOffHeap = CurrentBloomFilter.offHeap[Array[Byte]](itemsExpected, falsePositiveRate)
    legacy = LegacyBloomFilter[Array[Byte]](itemsExpected, falsePositiveRate)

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

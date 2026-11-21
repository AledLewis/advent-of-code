fun main() {


    println(puzz.parse().solve1("svr", "fft"))
    println(puzz.parse().solve1("fft", "dac"))

    println(puzz.parse().solve1("dac", "fft"))
    println(puzz.parse().solve1("dac", "out"))


}

fun List<Device>.toMap() = associate { it.id to it }

fun List<Device>.root(root: String = "you") = first { it.id == root }

fun List<Device>.solve1(ins: String = "you", outs: String = "out"): Long {

    val cache = mutableMapOf<String, Long>()

    val map = toMap()
    fun Device.countStepsToOut(): Long {
        if(cache.containsKey(id)){
            return cache.getValue(id)
        }


        return attachedTo.sumOf { next ->

            if (next == "out" && outs != "out") {
                0L
            } else if (next != outs) {
                map[next]!!
                    .countStepsToOut()
            } else {
                1L
            }

        }.also { cache[id] = it }
    }


    return root(ins).countStepsToOut()

}

fun List<Device>.solve2(): Long {

    val map = toMap()


    data class PathResult(
        val sawDacCount: Long,
        val sawFftCount: Long,
        val sawBothCount: Long,
        val dontCareCount: Long
    ) {
        fun add(other: PathResult) = PathResult(
            sawDacCount + other.sawDacCount,
            sawFftCount + other.sawFftCount,
            sawBothCount + other.sawBothCount,
            dontCareCount + other.dontCareCount
        )
    }

    val resultCache = mutableMapOf<String, PathResult>()

    fun Device.countStepsToOut(seenDac: Boolean, seenFft: Boolean): PathResult {

        //lift from relevant caches
        if (resultCache[id] != null) {
            return resultCache[id]!!
        }


        val newSeenDac = (id == "dac") || seenDac
        val newSeenFft = (id == "fft") || seenFft
        println("id [$id] seend [$newSeenDac] seenf [$newSeenFft]")

        return attachedTo.map { next ->
            if (next != "out") {
                map[next]!!
                    .countStepsToOut(seenDac = newSeenDac, seenFft = newSeenFft)
            } else {
                PathResult(
                    sawDacCount = if (newSeenDac) 1 else 0,
                    sawFftCount = if (newSeenFft) 1 else 0,
                    sawBothCount = if (newSeenFft && newSeenDac) 1 else 0,
                    dontCareCount = 1
                )
            }

        }.reduce { x, y -> x.add(y) }

            .also { resultCache[id] = it }
    }


    return root("fft").countStepsToOut(seenDac = false, seenFft = false)
        .sawBothCount

}


val test = """aaa: you hhh
you: bbb ccc
bbb: ddd eee
ccc: ddd eee fff
ddd: ggg
eee: out
fff: out
ggg: out
hhh: ccc fff iii
iii: out"""

val test2 = """svr: aaa bbb
aaa: fft
fft: ccc
bbb: tty
tty: ccc
ccc: ddd eee
ddd: hub
hub: fff
eee: dac
dac: fff
fff: ggg hhh
ggg: out
hhh: out""".trimIndent()

data class Device(val id: String, val attachedTo: Set<String>)

fun String.parse(): List<Device> =
    split("\n").map { line ->
        val id = line.substringBefore(':')
        val attachedTo = line.substringAfter(':').trim().split(" ").toSet()
        Device(id, attachedTo)
    }

// `puzz` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.
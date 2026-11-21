import java.util.PriorityQueue
import java.util.SortedSet
import kotlin.collections.forEach
import kotlin.math.pow
import kotlin.math.sqrt

fun main() {
    solve1(test, 10)
    solve1(puzz, 1000)
    solve2(test, 10)
    solve2(puzz, 1000)
}


fun solve1(str: String, max: Int) {

    val points = str.parse().also { println("${it.size} points") }
    val pointStack = points.toMutableList()
    val distances = mutableListOf<Distance>()

    while (pointStack.isNotEmpty()) {
        val point = pointStack.removeFirst()
        for (other in pointStack) {
            distances.add(Distance.fromPoints(point, other))
        }
    }

    val connections = distances.sortedBy { it.distance }
        .take(max)

    data class Node(val id: Int, var parent: Node?) {
        fun mostLow(): Int = parent?.mostLow() ?: id
        fun root(): Node = parent?.root() ?: this
    }

    /**
     * we don't really care about the nodes, we just care that they are all linked to the least number
     */
    val weirdMap = mutableMapOf<Int, Node>()

    connections.forEach { (lower, higher, _) ->

        val currentLower = weirdMap.getOrDefault(lower, Node(lower, null))

        val currentHigher = weirdMap.getOrDefault(higher, Node(higher, currentLower))

        val currentLowerRoot = currentLower.root()
        val currentHigherRoot = currentHigher.root()

        if(currentLowerRoot.id < currentHigherRoot.id){
            currentHigherRoot.parent = currentLowerRoot
        } else if( currentHigherRoot.id < currentLowerRoot.id){
            currentLowerRoot.parent = currentHigherRoot
        }
        weirdMap[lower] = currentLowerRoot
        weirdMap[higher] = currentHigherRoot
    }


    val groups = weirdMap.entries.groupBy { it.value.mostLow() }

    println("Total >1 circuits ${groups.size} Total in >1 circuits ${groups.values.sumOf { it.size }}, Total outside ${points.size - groups.values.sumOf { it.size }}")

    groups.values.toList()
        .sortedBy { -it.size }
        .take(3)
        .also { println("Largest 3 }") }
        .fold(1) { a, b -> a * b.size }
        .also { println(it) }

}

fun solve2(str: String, max: Int) {
    //whoops
    idSeq = 0

    val points = str.parse().also { println("${it.size} points") }
    val pointStack = points.toMutableList()
    val distances = mutableListOf<Distance>()

    while (pointStack.isNotEmpty()) {
        val point = pointStack.removeFirst()
        for (other in pointStack) {
            distances.add(Distance.fromPoints(point, other))
        }
    }

    val connections = distances.sortedBy { it.distance }.iterator()

    data class Node(val id: Int, var parent: Node?) {
        fun mostLow(): Int = parent?.mostLow() ?: id
        fun root(): Node = parent?.root() ?: this
    }

    /**
     * we don't really care about the nodes, we just care that they are all linked to the least number
     */
    val weirdMap = mutableMapOf<Int, Node>()

    var going = true
    var thisCon = connections.next()

    while (going){
        val (lower, higher) = thisCon
        val currentLower = weirdMap.getOrDefault(lower, Node(lower, null))

        val currentHigher = weirdMap.getOrDefault(higher, Node(higher, currentLower))

        val currentLowerRoot = currentLower.root()
        val currentHigherRoot = currentHigher.root()

        if(currentLowerRoot.id < currentHigherRoot.id){
            currentHigherRoot.parent = currentLowerRoot
        } else if( currentHigherRoot.id < currentLowerRoot.id){
            currentLowerRoot.parent = currentHigherRoot
        }
        weirdMap[lower] = currentLowerRoot
        weirdMap[higher] = currentHigherRoot

        going = weirdMap.size < points.size
        if(going){
            thisCon = connections.next()
        }
    }

    val (lower,higher) = thisCon

    val pointLower = points[lower]
    val pointHigher = points[higher]

    println("Last is $pointLower to $pointHigher code is ${pointLower.x * pointHigher.x}")



}

data class Distance(val lower: Int, val higher: Int, val distance: Double) {

    init {
        check(lower < higher)
    }


    companion object {
        fun fromPoints(point3D: Point3D, other: Point3D): Distance {
            val distance = point3D.distanceFrom(other)
            return Distance(
                point3D.id.coerceAtMost(other.id),
                point3D.id.coerceAtLeast(other.id),
                distance
            )
        }
    }
}

var idSeq = 0

data class Point3D(val id: Int = idSeq++, val x: Long, val y: Long, val z: Long) {
    fun distanceFrom(other: Point3D): Double =
        sqrt((x - other.x).toDouble().pow(2) + (y - other.y).toDouble().pow(2) + (z - other.z).toDouble().pow(2))

}

fun String.parse(): List<Point3D> = split("\n")
    .map { line ->
        line.split(",")
            .let { Point3D(x = it[0].toLong(), y = it[1].toLong(), z = it[2].toLong()) }
    }

val test = """162,817,812
57,618,57
906,360,560
592,479,940
352,342,300
466,668,158
542,29,236
431,825,988
739,650,466
52,470,668
216,146,977
819,987,18
117,168,530
805,96,715
346,949,466
970,615,88
941,993,340
862,61,35
984,92,344
425,690,689"""

// `puzz` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.

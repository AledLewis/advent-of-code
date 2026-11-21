import com.microsoft.z3.Context
import com.microsoft.z3.IntNum
import com.microsoft.z3.Status
import org.chocosolver.solver.Model
import org.chocosolver.solver.search.limits.NodeCounter
import org.chocosolver.solver.search.strategy.Search
import kotlin.math.pow
import kotlin.math.sqrt

fun main() {
//    println(test.parse1().sumOf { it.solve1() })
//    println(puzz.parse1().sumOf { it.solve1() })
    println(test.parse2().map { it.solve() })


    println(test.parse2().map { it.solveilp() })
    println(
        puzz
            .parse2()
            .mapIndexed { i, it -> i to it }
//            .filter { (i, _) -> solved.map { it.first }.contains(i).not() }
            .parallelStream()

            .map { (i, it) ->
                it
//                    .also { println(i) }
                    .solveZ3()
//                .also { println("${i.toString().padStart(3, '0')} : $it") }
            }
//            .also { println(it) }
            .toList().sum()
//            .plus(solved.sumOf { it.second })
    )
}

fun PuzzleLine2.solveZ3(): Int {
    Context().use { ctx ->
        val optimizer = ctx.mkOptimize()

        val maxJ = endJoltages.joltages.max()

        // Decision vars
        val buttonVars = switchMasks.mapIndexed { i, mask ->
            val affectingIndices = mask.joltages.withIndex().filter { it.value != 0 }
            val maxVal = affectingIndices.minOfOrNull { endJoltages.joltages[it.index] } ?: 0

            val v = ctx.mkIntConst("b$i")
            optimizer.Add(ctx.mkGe(v, ctx.mkInt(0)))
            optimizer.Add(ctx.mkLe(v, ctx.mkInt(maxVal)))
            v
        }

        // Total pressed
        val totalPressed = ctx.mkIntConst("total_pressed")
        val sum = ctx.mkAdd(*buttonVars.toTypedArray())
        optimizer.Add(ctx.mkEq(totalPressed, sum))
        optimizer.Add(ctx.mkGe(totalPressed, ctx.mkInt(maxJ)))

        // Per-joltage constraints
        endJoltages.joltages.indices.forEach { i ->
            val affectingVars = switchMasks.indices
                .filter { switchMasks[it].joltages[i] == 1 }
                .map { buttonVars[it] }

            if (affectingVars.isNotEmpty()) {
                val joltageSum = ctx.mkAdd(*affectingVars.toTypedArray())
                optimizer.Add(ctx.mkEq(joltageSum, ctx.mkInt(endJoltages.joltages[i])))
            }
        }

        // Minimize
        optimizer.MkMinimize(totalPressed)

        return if (optimizer.Check() == Status.SATISFIABLE) {
            val model = optimizer.model
            (model.evaluate(totalPressed, false) as IntNum).int
        } else {
            error("No solution found")
        }
    }
}

fun PuzzleLine2.solveilp(): Int {
    val model = Model("my problem")

    val maxJ = endJoltages.joltages.max()
    val upper = endJoltages.size * maxJ

    // Decision vars
    val buttonToVars = switchMasks.mapIndexed { i, mask ->
        val max = mask.joltages
            .withIndex()
            .filter { it.value != 0 }
            .minOfOrNull { endJoltages.joltages[it.index] } ?: 0
        model.intVar("b$i", 0, max)
    }

    // Total
    val totalPressed = model.intVar("total_pressed", 0, upper)
    model.sum(buttonToVars.toTypedArray(), "=", totalPressed).post()
    model.arithm(totalPressed, ">=", maxJ).post()

    // Per-joltage = fixed target
    endJoltages.joltages.indices.forEach { i ->
        val affectingVars = switchMasks.indices
            .filter { switchMasks[it].joltages[i] == 1 }
            .map { buttonToVars[it] }
            .toTypedArray()

        model.sum(affectingVars, "=", endJoltages.joltages[i]).post()
    }

    val solver = model.solver

    val vars = buttonToVars.shuffled().toTypedArray()
//    solver.setSearch(Search.minDomLBSearch(*vars))
//    solver.setSearch(Search.domOverWDegSearch(*vars))
    solver.setSearch(Search.randomSearch(buttonToVars.toTypedArray(), 452421121454))

//    repeat(5) { attempt ->
//        val seed = System.nanoTime()
//        solver.setSearch(Search.randomSearch(vars, seed))
//
//        val sol = solver.findOptimalSolution(totalPressed, Model.MINIMIZE)
//        if (sol != null) return sol.getIntVal(totalPressed)
//    }


    val sol = solver.findOptimalSolution(totalPressed, Model.MINIMIZE)
    return sol!!.getIntVal(totalPressed)
}

fun PuzzleLine2.solveIlpOptimized(): Int {
    val model = Model("Optimized Switch Puzzle")

    val nSwitches = switchMasks.size
    val nPositions = endJoltages.joltages.size

    // ---- 1. Create decision variables with tight bounds ----
    val buttonToVars = switchMasks.mapIndexed { j, mask ->
        // Upper bound: min of all target positions this switch affects
        val maxBound = mask.joltages
            .withIndex()
            .filter { it.value != 0 }
            .minOfOrNull { endJoltages.joltages[it.index] } ?: 0
        model.intVar("b$j", 0, maxBound)
    }.toTypedArray()

    // ---- 2. Total pressed variable ----
    val maxJoltage = endJoltages.joltages.max()
    val totalPressedUB = maxJoltage * nSwitches
    val totalPressed = model.intVar("total_pressed", 0, totalPressedUB)
    model.sum(buttonToVars, "=", totalPressed).post()

    // ---- 3. Per-position constraints ----
    for (i in 0 until nPositions) {
        val affectingVars = (0 until nSwitches)
            .filter { switchMasks[it].joltages[i] == 1 }
            .map { buttonToVars[it] }
            .toTypedArray()

        // If only one switch affects this position, we can fix it directly
        if (affectingVars.size == 1) {
            affectingVars.first().eq(endJoltages.joltages[i]).post()
        } else {
            model.sum(affectingVars, "=", endJoltages.joltages[i]).post()
        }
    }

    // ---- 4. Symmetry-breaking (identical masks) ----
    for (i in 1 until nSwitches) {
        if (switchMasks[i] == switchMasks[i - 1]) {
            model.arithm(buttonToVars[i - 1], "<=", buttonToVars[i]).post()
        }
    }

    // ---- 5. Solver configuration ----
    val solver = model.solver

    // a) Strong heuristic
    solver.setSearch(Search.domOverWDegSearch(*buttonToVars))

    // b) Randomized restarts to escape tough tails
    solver.setNoGoodRecordingFromRestarts()
    solver.setGeometricalRestart(50, 1.4, NodeCounter(model, 10), 100)  // cutoff 50 nodes, factor 1.5

    // c) Optional: shuffle variable array for extra diversification
    // val shuffledVars = buttonToVars.shuffled(Random(System.nanoTime())).toTypedArray()
    // solver.setSearch(Search.domOverWDegSearch(shuffledVars))

    // ---- 6. Solve and minimize total presses ----
    val solution = solver.findOptimalSolution(totalPressed, Model.MINIMIZE)
        ?: throw IllegalStateException("No solution found")

    return solution.getIntVal(totalPressed)
}

fun PuzzleLine2.solve(): Int {

    val start = endJoltages.joltages.map { 0 }.asJoltages()

    fun Joltages.solve(depth: Int, buttons: List<Joltages>): Int? {
//        println("At $joltages")

        if (distance(endJoltages) <= 0.1) {
            return depth
        }

        val adds = buttons.map { add(it) to it }
            .filter { (jt, _) -> (0..<size).any { jt.joltages[it] > endJoltages.joltages[it] }.not() }
            .sortedBy { (jt, _) -> jt.distance(endJoltages) }
//            .also { println(it) }

        var i = 0
        var result: Int? = null
        var newButs = adds.map { it.second }

        while (i < adds.size && result == null) {
            result = adds[i].first.solve(depth + 1, newButs)
            i++
        }


        return result
    }

    return start.solve(0, switchMasks)!!
}


data class PuzzleLine2(val switchMasks: List<Joltages>, val endJoltages: Joltages) {
    init {
        check(switchMasks.all { it.size == endJoltages.size })
    }
}

fun List<Int>.asJoltages(): Joltages = Joltages(this)

data class Joltages(val joltages: List<Int>) {
    val size = joltages.size

    fun add(other: Joltages): Joltages =
        (0..<size).map {
            joltages[it] + other.joltages[it]
        }.asJoltages()

    fun distance(other: Joltages): Double =
        (0..<size).sumOf {
            (joltages[it] - other.joltages[it]).toDouble().pow(2)
        }.let { sqrt(it) }

}

fun String.parse2(): List<PuzzleLine2> {
    val lines = this.split("\n")
    return lines.map { line ->

        val lineInts: List<List<Int>> = "\\(([^)]+)\\)".toRegex().findAll(line).map { res ->
            res.groups[1]!!.value.split(",").map { it.toInt() }
        }.toList()

        val requiredStr = """\{(\d+,?)+}""".toRegex()
            .find(line)!!.value

            .drop(1)
            .let { it.take(it.length - 1) }
            .split(",")
            .map { it.toInt() }

        val joltageIncreases = lineInts.map { line ->
            (0..<requiredStr.size).map {
                if (line.contains(it)) 1 else 0

            }.asJoltages()

        }

        PuzzleLine2(joltageIncreases, requiredStr.asJoltages())
    }

}


fun PuzzleLine.solve1(): Int {

    println("target $required, masks $switchMasks")
    val workings = mutableMapOf<Int, Set<Int>>()

    val workStream = (0..<1.shl(switchMasks.size)).sortedBy {
        Integer.toBinaryString(it).map { char -> if (char == '1') 1 else 0 }.sum()
    }.toMutableList()


    while (!workings.contains(required)) {

        val working = workStream.removeFirst()
        val decoded = Integer.toBinaryString(working).padStart(switchMasks.size, '0').reversed()


        val buttons = (0..<switchMasks.size).fold(emptySet<Int>()) { memo, it ->
            if (decoded[it] == '1') memo.plus(it) else memo
        }

        val result = buttons.fold(0) { memo, curr ->
            switchMasks[curr].xor(memo)
//            .also { result -> println("$memo xor(${switchMasks[curr]}) = $result") }
        }

//        println("result [$result] from buttons $buttons ")


        workings.putIfAbsent(result, buttons)
//        println(workings)

    }

    return workings[required]!!.size
}

data class PuzzleLine(val required: Int, val switchMasks: List<Int>, val joltages: List<Int> = emptyList())


fun String.parse1(): List<PuzzleLine> {
    val lines = this.split("\n")
    return lines.map {
        val requiredStr = "\\[[.#]+]".toRegex().find(it)!!.value.replace("[\\[\\]]".toRegex(), "")
        val lineInts: List<Int> = "\\(([^)]+)\\)".toRegex().findAll(it).map { res ->
            res.groups[1]!!.value.split(",").sumOf { strint -> 1.shl(strint.toInt()) }
        }.toList()
        val requiredInt = requiredStr.mapIndexed { i, ch -> if (ch == '#') 1.shl(i) else 0 }.sum()
        PuzzleLine(requiredInt, lineInts)
    }

}


val test: String = """[.##.] (3) (1,3) (2) (2,3) (0,2) (0,1) {3,5,4,7}
[.###.#] (0,1,2,3,4) (0,3,4) (0,1,2,4,5) (1,2) {10,11,11,5,10,5}
[...#.] (0,2,3,4) (2,3) (0,4) (0,1,2) (1,2,3,4) {7,5,12,7,2}"""

// `puzz` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.


val solved = """098 : 121
073 : 39
059 : 92
023 : 41
024 : 223
060 : 58
061 : 16
021 : 12
022 : 31
099 : 66
096 : 41
097 : 31
068 : 66
093 : 49
071 : 46
072 : 52
173 : 57
174 : 55
123 : 111
171 : 36
134 : 57
124 : 182
121 : 39
056 : 98
198 : 227
062 : 64
172 : 174
057 : 74
168 : 52
169 : 23
063 : 62
170 : 78
069 : 54
165 : 65
199 : 74
018 : 75
135 : 206
058 : 134
196 : 218
094 : 260
122 : 168
136 : 57
064 : 264
074 : 71
128 : 78
140 : 31
118 : 42
131 : 50
132 : 222
141 : 70
197 : 194
119 : 76
142 : 60
137 : 233
138 : 183
120 : 103
129 : 14
115 : 57
130 : 66
125 : 29
126 : 50
116 : 63
117 : 28
112 : 266
139 : 185
143 : 78
113 : 206
034 : 86
035 : 216
048 : 269
049 : 240
114 : 258
036 : 69
031 : 37
144 : 75
145 : 66
146 : 68
147 : 67
078 : 46
079 : 77
080 : 89
075 : 158
032 : 69
033 : 63
028 : 57
065 : 83
029 : 37
030 : 185
025 : 47
026 : 235
166 : 92
167 : 68
162 : 274
163 : 227
164 : 58
159 : 29
160 : 57
161 : 31
156 : 53
157 : 237
019 : 290
020 : 48
158 : 54
015 : 110
127 : 126
184 : 125
109 : 97
133 : 101
178 : 91
179 : 51
180 : 220
185 : 223
186 : 36
110 : 115
111 : 25
106 : 196
107 : 276
108 : 216
103 : 176
104 : 70
084 : 106
085 : 89
086 : 79
081 : 259
082 : 47
083 : 154
105 : 236
181 : 124
100 : 108
101 : 52
102 : 72
040 : 13
153 : 196
154 : 19
155 : 27
190 : 30
191 : 192
192 : 49
182 : 114
016 : 96
017 : 108
012 : 212
046 : 195
047 : 150
043 : 81
044 : 210
045 : 95
187 : 110
188 : 221
189 : 42
050 : 193
051 : 66
052 : 45
037 : 67
038 : 228
039 : 35
003 : 85
004 : 69
013 : 181
014 : 37
006 : 53
007 : 27
008 : 71
000 : 42
001 : 59
002 : 189
087 : 70
088 : 69
089 : 36
005 : 126
183 : 106
041 : 178
042 : 248
095 : 105
150 : 77
151 : 49
152 : 131
009 : 310
010 : 76
011 : 235
076 : 125
077 : 248
070 : 111
148 : 81
149 : 85
066 : 115
067 : 47
193 : 277
194 : 199
195 : 48
175 : 223
176 : 70
177 : 50
027 : 242
055 : 232
054 : 54
091 : 220
092 : 66""".trimIndent().split("\n").map { it.split(":").let { it[0].trim().toInt() to it[1].trim().toInt() } }
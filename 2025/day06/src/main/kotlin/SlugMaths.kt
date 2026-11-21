
fun main() {

     println(test.parse().sumOf { it.solve() })
     println(str.parse().sumOf { it.solve() })
    println(test.parse2().sumOf{it.solve()})
    println(str.parse2().sumOf{it.solve()})
}

enum class Operation{
    ADD,
    MULTIPLY
}


data class Problem(val numbers:List<Long>, val operation:Operation){

    fun solve():Long =
        when(operation){
            Operation.ADD -> numbers.sum()
            Operation.MULTIPLY -> numbers.reduce{a,b -> a*b}
        }

}

fun String.parse2():List<Problem>{
    val lines = split("\n")



    val numberLineStreams = lines.take(lines.size - 1).map{it.iterator()}
    val operatorLine = lines.last().split("\\s+".toRegex()).filter{it.length ==1}.iterator()
    val problems = mutableListOf<Problem>()

    while (operatorLine.hasNext()){
        val op = when(operatorLine.next().also{println("operator: [$it]")}){
            "*" -> Operation.MULTIPLY
            "+" -> Operation.ADD
            else -> throw RuntimeException("Invalid")
        }
        var isBuildingNumbers = true
        val numbers = mutableListOf<Long>()
        while (isBuildingNumbers){
            val chars = numberLineStreams.map { try{it.next()}catch (e:IndexOutOfBoundsException){' '} }
            if(chars.all { it == ' ' }){
                println("next")
                isBuildingNumbers = false
            } else {
                val number = chars.filter { it != ' ' }.joinToString("").toLong()
                println("$chars -> $number")
                numbers.add(number)
            }
        }
        problems.add(Problem(numbers,op ))
    }
    return problems
}

fun String.parse():List<Problem>{
    val lines = split("\n")
    val normalisedLines = lines.map{"\\s+".toRegex().replace(it.trim(' '), " ")}
    val chunkedLines = normalisedLines.map{it.split(" ").iterator()}
    val numberLines = chunkedLines.take(lines.size - 1)
    val operatorLine = chunkedLines.last()
    val problems = mutableListOf<Problem>()

    while(operatorLine.hasNext()){
        val op = when(operatorLine.next()){
            "*" -> Operation.MULTIPLY
            "+" -> Operation.ADD
            else -> throw RuntimeException("Invalid")
        }
        val nums = numberLines.map{it.next().toLong()}
        problems.add(Problem(nums,op))
    }

    return problems
}


val test = """123 328  51 64 
 45 64  387 23 
  6 98  215 314
*   +   *   +  """

// `str` holds the personal puzzle input and lives in the gitignored Input.kt.
// See Input.kt.template to recreate it from your own Advent of Code account.

package demo

import greeting.greet
import java.io.File

fun loadPrivateCopy() {
    System.load(File(checkNotNull(System.getProperty("private.copy"))).absolutePath)
    println("System.load succeeded")
}

fun main() {
    if (System.getProperty("private.copy") != null) loadPrivateCopy()
    val actual = greet()
    check(actual == "hello from Rust") { actual }
    println(actual)
}

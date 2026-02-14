package com.example.demo.interpo

fun readFile(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) throw java.io.FileNotFoundException("파일 없음: $path")
    return file.readText()
}

@Throws(java.io.FileNotFoundException::class)
fun readFileSafe(path: String): String {
    val file = java.io.File(path)
    if (!file.exists()) throw java.io.FileNotFoundException("파일 없음: $path")
    return file.readText()
}

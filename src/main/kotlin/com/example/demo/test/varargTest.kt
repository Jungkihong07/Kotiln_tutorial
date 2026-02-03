package com.example.demo.test

fun sum(vararg ints: Int): Int {
    var accumulator = 0
    for (i in ints){
        accumulator += i
    }
    return accumulator
}


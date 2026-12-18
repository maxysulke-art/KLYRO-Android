package com.example.data

/** Keeps the complete diagnostic chain available for display and copy actions. */
object ErrorDetailsFormatter {
  fun format(error: Throwable): String =
    error.stackTraceToString().ifBlank { error.message ?: error.javaClass.name }
}

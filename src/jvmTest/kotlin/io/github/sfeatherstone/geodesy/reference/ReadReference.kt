package io.github.sfeatherstone.geodesy.reference

actual fun readReference(file: String): String =
    checkNotNull(ReferenceTest::class.java.getResource("/reference/$file")) { "no $file" }.readText()

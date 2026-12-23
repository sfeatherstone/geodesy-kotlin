package io.github.sfeatherstone.geodesy.reference

@JsModule("fs")
@JsNonModule
private external object FileSystem {
    fun readFileSync(path: String, encoding: String): String
}

private val directory: String = js("process.env.GEODESY_REFERENCE").unsafeCast<String>()

actual fun readReference(file: String): String = FileSystem.readFileSync("$directory/$file", "utf8")

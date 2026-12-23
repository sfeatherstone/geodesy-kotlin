package io.github.sfeatherstone.geodesy.reference

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSProcessInfo
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile

@OptIn(ExperimentalForeignApi::class)
actual fun readReference(file: String): String {
    val directory = checkNotNull(NSProcessInfo.processInfo.environment["GEODESY_REFERENCE"]) { "GEODESY_REFERENCE is not set" }
    return checkNotNull(NSString.stringWithContentsOfFile("$directory/$file", NSUTF8StringEncoding, null)) { "can’t read $file" }
}

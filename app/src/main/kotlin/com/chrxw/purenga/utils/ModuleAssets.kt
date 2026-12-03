package com.chrxw.purenga.utils

import java.io.FileNotFoundException
import java.util.zip.ZipFile

object ModuleAssets {
    lateinit var moduleApkPath: String

    fun readBytes(name: String): ByteArray {
        ZipFile(moduleApkPath).use { zip ->
            val entry = zip.getEntry("assets/$name")
                ?: throw FileNotFoundException("assets/$name not found")
            return zip.getInputStream(entry).use { it.readBytes() }
        }
    }

    fun readText(name: String, charset: String = "UTF-8"): String =
        readBytes(name).toString(charset(charset))
}
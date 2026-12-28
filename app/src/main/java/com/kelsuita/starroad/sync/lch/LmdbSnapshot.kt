package com.kelsuita.starroad.sync.lch

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel

/**
 * Pure Kotlin read-only LMDB B+tree page walker (no JNI / native ABI dependency).
 * Reads the unnamed MAIN_DBI directly from a mapped file or in-memory snapshot buffer.
 */
internal class LmdbSnapshot private constructor(
    private val buf: ByteBuffer,
    private val pageSize: Int,
    private val rootPage: Long,
) {
    private val size: Int = buf.limit()

    fun forEachNode(
        visitor: (
            keySize: Int,
            keyU32BE: (Int) -> Long,
            keyI64BE: (Int) -> Long,
            readValue: () -> ByteArray,
        ) -> Unit,
    ) {
        val pending = ArrayDeque<Long>()
        pending.addLast(rootPage)
        var visited = 0
        while (pending.isNotEmpty()) {
            val pgno = pending.removeLast()
            require(pgno in 2 until maxPage()) { "LMDB 页号超出范围：$pgno" }
            check(++visited <= maxPage().toInt()) { "LMDB 页数超出预期" }
            val pageOffset = pageOffset(pgno)
            val flags = u16(pageOffset + PAGE_HEADER_FLAGS)
            when {
                flags and P_BRANCH != 0 -> {
                    for (index in 0 until nodeCount(pageOffset)) {
                        val node = pageOffset + nodePointer(pageOffset, index)
                        pending.addLast(childPage(node))
                    }
                }
                flags and P_LEAF != 0 -> visitLeaf(pageOffset, visitor)
                else -> error("LMDB 数据页类型不受支持：0x${flags.toString(16)}")
            }
        }
    }

    fun entries(): List<Pair<ByteArray, ByteArray>> {
        val output = ArrayList<Pair<ByteArray, ByteArray>>(512)
        val pending = ArrayDeque<Long>()
        pending.addLast(rootPage)
        var visited = 0
        while (pending.isNotEmpty()) {
            val pgno = pending.removeLast()
            require(pgno in 2 until maxPage()) { "LMDB 页号超出范围：$pgno" }
            check(++visited <= maxPage().toInt()) { "LMDB 页数超出预期" }
            val pageOffset = pageOffset(pgno)
            val flags = u16(pageOffset + PAGE_HEADER_FLAGS)
            when {
                flags and P_BRANCH != 0 -> {
                    for (index in 0 until nodeCount(pageOffset)) {
                        val node = pageOffset + nodePointer(pageOffset, index)
                        pending.addLast(childPage(node))
                    }
                }
                flags and P_LEAF != 0 -> readLeaf(pageOffset, output)
                else -> error("LMDB 数据页类型不受支持：0x${flags.toString(16)}")
            }
        }
        return output
    }

    private fun maxPage() = (size / pageSize).toLong()

    private fun pageOffset(pgno: Long): Int {
        val offset = pgno * pageSize
        require(offset in 0..(size - MIN_PAGE_BYTES).toLong()) { "LMDB 页偏移超出文件范围：$pgno" }
        return offset.toInt()
    }

    private fun nodePointer(pageOffset: Int, index: Int): Int {
        val pointer = pageOffset + PAGE_HEADER_BYTES + index * 2
        require(pointer + 2 <= size) { "LMDB 节点指针越界" }
        return u16(pointer)
    }

    private fun nodeCount(pageOffset: Int): Int {
        val lower = u16(pageOffset + PAGE_HEADER_LOWER)
        require(lower >= PAGE_HEADER_BYTES) { "LMDB 页头长度无效：$lower" }
        return (lower - PAGE_HEADER_BYTES) / 2
    }

    private fun childPage(node: Int): Long {
        require(node + 4 <= size) { "LMDB 分支节点越界" }
        return u16(node).toLong() or (u16(node + 2).toLong() shl 16)
    }

    private fun visitLeaf(
        pageOffset: Int,
        visitor: (
            keySize: Int,
            keyU32BE: (Int) -> Long,
            keyI64BE: (Int) -> Long,
            readValue: () -> ByteArray,
        ) -> Unit,
    ) {
        for (index in 0 until nodeCount(pageOffset)) {
            val node = pageOffset + nodePointer(pageOffset, index)
            require(node + NODE_HEADER_BYTES <= size) { "LMDB 节点越界" }
            val flags = u16(node + 4)
            require(flags and (F_DUPDATA or F_SUBDATA) == 0) { "LMDB 数据页包含不支持的重复键" }
            val keySize = u16(node + 6)
            val dataSize = u16(node) or (u16(node + 2) shl 16)
            require(dataSize in 0..MAX_FIELD_BYTES) { "LMDB 数据长度超出限制：$dataSize" }
            val keyStart = node + NODE_HEADER_BYTES
            require(keyStart + keySize <= size) { "LMDB 键越界" }
            val valueStart = keyStart + keySize
            val isOverflow = flags and F_BIGDATA != 0
            if (isOverflow) {
                require(valueStart + 8 <= size) { "LMDB 溢出页指针越界" }
            } else {
                require(valueStart + dataSize <= size) { "LMDB 数据越界" }
            }
            visitor(
                keySize,
                { off -> u32be(keyStart + off) },
                { off -> i64be(keyStart + off) },
                {
                    if (isOverflow) {
                        overflowValue(u64(valueStart), dataSize)
                    } else {
                        copyRange(valueStart, dataSize)
                    }
                },
            )
        }
    }

    private fun readLeaf(pageOffset: Int, output: MutableList<Pair<ByteArray, ByteArray>>) {
        for (index in 0 until nodeCount(pageOffset)) {
            val node = pageOffset + nodePointer(pageOffset, index)
            require(node + NODE_HEADER_BYTES <= size) { "LMDB 节点越界" }
            val flags = u16(node + 4)
            require(flags and (F_DUPDATA or F_SUBDATA) == 0) { "LMDB 数据页包含不支持的重复键" }
            val keySize = u16(node + 6)
            val dataSize = u16(node) or (u16(node + 2) shl 16)
            require(dataSize in 0..MAX_FIELD_BYTES) { "LMDB 数据长度超出限制：$dataSize" }
            val keyStart = node + NODE_HEADER_BYTES
            require(keyStart + keySize <= size) { "LMDB 键越界" }
            val key = copyRange(keyStart, keySize)
            val valueStart = keyStart + keySize
            val value = if (flags and F_BIGDATA != 0) {
                require(valueStart + 8 <= size) { "LMDB 溢出页指针越界" }
                overflowValue(u64(valueStart), dataSize)
            } else {
                require(valueStart + dataSize <= size) { "LMDB 数据越界" }
                copyRange(valueStart, dataSize)
            }
            output += key to value
        }
    }

    private fun overflowValue(pgno: Long, dataSize: Int): ByteArray {
        require(pgno in 2 until maxPage()) { "LMDB 溢出页号超出范围：$pgno" }
        val pageOffset = pageOffset(pgno)
        val pages = u32(pageOffset + PAGE_HEADER_LOWER)
        require(pages > 0) { "LMDB 溢出页长度无效" }
        require(pages * pageSize - PAGE_HEADER_BYTES >= dataSize) { "LMDB 溢出页长度不足" }
        val start = pageOffset + PAGE_HEADER_BYTES
        require(start + dataSize <= size) { "LMDB 溢出页越界" }
        return copyRange(start, dataSize)
    }

    private fun copyRange(start: Int, length: Int): ByteArray {
        require(start >= 0 && length >= 0 && start + length <= size) { "LMDB 读取越界" }
        val out = ByteArray(length)
        val dup = buf.duplicate()
        dup.position(start)
        dup.get(out, 0, length)
        return out
    }

    private fun u16(offset: Int): Int {
        require(offset >= 0 && offset + 2 <= size) { "LMDB 读取越界" }
        return (buf.get(offset).toInt() and 0xFF) or ((buf.get(offset + 1).toInt() and 0xFF) shl 8)
    }

    private fun u32(offset: Int): Long = u16(offset).toLong() or (u16(offset + 2).toLong() shl 16)

    private fun u32be(offset: Int): Long {
        require(offset >= 0 && offset + 4 <= size) { "LMDB 读取越界" }
        return ((buf.get(offset).toLong() and 0xFFL) shl 24) or
            ((buf.get(offset + 1).toLong() and 0xFFL) shl 16) or
            ((buf.get(offset + 2).toLong() and 0xFFL) shl 8) or
            (buf.get(offset + 3).toLong() and 0xFFL)
    }

    private fun i64be(offset: Int): Long {
        require(offset >= 0 && offset + 8 <= size) { "LMDB 读取越界" }
        var value = 0L
        for (i in 0 until 8) {
            value = (value shl 8) or (buf.get(offset + i).toLong() and 0xFFL)
        }
        return value
    }

    private fun u64(offset: Int): Long {
        require(offset >= 0 && offset + 8 <= size) { "LMDB 读取越界" }
        var value = 0L
        for (index in 7 downTo 0) value = (value shl 8) or (buf.get(offset + index).toLong() and 0xFFL)
        return value
    }

    private data class Meta(val root: Long, val txnId: Long)

    companion object {
        private const val MAGIC = 0xBEEFC0DEL
        private const val VERSION = 1L
        private const val PAGE_HEADER_BYTES = 16
        private const val PAGE_HEADER_FLAGS = 10
        private const val PAGE_HEADER_LOWER = 12
        private const val NODE_HEADER_BYTES = 8
        private const val MIN_PAGE_BYTES = 512
        private const val MAX_FIELD_BYTES = 16 * 1024 * 1024
        private const val META_MAGIC = 16
        private const val META_VERSION = 20
        private const val META_MAIN_ROOT = 128
        private const val META_TXN_ID = 144
        private const val META_BYTES = 152
        private const val P_BRANCH = 0x01
        private const val P_LEAF = 0x02
        private const val F_BIGDATA = 0x01
        private const val F_DUPDATA = 0x02
        private const val F_SUBDATA = 0x04
        private val PAGE_SIZES = intArrayOf(4096, 8192, 16384, 32768, 65536)

        fun open(database: File): LmdbSnapshot = open(database.readBytes())

        fun open(bytes: ByteArray): LmdbSnapshot = open(ByteBuffer.wrap(bytes))

        fun open(buf: ByteBuffer): LmdbSnapshot {
            val limit = buf.limit()
            val pageSize = PAGE_SIZES.firstOrNull { size ->
                limit >= size * 2 && metaAt(buf, 0) != null && pageNumberAt(buf, size) == 1L
            } ?: throw LchImportException(
                stage = LchImportStage.PARSE,
                detail = "LMDB magic/header not found",
                messageKey = "backup.error.invalid_db",
                messageArgs = arrayOf("LMDB magic mismatch"),
            )
            val meta = listOfNotNull(metaAt(buf, 0), metaAt(buf, pageSize)).maxBy { it.txnId }
            return LmdbSnapshot(buf, pageSize, meta.root)
        }

        fun <T> withFile(database: File, block: (LmdbSnapshot) -> T): T {
            RandomAccessFile(database, "r").use { raf ->
                val length = raf.length()
                if (length < MIN_PAGE_BYTES * 2L || length > Int.MAX_VALUE.toLong()) {
                    throw LchImportException(
                        stage = LchImportStage.PARSE,
                        detail = "Invalid LMDB file size: $length",
                        messageKey = "backup.error.invalid_db",
                        messageArgs = arrayOf("size=$length"),
                    )
                }
                val mapped = raf.channel.map(FileChannel.MapMode.READ_ONLY, 0L, length)
                return block(open(mapped))
            }
        }

        private fun pageNumberAt(buf: ByteBuffer, offset: Int): Long {
            if (offset + 8 > buf.limit()) return -1
            var value = 0L
            for (index in 7 downTo 0) value = (value shl 8) or (buf.get(offset + index).toLong() and 0xFFL)
            return value
        }

        private fun metaAt(buf: ByteBuffer, offset: Int): Meta? {
            if (offset + META_BYTES > buf.limit()) return null
            fun u16(p: Int) = (buf.get(p).toInt() and 0xFF) or ((buf.get(p + 1).toInt() and 0xFF) shl 8)
            fun u32(p: Int) = u16(p).toLong() or (u16(p + 2).toLong() shl 16)
            fun u64(p: Int) = pageNumberAt(buf, p)
            if (u32(offset + META_MAGIC) != MAGIC || u32(offset + META_VERSION) != VERSION) return null
            val root = u64(offset + META_MAIN_ROOT)
            if (root < 2) return null
            return Meta(root, u64(offset + META_TXN_ID))
        }
    }
}

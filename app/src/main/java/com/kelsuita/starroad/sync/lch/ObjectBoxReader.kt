package com.kelsuita.starroad.sync.lch

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class ObjectBoxProperty(
    val id: Int,
    val uid: String,
    val name: String,
    val type: Int,
    val vtableOffset: Int,
    val flags: Int,
)

data class ObjectBoxEntitySchema(
    val id: Int,
    val uid: String,
    val name: String,
    val properties: List<ObjectBoxProperty>,
)

data class ObjectBoxSnapshot(
    val schema: Map<Int, ObjectBoxEntitySchema>,
    val recordsByEntity: Map<String, List<JsonObject>>,
    val totalRecords: Int,
    val relations: Map<String, Map<Long, List<Long>>> = emptyMap(),
    val totalRelationPairs: Int = 0,
)

/**
 * Pure Kotlin decoder for ObjectBox / FlatBuffers records and ToMany relations inside an LMDB
 * snapshot, faithfully matching `export_objectbox.py`.
 */
object ObjectBoxReader {
    private const val MIN_ENTITY_COUNT = 10
    private val REQUIRED_ENTITIES = setOf("DetailEntity", "AccountEntity", "ConfigEntity")

    // Relation IDs from generated com.cxincx.xxjz.entity.*_ RelationInfo definitions.
    // LMDB 12-byte key prefix = 0x08000000 | (relationId << 2) | direction (0=forward, 2=reverse).
    private val KNOWN_RELATIONS: Map<Int, String> = mapOf(
        1 to "DetailEntity.members",
        4 to "ItemTypeMemberMapEntity.members",
        5 to "DetailEntity.tags",
        10 to "TemplateEntity.members",
        11 to "TemplateEntity.tags",
        13 to "AutoTagMapEntity.tags",
        14 to "AutoMemberMapEntity.members",
        15 to "TagGroupEntity.tags",
    )

    private val JSON_TRUE: JsonPrimitive = JsonPrimitive(true)
    private val JSON_FALSE: JsonPrimitive = JsonPrimitive(false)
    private val JSON_EMPTY_STRING: JsonPrimitive = JsonPrimitive("")
    private val JSON_ZERO_FLOAT: JsonPrimitive = JsonPrimitive(0f)
    private val JSON_ZERO_DOUBLE: JsonPrimitive = JsonPrimitive(0.0)
    private val JSON_SMALL_INTS: Array<JsonPrimitive> = Array(257) { i -> JsonPrimitive(i - 1) }
    private val JSON_SMALL_LONGS: Array<JsonPrimitive> = Array(257) { i -> JsonPrimitive((i - 1).toLong()) }

    private fun jsonBool(value: Boolean): JsonPrimitive = if (value) JSON_TRUE else JSON_FALSE

    private fun jsonInt(value: Int): JsonPrimitive =
        if (value in -1..255) JSON_SMALL_INTS[value + 1] else JsonPrimitive(value)

    private fun jsonLong(value: Long): JsonPrimitive =
        if (value in -1L..255L) JSON_SMALL_LONGS[(value + 1L).toInt()] else JsonPrimitive(value)

    private fun jsonFloat(value: Float): JsonPrimitive = when {
        value == 0f -> JSON_ZERO_FLOAT
        value.isFinite() -> JsonPrimitive(value)
        else -> JsonPrimitive(value.toString())
    }

    private fun jsonDouble(value: Double): JsonPrimitive = when {
        value == 0.0 -> JSON_ZERO_DOUBLE
        value.isFinite() -> JsonPrimitive(value)
        else -> JsonPrimitive(value.toString())
    }

    private fun jsonString(value: String?): JsonElement = when {
        value == null -> JsonNull
        value.isEmpty() -> JSON_EMPTY_STRING
        else -> JsonPrimitive(value)
    }

    fun read(databaseBytes: ByteArray): ObjectBoxSnapshot = read(databaseBytes, emptySet())

    fun read(
        databaseBytes: ByteArray,
        skipEntities: Set<String>,
    ): ObjectBoxSnapshot {
        val lmdb = try {
            LmdbSnapshot.open(databaseBytes)
        } catch (e: LchImportException) {
            throw e
        } catch (e: Exception) {
            throw LchImportException(
                stage = LchImportStage.PARSE,
                detail = e.message ?: "LMDB parse failed",
                messageKey = "backup.error.invalid_db",
                messageArgs = arrayOf(e.message ?: "LMDB"),
                cause = e,
            )
        }
        return readFromSnapshot(lmdb, skipEntities)
    }

    fun read(
        databaseFile: File,
        skipEntities: Set<String> = emptySet(),
    ): ObjectBoxSnapshot = try {
        LmdbSnapshot.withFile(databaseFile) { lmdb ->
            readFromSnapshot(lmdb, skipEntities)
        }
    } catch (e: LchImportException) {
        throw e
    } catch (e: Exception) {
        throw LchImportException(
            stage = LchImportStage.PARSE,
            detail = e.message ?: "LMDB parse failed",
            messageKey = "backup.error.invalid_db",
            messageArgs = arrayOf(e.message ?: "LMDB"),
            cause = e,
        )
    }

    private fun readFromSnapshot(
        lmdb: LmdbSnapshot,
        skipEntities: Set<String>,
    ): ObjectBoxSnapshot {
        val schema = LinkedHashMap<Int, ObjectBoxEntitySchema>()
        try {
            // Pass 1: entity metadata keys (8 bytes, high 4 bytes == 0, low 4 bytes != 0)
            lmdb.forEachNode { keySize, keyU32BE, _, readValue ->
                if (keySize != 8) return@forEachNode
                if (keyU32BE(0) != 0L) return@forEachNode
                val keyEid = keyU32BE(4).toInt()
                if (keyEid == 0) return@forEachNode

                val table = FbTable(readValue())
                val eid = table.u32(1).toInt()
                require(eid == keyEid) { "Entity metadata ID mismatch: $eid != $keyEid" }
                val uid = table.u64String(0)
                val name = table.string(3) ?: error("Entity $eid missing name")
                val props = table.vector(4).map { prop ->
                    ObjectBoxProperty(
                        id = prop.u32(1).toInt(),
                        uid = prop.u64String(0),
                        name = prop.string(6) ?: error("Property missing name in $name"),
                        type = prop.u16(7),
                        vtableOffset = prop.u16(8),
                        flags = prop.u32(9).toInt(),
                    )
                }
                schema[eid] = ObjectBoxEntitySchema(eid, uid, name, props)
            }
        } catch (e: Exception) {
            throw LchImportException(
                stage = LchImportStage.PARSE,
                detail = e.message ?: "Schema metadata decode failed",
                messageKey = "backup.error.invalid_db",
                messageArgs = arrayOf(e.message ?: "schema"),
                cause = e,
            )
        }

        val entityNames = schema.values.map { it.name }.toSet()
        if (schema.size < MIN_ENTITY_COUNT || !entityNames.containsAll(REQUIRED_ENTITIES)) {
            throw LchImportException(
                stage = LchImportStage.VALIDATE,
                detail = "Unexpected schema: count=${schema.size}, missing=${REQUIRED_ENTITIES - entityNames}",
                messageKey = "backup.error.invalid_db",
                messageArgs = arrayOf("实体数 ${schema.size}"),
            )
        }

        val skippedEids: Set<Int> = schema.values
            .filter { it.name in skipEntities }
            .mapTo(HashSet()) { it.id }

        val rowsByEid = LinkedHashMap<Int, MutableList<JsonObject>>()
        for (eid in schema.keys) rowsByEid[eid] = ArrayList()
        val relationSets = LinkedHashMap<String, LinkedHashMap<Long, MutableSet<Long>>>()

        try {
            // Pass 2: record keys (8 bytes with 32-bit ID, or 12 bytes with 64-bit ID)
            // and ToMany relation keys (12 bytes, prefix = 0x08000000 | (relId << 2) | dir)
            lmdb.forEachNode { keySize, keyU32BE, keyI64BE, readValue ->
                if (keySize != 8 && keySize != 12) return@forEachNode
                val prefix = keyU32BE(0)
                val top = prefix and 0xFF000000L
                if (top == 0x18000000L) {
                    // ObjectBox uses 8-byte keys for 32-bit IDs (flag 0) and 12-byte keys
                    // for 64-bit IDs such as timestamp-based IDs (flag 1).
                    val flag = (prefix and 3L).toInt()
                    if (keySize == 8 && flag != 0) return@forEachNode
                    if (keySize == 12 && flag != 1) return@forEachNode
                    val eid = ((prefix and 0x00FFFFFCL) ushr 2).toInt()
                    if (eid in skippedEids) return@forEachNode
                    val entity = schema[eid] ?: error("Unknown entity id $eid")
                    val row = decodeRecord(readValue(), entity)
                    val oid = if (keySize == 8) keyU32BE(4) else keyI64BE(4)
                    val idVal = (row["id"] as? JsonPrimitive)?.content?.toLongOrNull()
                    require(idVal == oid) { "Record ID mismatch $eid:$oid (got $idVal)" }
                    rowsByEid.getValue(eid).add(row)
                } else if (keySize == 12 && top == 0x08000000L) {
                    val flag = (prefix and 3L).toInt()
                    if (flag != 0) return@forEachNode // only collect forward owner -> target pairs
                    val relationId = ((prefix and 0x00FFFFFCL) ushr 2).toInt()
                    val relKey = KNOWN_RELATIONS[relationId] ?: return@forEachNode
                    val ownerId = keyU32BE(4)
                    val targetId = keyU32BE(8)
                    relationSets
                        .getOrPut(relKey) { LinkedHashMap() }
                        .getOrPut(ownerId) { LinkedHashSet() }
                        .add(targetId)
                }
            }
        } catch (e: Exception) {
            throw LchImportException(
                stage = LchImportStage.PARSE,
                detail = e.message ?: "FlatBuffers record decode failed",
                messageKey = "backup.error.invalid_db",
                messageArgs = arrayOf(e.message ?: "record"),
                cause = e,
            )
        }

        val recordsByEntity = LinkedHashMap<String, List<JsonObject>>(schema.size)
        var total = 0
        for ((eid, entity) in schema) {
            val list = rowsByEid[eid].orEmpty()
            recordsByEntity[entity.name] = list
            total += list.size
        }

        var relationPairCount = 0
        val relations = LinkedHashMap<String, Map<Long, List<Long>>>(relationSets.size)
        for ((relKey, owners) in relationSets) {
            val mappedOwners = LinkedHashMap<Long, List<Long>>(owners.size)
            for ((ownerId, targets) in owners) {
                val sorted = targets.sorted()
                mappedOwners[ownerId] = sorted
                relationPairCount += sorted.size
            }
            relations[relKey] = mappedOwners
        }

        return ObjectBoxSnapshot(
            schema = schema,
            recordsByEntity = recordsByEntity,
            totalRecords = total,
            relations = relations,
            totalRelationPairs = relationPairCount,
        )
    }

    private fun decodeRecord(bytes: ByteArray, entity: ObjectBoxEntitySchema): JsonObject {
        val table = FbTable(bytes)
        val map = LinkedHashMap<String, JsonElement>((entity.properties.size * 4) / 3 + 1)
        for (p in entity.properties) {
            require(p.vtableOffset >= 4 && p.vtableOffset % 2 == 0) {
                "Invalid vtable offset ${p.vtableOffset} on ${entity.name}.${p.name}"
            }
            val slot = (p.vtableOffset - 4) / 2
            val value: JsonElement = when (p.type) {
                1 -> jsonBool(table.bool(slot))
                2 -> jsonInt(table.i8(slot))
                3 -> jsonInt(table.i16(slot))
                4 -> jsonInt(table.u16(slot))
                5 -> jsonInt(table.i32(slot))
                6, 10, 12 -> jsonLong(table.i64(slot))
                7 -> jsonFloat(table.f32(slot))
                8 -> jsonDouble(table.f64(slot))
                9 -> jsonString(table.string(slot))
                11 -> jsonLong(table.i64(slot))
                23 -> jsonString(table.byteVectorHex(slot))
                else -> error("Unsupported property type ${p.type}: ${entity.name}.${p.name}")
            }
            map[p.name] = value
        }
        return JsonObject(map)
    }

    private class FbTable(private val data: ByteArray, posOverride: Int? = null) {
        private val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        private val pos: Int = posOverride ?: (buf.getInt(0).toLong() and 0xFFFFFFFFL).toInt()
        private val vt: Int = pos - buf.getInt(pos)
        private val vsize: Int = buf.getShort(vt).toInt() and 0xFFFF

        init {
            require(vsize >= 4 && vt >= 0 && vt + vsize <= data.size) { "Invalid FlatBuffer vtable" }
        }

        private fun field(slot: Int): Int? {
            val entry = 4 + slot * 2
            if (entry >= vsize) return null
            val off = buf.getShort(vt + entry).toInt() and 0xFFFF
            return if (off == 0) null else pos + off
        }

        private fun indirect(p: Int): Int =
            p + (buf.getInt(p).toLong() and 0xFFFFFFFFL).toInt()

        fun bool(slot: Int): Boolean {
            val p = field(slot) ?: return false
            return data[p] != 0.toByte()
        }

        fun i8(slot: Int): Int = field(slot)?.let { data[it].toInt() } ?: 0

        fun i16(slot: Int): Int = field(slot)?.let { buf.getShort(it).toInt() } ?: 0

        fun u16(slot: Int): Int = field(slot)?.let { buf.getShort(it).toInt() and 0xFFFF } ?: 0

        fun i32(slot: Int): Int = field(slot)?.let { buf.getInt(it) } ?: 0

        fun u32(slot: Int): Long = field(slot)?.let { buf.getInt(it).toLong() and 0xFFFFFFFFL } ?: 0L

        fun i64(slot: Int): Long = field(slot)?.let { buf.getLong(it) } ?: 0L

        fun u64String(slot: Int): String {
            val raw = field(slot)?.let { buf.getLong(it) } ?: 0L
            return java.lang.Long.toUnsignedString(raw)
        }

        fun f32(slot: Int): Float = field(slot)?.let { buf.getFloat(it) } ?: 0f

        fun f64(slot: Int): Double = field(slot)?.let { buf.getDouble(it) } ?: 0.0

        fun string(slot: Int): String? {
            val p0 = field(slot) ?: return null
            val p = indirect(p0)
            val len = buf.getInt(p)
            require(len >= 0 && p + 4 + len <= data.size) { "String outside buffer" }
            return String(data, p + 4, len, Charsets.UTF_8)
        }

        fun vector(slot: Int): List<FbTable> {
            val p0 = field(slot) ?: return emptyList()
            val p = indirect(p0)
            val count = buf.getInt(p)
            require(count >= 0 && p + 4 + count * 4 <= data.size) { "Vector outside buffer" }
            return List(count) { i -> FbTable(data, indirect(p + 4 + i * 4)) }
        }

        fun byteVectorHex(slot: Int): String? {
            val p0 = field(slot) ?: return null
            val p = indirect(p0)
            val size = buf.getInt(p)
            require(size >= 0 && p + 4 + size <= data.size) { "ByteVector outside buffer" }
            val hex = StringBuilder(size * 2)
            for (i in 0 until size) {
                val b = data[p + 4 + i].toInt() and 0xFF
                hex.append("0123456789abcdef"[b ushr 4])
                hex.append("0123456789abcdef"[b and 0x0F])
            }
            return hex.toString()
        }
    }
}

package com.example.data.compression

/**
 * Exact Kotlin port of lz-string@1.5.0 compressToUTF16 / decompressFromUTF16
 * to remain 100% interoperable with the CECyTEC web portal stored in JSONBin.io.
 */
object LzString {

    fun compressToUTF16(input: String?): String {
        if (input == null) return ""
        return compress(input, 15) { code -> (code + 32).toChar() } + " "
    }

    fun decompressFromUTF16(compressed: String?): String? {
        if (compressed == null) return ""
        if (compressed.isEmpty()) return null
        return decompress(compressed.length, 16384) { index ->
            compressed[index].code - 32
        }
    }

    private fun compress(
        uncompressed: String,
        bitsPerChar: Int,
        getCharFromInt: (Int) -> Char
    ): String {
        val dictionary = HashMap<String, Int>()
        val dictionaryToCreate = HashMap<String, Boolean>()
        var c: String
        var wc: String
        var w = ""
        var enlargeIn = 2
        var dictSize = 3
        var numBits = 2
        val data = StringBuilder()
        var dataVal = 0
        var dataPosition = 0

        fun writeBit(bit: Int) {
            dataVal = (dataVal shl 1) or bit
            if (dataPosition == bitsPerChar - 1) {
                dataPosition = 0
                data.append(getCharFromInt(dataVal))
                dataVal = 0
            } else {
                dataPosition++
            }
        }

        fun writeBits(numBitsToWrite: Int, valueToWrite: Int) {
            var v = valueToWrite
            for (j in 0 until numBitsToWrite) {
                writeBit(v and 1)
                v = v shr 1
            }
        }

        fun decrementEnlargeIn() {
            enlargeIn--
            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }
        }

        for (ii in uncompressed.indices) {
            c = uncompressed[ii].toString()
            if (!dictionary.containsKey(c)) {
                dictionary[c] = dictSize++
                dictionaryToCreate[c] = true
            }

            wc = w + c
            if (dictionary.containsKey(wc)) {
                w = wc
            } else {
                if (dictionaryToCreate.containsKey(w)) {
                    if (w[0].code < 256) {
                        writeBits(numBits, 0)
                        writeBits(8, w[0].code)
                    } else {
                        writeBits(numBits, 1)
                        writeBits(16, w[0].code)
                    }
                    decrementEnlargeIn()
                    dictionaryToCreate.remove(w)
                } else {
                    writeBits(numBits, dictionary[w]!!)
                }
                decrementEnlargeIn()
                dictionary[wc] = dictSize++
                w = c
            }
        }

        if (w.isNotEmpty()) {
            if (dictionaryToCreate.containsKey(w)) {
                if (w[0].code < 256) {
                    writeBits(numBits, 0)
                    writeBits(8, w[0].code)
                } else {
                    writeBits(numBits, 1)
                    writeBits(16, w[0].code)
                }
                decrementEnlargeIn()
                dictionaryToCreate.remove(w)
            } else {
                writeBits(numBits, dictionary[w]!!)
            }
            decrementEnlargeIn()
        }

        // End of stream marker (2)
        writeBits(numBits, 2)

        while (true) {
            dataVal = dataVal shl 1
            if (dataPosition == bitsPerChar - 1) {
                data.append(getCharFromInt(dataVal))
                break
            } else {
                dataPosition++
            }
        }

        return data.toString()
    }

    private fun decompress(
        length: Int,
        resetValue: Int,
        getNextValue: (Int) -> Int
    ): String? {
        val dictionary = ArrayList<String>(256)
        dictionary.add("")
        dictionary.add("")
        dictionary.add("")

        var enlargeIn = 4
        var dictSize = 4
        var numBits = 3
        var entry: String
        val result = StringBuilder()
        var w: String
        var c: String

        var dataVal = getNextValue(0)
        var dataPosition = resetValue
        var dataIndex = 1

        fun readBits(count: Int): Int {
            var bits = 0
            var maxPower = 1 shl count
            var power = 1
            while (power != maxPower) {
                val resb = dataVal and dataPosition
                dataPosition = dataPosition shr 1
                if (dataPosition == 0) {
                    dataPosition = resetValue
                    dataVal = if (dataIndex < length) getNextValue(dataIndex++) else 0
                }
                if (resb > 0) bits = bits or power
                power = power shl 1
            }
            return bits
        }

        when (readBits(2)) {
            0 -> {
                c = readBits(8).toChar().toString()
            }
            1 -> {
                c = readBits(16).toChar().toString()
            }
            2 -> return ""
            else -> return null
        }

        dictionary.add(c)
        w = c
        result.append(c)

        while (true) {
            if (dataIndex > length) return ""

            val code = readBits(numBits)
            val resolvedCode: Int = when (code) {
                0 -> {
                    val ch = readBits(8).toChar().toString()
                    dictionary.add(ch)
                    val idx = dictSize++
                    enlargeIn--
                    idx
                }
                1 -> {
                    val ch = readBits(16).toChar().toString()
                    dictionary.add(ch)
                    val idx = dictSize++
                    enlargeIn--
                    idx
                }
                2 -> return result.toString()
                else -> code
            }

            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }

            entry = when {
                resolvedCode < dictionary.size -> dictionary[resolvedCode]
                resolvedCode == dictSize -> w + w[0]
                else -> return null
            }

            result.append(entry)
            dictionary.add(w + entry[0])
            dictSize++
            enlargeIn--
            w = entry

            if (enlargeIn == 0) {
                enlargeIn = 1 shl numBits
                numBits++
            }
        }
    }
}

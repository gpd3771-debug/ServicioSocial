package com.example

import com.example.data.compression.LzString
import org.junit.Assert.assertEquals
import org.junit.Test

class LzStringTest {

    @Test
    fun roundTripUtf16WithSpanishJson() {
        val original = """
            {"a":{"al_1":["David","Palacios","González","6","A","david@cecytec.edu.mx","abc/foto.jpg"]},"e":[["ev_1","al_1","2026-12-12","Apoyo en biblioteca y organización de archivo 📚","xyz/img.jpg",1,8,"Excelente trabajo, sigue así!","Lic. Ramírez",1797129000000]]}
        """.trimIndent()

        val compressed = LzString.compressToUTF16(original)
        val decompressed = LzString.decompressFromUTF16(compressed)
        assertEquals(original, decompressed)
    }

    @Test
    fun roundTripEmptyString() {
        val compressed = LzString.compressToUTF16("")
        val decompressed = LzString.decompressFromUTF16(compressed)
        assertEquals("", decompressed)
    }
}

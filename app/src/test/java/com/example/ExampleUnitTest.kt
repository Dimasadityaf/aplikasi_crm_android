package com.example

import com.example.data.model.CustomerType
import com.example.data.model.PipelineStage
import com.example.data.repository.SpreadsheetImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun csvImport_supportsSemicolonAndHeaderMapping() {
    val csv = "\uFEFFNama PT;Tipe;PIC;Email;Alamat;Industri;Status;Website\n" +
      "PT Maju Bersama;Customer;Andi;andi@maju.co.id;Jakarta;Manufaktur;Deal / Closing;https://maju.co.id"

    val result = SpreadsheetImporter.importFromCsvText(csv)
    assertTrue(result.isSuccess)
    val list = result.getOrThrow().companies
    assertEquals(1, list.size)
    assertEquals("PT Maju Bersama", list[0].name)
    assertEquals(CustomerType.CUSTOMER.name, list[0].customerType)
    assertEquals("Andi", list[0].picName)
    assertEquals(PipelineStage.DEAL.name, list[0].status)
    assertEquals("https://maju.co.id", list[0].website)
  }
}
